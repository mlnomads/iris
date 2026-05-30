# Layer Specification: entities (Business Domains & DB Schemas)

> **Layer Position:** 4 — May import from `shared` only.

The `entities` layer houses core business data structures, local MediaStore catalog scanners, and local vector database schemas. These are the **fundamental data types** that the rest of the application operates on.

---

## 1. Slice: image (Image Embedding Domain)

### 1.1 Segment: api — ObjectBox HNSW Entity Schema

`ImageEntity` represents an indexed local image file. To execute nearest-neighbor queries in sub-millisecond times directly on mobile, we declare a 512-dimensional `@HnswIndex`:

```kotlin
@Entity
data class ImageEntity(
    @Id var id: Long = 0,

    /** Absolute file path on device storage */
    @Index var filePath: String = "",

    /** Human-readable filename (e.g. "IMG_20240115_142301.jpg") */
    var fileName: String = "",

    /** File size in bytes for duplicate detection */
    var fileSize: Long = 0,

    /** Epoch millis when this image was first indexed */
    var dateIndexed: Long = System.currentTimeMillis(),

    /** CLIP ViT-B/32 embedding — 512-dimensional unit vector */
    @HnswIndex(dimensions = 512, distanceType = HnswIndex.DistanceType.COSINE)
    var embedding: FloatArray = FloatArray(0),

    /** Optional semantic tag assigned by clustering (e.g. "Nature", "Food") */
    var semanticTag: String? = null,

    /** MIME type of the image (e.g. "image/jpeg") */
    var mimeType: String = "",

    /** Width in pixels */
    var width: Int = 0,

    /** Height in pixels */
    var height: Int = 0
)
```

### 1.2 HNSW Index Configuration

| Parameter | Value | Rationale |
|:----------|:------|:----------|
| **Dimensions** | 512 | ViT-B/32 output dimension |
| **Distance Type** | Cosine | Normalized vectors → cosine = 1 - dot product |
| **M** (Max connections) | 16 | Balanced recall/memory for mobile |
| **EF Construction** | 200 | Higher = better index quality, slower build |
| **EF Search** | 100 | Higher = better recall, slower query |

### 1.3 Query Patterns

```kotlin
// Nearest-neighbor search
fun searchSimilar(queryVector: FloatArray, limit: Int = 20): List<ImageEntity> {
    return box.query()
        .nearestNeighbors(ImageEntity_.embedding, queryVector, limit)
        .build()
        .find()
}

// All images with a specific tag
fun findByTag(tag: String): List<ImageEntity> {
    return box.query(ImageEntity_.semanticTag.equal(tag))
        .build()
        .find()
}

// Untagged images (pending classification)
fun findUntagged(): List<ImageEntity> {
    return box.query(ImageEntity_.semanticTag.isNull())
        .build()
        .find()
}
```

---

## 2. Slice: image — Segment: api (Local MediaStore Catalog Scanner)

The `MediaStoreCatalogScanner` discovers local images that have not yet been indexed by Iris.

### 2.1 Scanning Pipeline

```
┌──────────────┐    ┌───────────────────┐    ┌──────────────────┐    ┌───────────────┐
│ ContentResolver│───▶│ MediaStore Query  │───▶│ Compare with DB  │───▶│ Unindexed URIs│
│ (System API)  │    │ Images.Media.*    │    │ (ObjectBox paths)│    │ (to process)  │
└──────────────┘    └───────────────────┘    └──────────────────┘    └───────────────┘
```

### 2.2 MediaStore Query Columns

```kotlin
val projection = arrayOf(
    MediaStore.Images.Media._ID,
    MediaStore.Images.Media.DISPLAY_NAME,
    MediaStore.Images.Media.DATA,           // Absolute file path
    MediaStore.Images.Media.SIZE,
    MediaStore.Images.Media.WIDTH,
    MediaStore.Images.Media.HEIGHT,
    MediaStore.Images.Media.MIME_TYPE,
    MediaStore.Images.Media.DATE_MODIFIED
)

val selection = "${MediaStore.Images.Media.MIME_TYPE} IN (?, ?, ?)"
val selectionArgs = arrayOf("image/jpeg", "image/png", "image/webp")
val sortOrder = "${MediaStore.Images.Media.DATE_MODIFIED} DESC"
```

### 2.3 Diff Algorithm

1. Query all image paths from MediaStore.
2. Query all indexed `filePath` values from ObjectBox.
3. Compute the set difference: `unindexed = mediaStorePaths - objectBoxPaths`.
4. Return `unindexed` as a `Flow<List<Uri>>` for incremental processing.

---

## 3. Slice: config (System Configuration Domain)

### 3.1 Configuration Entity

```kotlin
@Entity
data class ConfigEntity(
    @Id var id: Long = 0,

    /** Path to the GGUF model file on device storage */
    var modelPath: String = "",

    /** Number of CPU threads for inference (default: 4) */
    var inferenceThreads: Int = 4,

    /** Batch size for bulk indexing (images per batch) */
    var batchSize: Int = 8,

    /** Whether to use GPU acceleration if available */
    var useGpuAcceleration: Boolean = false,

    /** Maximum number of search results to return */
    var maxSearchResults: Int = 50,

    /** Cosine similarity threshold for duplicate detection */
    var duplicateThreshold: Float = 0.985f,

    /** Auto-index new images when they appear */
    var autoIndexEnabled: Boolean = true
)
```

### 3.2 Default Configuration

| Setting | Default | Valid Range |
|:--------|:--------|:------------|
| Inference Threads | 4 | 1–8 |
| Batch Size | 8 | 1–32 |
| GPU Acceleration | false | true/false |
| Max Search Results | 50 | 10–200 |
| Duplicate Threshold | 0.985 | 0.90–0.999 |
| Auto-Index | true | true/false |
