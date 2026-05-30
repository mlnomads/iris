# API Reference: Iris Internal Interfaces

This document specifies the internal API contracts between FSD layers, including the JNI bridge, database interfaces, and inter-layer communication protocols.

---

## 1. JNI Bridge API (`shared/ml/ClipJniBridge`)

The CLIP inference bridge is the core ML interface, wrapping the native `clip.cpp` library via JNI.

### 1.1 Public API

```kotlin
object ClipJniBridge {

    /**
     * Initialize the CLIP model.
     * Must be called before any encoding operations.
     *
     * @param modelPath Absolute path to the GGUF model file
     * @return true if initialization succeeded
     * @throws IllegalStateException if model file not found
     */
    fun init(modelPath: String): Boolean

    /**
     * Encode a text query into a 512-dimensional unit vector.
     *
     * @param text The search query text (e.g., "sunset at the beach")
     * @return FloatArray of size 512, L2-normalized to unit length
     * @throws IllegalStateException if model not initialized
     */
    suspend fun encodeText(text: String): FloatArray

    /**
     * Encode a bitmap image into a 512-dimensional unit vector.
     * The bitmap is internally resized to 224×224 pixels.
     *
     * @param bitmap The source image bitmap (any size)
     * @return FloatArray of size 512, L2-normalized to unit length
     * @throws IllegalStateException if model not initialized
     */
    suspend fun encodeImage(bitmap: Bitmap): FloatArray

    /**
     * Release all native memory and unload the model.
     * Safe to call multiple times.
     */
    fun release()

    /**
     * Check if the model is currently loaded and ready.
     */
    val isReady: Boolean
}
```

### 1.2 Performance Characteristics

| Operation | Typical Latency | Device | Notes |
|:----------|:---------------|:-------|:------|
| `init()` | 800–1200ms | Mid-range | One-time cost |
| `encodeText()` | 5–15ms | Mid-range | Very fast |
| `encodeImage()` | 30–80ms | Mid-range | Includes resize |
| `release()` | < 1ms | Any | Immediate |

### 1.3 Error Handling

```kotlin
sealed class ClipError : Exception() {
    data class ModelNotFound(val path: String) : ClipError()
    data object ModelNotInitialized : ClipError()
    data class EncodingFailed(val reason: String) : ClipError()
    data object OutOfMemory : ClipError()
}
```

---

## 2. Database API (`entities/image/api`)

### 2.1 ImageRepository Interface

```kotlin
interface ImageRepository {
    /** Get all indexed images, ordered by date indexed (newest first) */
    fun getAll(): Flow<List<ImageEntity>>

    /** Get a single image by its database ID */
    suspend fun getById(id: Long): ImageEntity?

    /** Search for similar images using HNSW nearest-neighbor query */
    suspend fun searchSimilar(
        queryVector: FloatArray,
        limit: Int = 20
    ): List<Pair<ImageEntity, Float>>  // (entity, distance)

    /** Insert or update an image entity */
    suspend fun upsert(entity: ImageEntity): Long

    /** Insert a batch of image entities */
    suspend fun upsertBatch(entities: List<ImageEntity>)

    /** Delete an image by ID */
    suspend fun delete(id: Long)

    /** Delete multiple images by ID */
    suspend fun deleteBatch(ids: List<Long>)

    /** Count total indexed images */
    suspend fun count(): Long

    /** Get database size on disk in bytes */
    suspend fun sizeOnDisk(): Long

    /** Find images by semantic tag */
    fun findByTag(tag: String): Flow<List<ImageEntity>>

    /** Find images without a semantic tag */
    fun findUntagged(): Flow<List<ImageEntity>>

    /** Check if a file path is already indexed */
    suspend fun isIndexed(filePath: String): Boolean
}
```

### 2.2 ObjectBox Implementation Notes

- All `Flow` return types use `ObjectBox.subscribe()` for reactive updates.
- Batch operations use `boxStore.runInTx {}` for atomic writes.
- HNSW queries return raw distance values; conversion to similarity scores happens in the feature layer.

---

## 3. MediaStore Scanner API (`entities/image/api`)

### 3.1 MediaStoreCatalogScanner Interface

```kotlin
interface MediaStoreCatalogScanner {
    /**
     * Discover all local images accessible via MediaStore.
     * @return Flow emitting batches of image metadata as discovered
     */
    fun scanLocalImages(): Flow<List<LocalImageMetadata>>

    /**
     * Find images that exist on disk but are not yet indexed in ObjectBox.
     * @return List of URIs to unindexed images
     */
    suspend fun findUnindexed(): List<UnindexedImage>

    /**
     * Get total count of images in MediaStore.
     */
    suspend fun totalMediaCount(): Int
}

data class LocalImageMetadata(
    val uri: Uri,
    val displayName: String,
    val filePath: String,
    val size: Long,
    val width: Int,
    val height: Int,
    val mimeType: String,
    val dateModified: Long
)

data class UnindexedImage(
    val uri: Uri,
    val filePath: String,
    val displayName: String
)
```

---

## 4. Configuration API (`entities/config/api`)

### 4.1 ConfigRepository Interface

```kotlin
interface ConfigRepository {
    /** Get current configuration (creates defaults if none exist) */
    suspend fun getConfig(): ConfigEntity

    /** Update configuration */
    suspend fun updateConfig(config: ConfigEntity)

    /** Reset to default values */
    suspend fun resetToDefaults()

    /** Observe configuration changes reactively */
    fun observeConfig(): Flow<ConfigEntity>
}
```

---

## 5. MVI Event Bus (Feature → Page Communication)

### 5.1 Base Contract

```kotlin
/** Base event interface — all feature events extend this */
interface MviEvent

/** Base state interface — all UI states extend this */
interface MviState

/** Base effect interface — one-shot side effects */
interface MviEffect
```

### 5.2 Communication Pattern

```
┌────────────┐     MviEvent      ┌──────────────┐    StateFlow     ┌──────────┐
│  Compose UI │  ──────────────▶  │  ViewModel   │  ──────────────▶  │ Compose  │
│  (Page)     │                   │  (Feature)   │                   │ UI State │
│             │  ◀──────────────  │              │                   │          │
│             │    SharedFlow     │              │                   │          │
│             │    (Effects)      │              │                   │          │
└────────────┘                   └──────────────┘                   └──────────┘
```

### 5.3 Threading Contract

| Operation | Dispatcher | Reason |
|:----------|:-----------|:-------|
| UI rendering | `Main` | Compose requirement |
| State updates | `Main` | StateFlow thread-safety |
| CLIP encoding | `Default` | CPU-intensive |
| DB queries | `IO` | Disk I/O |
| MediaStore scan | `IO` | Content resolver queries |
| Effect emission | `Main` | UI consumption |
