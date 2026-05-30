package com.example.iris.features.search_images.model

import androidx.lifecycle.viewModelScope
import com.example.iris.entities.image.api.ImageEntity
import com.example.iris.entities.image.api.ImageRepository
import com.example.iris.shared.ml.ClipJniBridge
import com.example.iris.shared.ui_kit.BaseViewModel
import com.example.iris.shared.util.toMatchPercent
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.flow.collect
import javax.inject.Inject

// ═══════════════════════════════════════════════════════════════════════
// MVI Contract
// ═══════════════════════════════════════════════════════════════════════

/** Events dispatched by the UI into [SearchViewModel]. */
sealed interface SearchEvent {
    /** User typed or edited the search query text. */
    data class UpdateQuery(val text: String) : SearchEvent

    /** Explicit search trigger (e.g. keyboard "Search" action). */
    data object TriggerSearch : SearchEvent

    /** Clear the query and all results. */
    data object ClearSearch : SearchEvent

    /** Import manually picked images and index them. */
    data class ImportImages(val uris: List<android.net.Uri>, val context: android.content.Context) : SearchEvent
}

/**
 * Immutable UI state emitted by [SearchViewModel].
 *
 * @property query          current search text.
 * @property results        ranked list of matching images.
 * @property isSearching    true while a CLIP encode + HNSW query is in flight.
 * @property searchLatencyMs elapsed wall-clock time of the last search, in ms.
 * @property error          human-readable error message, or null.
 */
data class SearchState(
    val query: String = "",
    val results: List<SearchResult> = emptyList(),
    val isSearching: Boolean = false,
    val searchLatencyMs: Long = 0,
    val error: String? = null
)

/**
 * A single search hit containing the matched [ImageEntity], the raw
 * cosine-similarity score, and a human-friendly percentage.
 */
data class SearchResult(
    val image: ImageEntity,
    /** Raw mathematical cosine similarity in [-1, 1]. */
    val matchScore: Float,
    /** Similarity mapped to [0, 100] percentage via `Float.toMatchPercent()`. */
    val matchPercent: Int
)

/** One-shot side effects consumed by the UI layer. */
sealed interface SearchEffect {
    /** Display a transient error message (snackbar / toast). */
    data class ShowError(val message: String) : SearchEffect

    /** Scroll the result list back to the top after new results arrive. */
    data object ScrollToTop : SearchEffect
}

// ═══════════════════════════════════════════════════════════════════════
// ViewModel
// ═══════════════════════════════════════════════════════════════════════

/**
 * Semantic image search powered by on-device CLIP text encoding and
 * ObjectBox HNSW nearest-neighbor retrieval.
 *
 * ### Behaviour
 * - Text input is **debounced by 350 ms** so rapid typing does not
 *   flood the native encoder.
 * - Queries shorter than [MIN_QUERY_LENGTH] characters are ignored.
 * - Any in-flight search is **cancelled** when a new query arrives.
 * - Cosine similarity from the repository is converted to a
 *   human-readable percentage via [Float.toMatchPercent].
 * - Latency is measured with [System.nanoTime] for nanosecond precision.
 */
