# Layer Specification: features (User Interactions & Actions)

> **Layer Position:** 3 — May import from `entities` and `shared`.

The `features` layer implements specific, **state-mutating actions** triggered by user interactions. Each feature encapsulates a complete business workflow with its own ViewModel, MVI events/states, and side effects.

---

## 1. Slice: search_images (Semantic Vector Search)

### 1.1 Purpose
Binds user search events to CLIP text encoding and ObjectBox HNSW vector queries, returning semantically ranked image results.

### 1.2 MVI Contract

```kotlin
// Events (User Intent)
sealed interface SearchEvent {
    data class UpdateQuery(val text: String) : SearchEvent
    data object TriggerSearch : SearchEvent
    data object ClearSearch : SearchEvent
}

// State (UI Model)
data class SearchState(
    val query: String = "",
    val results: List<SearchResult> = emptyList(),
    val isSearching: Boolean = false,
    val searchLatencyMs: Long = 0,
    val error: String? = null
)

data class SearchResult(
    val image: ImageEntity,
    val matchScore: Float,        // 0.0 to 1.0
    val matchPercent: Int          // 0 to 100
)

// Effects (One-Shot Side Effects)
sealed interface SearchEffect {
    data class ShowError(val message: String) : SearchEffect
    data object ScrollToTop : SearchEffect
}
```

### 1.3 Business Logic Pipeline

```
┌─────────────┐    ┌──────────────────┐    ┌────────────────┐    ┌──────────────┐
│ User types   │───▶│ CLIP Text Encode │───▶│ HNSW Nearest   │───▶│ Ranked       │
│ "neon sunset"│    │ → 512D vector vq │    │ Neighbor Query │    │ Results List │
└─────────────┘    └──────────────────┘    └────────────────┘    └──────────────┘
```

**Step-by-step:**

1. Accept the text query (e.g., *"neon sunset"*).
2. Encode via JNI → 512-dimensional unit vector $\mathbf{v}_q$.
3. Execute HNSW query in ObjectBox:
   ```kotlin
   box.query()
      .nearestNeighbors(ImageEntity_.embedding, queryVector, limit)
      .build().find()
   ```
4. Convert distance to matching score:
   $$\text{Score} = \frac{\cos\theta + 1}{2} \times 100\%$$
5. Sort results by descending score.
6. Update state with results and latency measurement.

### 1.4 Debounce Strategy

- Text input is debounced by **350ms** to avoid excessive JNI calls.
- If a new search is triggered while the previous one is in-flight, the previous coroutine is cancelled.
- Minimum query length: **2 characters**.

---

## 2. Slice: resolve_duplicates (Image Deduplication)

### 2.1 Purpose
Cross-compares all database vectors to locate duplicate or near-duplicate visual elements in the user's gallery.

### 2.2 MVI Contract

```kotlin
sealed interface DuplicateEvent {
    data object ScanForDuplicates : DuplicateEvent
    data class MarkAsKept(val imageId: Long) : DuplicateEvent
    data class MarkForDeletion(val imageId: Long) : DuplicateEvent
    data object DeleteMarked : DuplicateEvent
}

data class DuplicateState(
    val groups: List<DuplicateGroup> = emptyList(),
    val isScanning: Boolean = false,
    val totalDuplicates: Int = 0,
    val potentialSpaceSaved: Long = 0  // bytes
)

data class DuplicateGroup(
    val images: List<ImageEntity>,
    val similarity: Float  // cosine similarity within the group
)
```

### 2.3 Business Logic

1. Iterate through all indexed images in the database.
2. For each image, query its nearest neighbors with a high threshold.
3. Compute pairwise cosine similarity:
   $$\cos\theta = \sum_{k=1}^{512} u_k \cdot v_k$$
4. If $\cos\theta \ge 0.985$ (configurable), flag the pair as potential duplicates.
5. Group duplicates into clusters using Union-Find.
6. Present groups to the user for review.

### 2.4 Performance Optimization

- Process images in **batches of 32** to avoid memory pressure.
- Use `Dispatchers.Default` with a limited parallelism of 4 threads.
- Skip already-grouped images to avoid redundant comparisons.

---

## 3. Slice: index_gallery (Bulk Image Indexing)

### 3.1 Purpose
Scans the device gallery for unindexed images and processes them through the CLIP pipeline in batches.

### 3.2 MVI Contract

```kotlin
sealed interface IndexEvent {
    data object StartIndexing : IndexEvent
    data object PauseIndexing : IndexEvent
    data object ResumeIndexing : IndexEvent
    data object CancelIndexing : IndexEvent
}

data class IndexState(
    val status: IndexStatus = IndexStatus.IDLE,
    val totalImages: Int = 0,
    val processedImages: Int = 0,
    val currentImage: String? = null,
    val averageLatencyMs: Long = 0,
    val estimatedTimeRemaining: Long = 0  // millis
)

enum class IndexStatus {
    IDLE, SCANNING, INDEXING, PAUSED, COMPLETED, ERROR
}

sealed interface IndexEffect {
    data class ShowNotification(val progress: Int, val total: Int) : IndexEffect
}
```

### 3.3 Indexing Pipeline

```
┌──────────────┐    ┌───────────────┐    ┌──────────────┐    ┌───────────────┐
│ MediaStore    │───▶│ Load Bitmap   │───▶│ CLIP Image   │───▶│ Store in      │
│ Catalog Scan │    │ (resize 224²) │    │ Encode → 512D│    │ ObjectBox     │
└──────────────┘    └───────────────┘    └──────────────┘    └───────────────┘
```

1. **Scan:** Discover unindexed URIs via `MediaStoreCatalogScanner`.
2. **Load:** Decode each URI into a `Bitmap`, resize to 224×224 (CLIP input size).
3. **Encode:** Pass bitmap to `ClipJniBridge.nativeEncodeImage()` → 512D vector.
4. **Store:** Create `ImageEntity` with embedding and metadata, persist to ObjectBox.
5. **Progress:** Emit progress updates to the UI via StateFlow.

### 3.4 Foreground Service

Long-running indexing operations use a **Foreground Service** with a persistent notification showing:
- Current progress (e.g., "Processing 142/1,203 images")
- Estimated time remaining
- Pause/Cancel actions