@HiltViewModel
class SearchViewModel @Inject constructor(
    private val clipBridge: ClipJniBridge,
    private val imageRepository: ImageRepository
) : BaseViewModel<SearchState, SearchEvent, SearchEffect>(SearchState()) {

    companion object {
        /** Debounce window for live-as-you-type search. */
        private const val DEBOUNCE_MS = 350L

        /** Queries shorter than this are not dispatched. */
        private const val MIN_QUERY_LENGTH = 2

        /** Maximum results per query. */
        private const val MAX_RESULTS = 30
    }

    /** Handle to the currently running search coroutine (for cancellation). */
    private var searchJob: Job? = null

    init {
        viewModelScope.launch {
            imageRepository.getAll().collect { entities ->
                if (currentState.query.length < MIN_QUERY_LENGTH) {
                    val results = entities.map { entity ->
                        SearchResult(
                            image = entity,
                            matchScore = 1f,
                            matchPercent = 100
                        )
                    }
                    updateState { it.copy(results = results) }
                }
            }
        }
    }

    // ── Event dispatch ──────────────────────────────────────────────────

    override fun onEvent(event: SearchEvent) {
        when (event) {
            is SearchEvent.UpdateQuery -> onQueryUpdated(event.text)
            is SearchEvent.TriggerSearch -> executeSearch(currentState.query)
            is SearchEvent.ClearSearch -> onClearSearch()
            is SearchEvent.ImportImages -> importImages(event.uris, event.context)
        }
    }

    // ── Internal handlers ───────────────────────────────────────────────

    /**
     * Called every time the query text changes. Updates state immediately
     * and schedules a debounced search.
     */
    private fun onQueryUpdated(text: String) {
        updateState { it.copy(query = text, error = null) }

        // Cancel any pending debounce / in-flight search.
        searchJob?.cancel()

        if (text.length < MIN_QUERY_LENGTH) {
            // Not enough characters — clear results silently.
            updateState { it.copy(results = emptyList(), isSearching = false, searchLatencyMs = 0) }
            return
        }

        // Start a debounced search.
        searchJob = viewModelScope.launch {
            delay(DEBOUNCE_MS)
            performSearch(text)
        }
    }

    /**
     * Explicit search (e.g. user pressed the search key). Bypasses debounce.
     */
    private fun executeSearch(query: String) {
        if (query.length < MIN_QUERY_LENGTH) {
            emitEffect(SearchEffect.ShowError("Please enter at least $MIN_QUERY_LENGTH characters."))
            return
        }

        searchJob?.cancel()
        searchJob = viewModelScope.launch {
            performSearch(query)
        }
    }

    /**
     * Core search pipeline:
     * 1. Encode text → 512-dim CLIP vector (CPU-bound, on [Dispatchers.Default]).
     * 2. HNSW nearest-neighbor query (I/O-bound, done inside repository).
     * 3. Convert cosine similarity → human-readable percentage.
     */
    private suspend fun performSearch(query: String) {
        updateState { it.copy(isSearching = true, error = null) }

        val startNs = System.nanoTime()

        try {
            // 1. CLIP text encoding on a background thread.
            val queryVector = withContext(Dispatchers.Default) {
                clipBridge.extractTextEmbedding(query)
            }

            if (queryVector.isEmpty()) {
                updateState { it.copy(isSearching = false, error = "CLIP model not initialised.") }
                emitEffect(SearchEffect.ShowError("CLIP model is not loaded. Please initialise it first."))
                return
            }

            // 2. HNSW query via repository (returns similarity ∈ [-1, 1]).
            val rawResults: List<Pair<ImageEntity, Float>> =
                imageRepository.searchSimilar(queryVector, MAX_RESULTS)

            val mapped = rawResults.map { (entity, similarity) ->
                SearchResult(
                    image = entity,
                    matchScore = similarity.coerceIn(-1f, 1f),
                    matchPercent = similarity.toMatchPercent()
                )
            }

            val elapsedMs = (System.nanoTime() - startNs) / 1_000_000

            updateState {
                it.copy(
                    results = mapped,
                    isSearching = false,
                    searchLatencyMs = elapsedMs,
                    error = null
                )
            }

            if (mapped.isNotEmpty()) {
                emitEffect(SearchEffect.ScrollToTop)
            }
        } catch (e: Exception) {
            val elapsedMs = (System.nanoTime() - startNs) / 1_000_000
            updateState {
                it.copy(
                    isSearching = false,
                    searchLatencyMs = elapsedMs,
                    error = e.localizedMessage ?: "Search failed."
                )
            }
            emitEffect(SearchEffect.ShowError(e.localizedMessage ?: "An unexpected error occurred."))
        }
    }

    /** Reset the search bar and result list to the initial state. */
    private fun onClearSearch() {
        searchJob?.cancel()
        updateState { SearchState() }
    }

    private fun importImages(uris: List<android.net.Uri>, context: android.content.Context) {
        viewModelScope.launch {
            updateState { it.copy(isSearching = true) }
            try {
                withContext(Dispatchers.IO) {
                    for (uri in uris) {
                        var displayName = "imported_${System.currentTimeMillis()}.jpg"
                        var size = 0L
                        var width = 0
                        var height = 0

                        context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
                            val nameIndex = cursor.getColumnIndex(android.provider.OpenableColumns.DISPLAY_NAME)
                            val sizeIndex = cursor.getColumnIndex(android.provider.OpenableColumns.SIZE)
                            if (cursor.moveToFirst()) {
                                if (nameIndex != -1) displayName = cursor.getString(nameIndex)
                                if (sizeIndex != -1) size = cursor.getLong(sizeIndex)
                            }
                        }

                        // Copy the image file permanently to internal storage to prevent permission loss
                        val uniqueName = "imported_${System.currentTimeMillis()}_$displayName"
                        val localFile = java.io.File(context.filesDir, uniqueName)
                        try {
                            context.contentResolver.openInputStream(uri)?.use { input ->
                                localFile.outputStream().use { output ->
                                    input.copyTo(output)
                                }
                            }
                        } catch (e: Exception) {
                            android.util.Log.e("SearchViewModel", "Failed to copy image to internal storage: ${e.localizedMessage}")
                            continue
                        }

                        val options = android.graphics.BitmapFactory.Options().apply {
                            inJustDecodeBounds = true
                        }
                        android.graphics.BitmapFactory.decodeFile(localFile.absolutePath, options)
                        width = options.outWidth
                        height = options.outHeight

                        val targetSize = 224
                        var inSampleSize = 1
                        if (options.outHeight > targetSize || options.outWidth > targetSize) {
                            val halfHeight = options.outHeight / 2
                            val halfWidth = options.outWidth / 2
                            while (halfHeight / inSampleSize >= targetSize && halfWidth / inSampleSize >= targetSize) {
                                inSampleSize *= 2
                            }
                        }

                        val decodeOptions = android.graphics.BitmapFactory.Options().apply {
                            inSampleSize = inSampleSize
                        }
                        val rawBitmap = android.graphics.BitmapFactory.decodeFile(localFile.absolutePath, decodeOptions) ?: continue

                        val scaledBitmap = android.graphics.Bitmap.createScaledBitmap(rawBitmap, targetSize, targetSize, true)
                        if (scaledBitmap != rawBitmap) {
                            rawBitmap.recycle()
                        }

                        val embedding = clipBridge.extractImageEmbedding(scaledBitmap)
                        scaledBitmap.recycle()

                        if (embedding.isNotEmpty()) {
                            val entity = ImageEntity(
                                filePath = localFile.absolutePath,
                                fileName = displayName,
                                fileSize = size,
                                width = width,
                                height = height,
                                fileAddedDate = System.currentTimeMillis(),
                                dateIndexed = System.currentTimeMillis(),
                                embedding = embedding
                            )
                            imageRepository.upsert(entity)
                        }
                    }
                }
                emitEffect(SearchEffect.ShowError("Images imported successfully!"))
            } catch (e: Exception) {
                emitEffect(SearchEffect.ShowError("Failed to import: ${e.localizedMessage}"))
            } finally {
                updateState { it.copy(isSearching = false) }
            }
        }
    }
}