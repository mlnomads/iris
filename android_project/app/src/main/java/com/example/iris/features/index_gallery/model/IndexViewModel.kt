package com.example.iris.features.index_gallery.model

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.lifecycle.viewModelScope
import com.example.iris.entities.config.api.ConfigRepository
import com.example.iris.entities.image.api.ImageEntity
import com.example.iris.entities.image.api.ImageRepository
import com.example.iris.entities.image.api.LocalImageMetadata
import com.example.iris.entities.image.api.MediaStoreCatalogScanner
import com.example.iris.shared.ml.ClipJniBridge
import com.example.iris.shared.ui_kit.BaseViewModel
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlin.coroutines.coroutineContext
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import javax.inject.Inject

// ═══════════════════════════════════════════════════════════════════════
// MVI Contract
// ═══════════════════════════════════════════════════════════════════════

/** Events dispatched by the UI to control the indexing pipeline. */
sealed interface IndexEvent {
    /** Begin (or restart) the full indexing run. */
    data object StartIndexing : IndexEvent

    /** Pause the current run; can be resumed later. */
    data object PauseIndexing : IndexEvent

    /** Resume a previously paused run. */
    data object ResumeIndexing : IndexEvent

    /** Cancel the current run entirely and reset progress. */
    data object CancelIndexing : IndexEvent
}

/**
 * Immutable UI state for the gallery indexing screen.
 *
 * @property status               current phase of the pipeline.
 * @property totalImages           number of images to process in this run.
 * @property processedImages       number of images already encoded and stored.
 * @property currentImage          display name of the image being processed right now.
 * @property averageLatencyMs      rolling average encoding time per image, in ms.
 * @property estimatedTimeRemaining estimated wall-clock ms until completion.
 */
data class IndexState(
    val status: IndexStatus = IndexStatus.IDLE,
    val totalImages: Int = 0,
    val processedImages: Int = 0,
    val currentImage: String? = null,
    val averageLatencyMs: Long = 0,
    val estimatedTimeRemaining: Long = 0
)

/** Phases of the indexing pipeline. */
enum class IndexStatus {
    /** No work has started. */
    IDLE,
    /** Querying MediaStore for unindexed images. */
    SCANNING,
    /** Actively encoding and storing embeddings. */
    INDEXING,
    /** User paused the pipeline. */
    PAUSED,
    /** All images have been processed. */
    COMPLETED,
    /** An unrecoverable error occurred. */
    ERROR
}

/** One-shot side effects consumed by the UI layer. */
sealed interface IndexEffect {
    /** Request the UI to update a foreground notification with progress. */
    data class ShowNotification(val progress: Int, val total: Int) : IndexEffect

    /** Report an error to the user. */
    data class ShowError(val message: String) : IndexEffect
}

// ═══════════════════════════════════════════════════════════════════════
// ViewModel
// ═══════════════════════════════════════════════════════════════════════

/**
 * Orchestrates the batch-indexing pipeline:
 *
 * 1. **Scan** – query [MediaStoreCatalogScanner] for images not yet in the
 *    local ObjectBox database.
 * 2. **Encode** – for each image, load and resize a [Bitmap] to 224×224,
 *    then extract a 512-dim CLIP embedding via [ClipJniBridge].
 * 3. **Store** – persist the [ImageEntity] (with its embedding) through
 *    [ImageRepository].
 *
 * The pipeline supports **pause / resume** (via coroutine [Job] cancellation
 * and re-launch from the bookmark position) and emits real-time progress
 * so the UI can render a progress bar and ETA.
 */
@HiltViewModel
class IndexViewModel @Inject constructor(
    private val clipBridge: ClipJniBridge,
    private val imageRepository: ImageRepository,
    private val mediaScanner: MediaStoreCatalogScanner,
    private val configRepository: ConfigRepository,
    @ApplicationContext private val appContext: Context
) : BaseViewModel<IndexState, IndexEvent, IndexEffect>(IndexState()) {

    companion object {
        /** Default target size if config is unreachable. */
        private const val DEFAULT_RESIZE_PX = 224
    }

    /** Handle to the running indexing coroutine. */
    private var indexJob: Job? = null

    /**
     * Bookmark: images remaining when the pipeline was paused, so we can
     * resume without re-scanning.
     */
    private var pendingImages: List<LocalImageMetadata> = emptyList()

    /** Cumulative encoding time (ns) for average-latency calculation. */
    private var totalEncodingNs: Long = 0

    // ── Event dispatch ──────────────────────────────────────────────────

    override fun onEvent(event: IndexEvent) {
        when (event) {
            IndexEvent.StartIndexing  -> startIndexing()
            IndexEvent.PauseIndexing  -> pauseIndexing()
            IndexEvent.ResumeIndexing -> resumeIndexing()
            IndexEvent.CancelIndexing -> cancelIndexing()
        }
    }

    // ── Pipeline control ────────────────────────────────────────────────

    private fun startIndexing() {
        if (currentState.status == IndexStatus.INDEXING ||
            currentState.status == IndexStatus.SCANNING
        ) return

        // Reset counters.
        totalEncodingNs = 0
        pendingImages = emptyList()

        updateState {
            IndexState(status = IndexStatus.SCANNING)
        }

        indexJob = viewModelScope.launch {
            try {
                // ── Phase 1: Scan ───────────────────────────────────────
                // Collect all currently indexed file paths to diff against
                // MediaStore.
                val indexedPaths = buildIndexedPathSet()

                val unindexed = mediaScanner.findUnindexed(indexedPaths)

                if (unindexed.isEmpty()) {
                    updateState {
                        it.copy(
                            status = IndexStatus.COMPLETED,
                            totalImages = 0,
                            processedImages = 0
                        )
                    }
                    return@launch
                }

                pendingImages = unindexed
                updateState {
                    it.copy(
                        status = IndexStatus.INDEXING,
                        totalImages = unindexed.size,
                        processedImages = 0
                    )
                }

                // ── Phase 2: Encode & Store ─────────────────────────────
                val config = configRepository.get()
                processImages(unindexed, config.batchSize, DEFAULT_RESIZE_PX)
            } catch (e: CancellationException) {
                // Normal cancellation (pause / cancel) — don't treat as error.
                throw e
            } catch (e: Exception) {
                updateState { it.copy(status = IndexStatus.ERROR, currentImage = null) }
                emitEffect(IndexEffect.ShowError(e.localizedMessage ?: "Indexing failed."))
            }
        }
    }

    private fun pauseIndexing() {
        if (currentState.status != IndexStatus.INDEXING) return
        indexJob?.cancel()
        updateState { it.copy(status = IndexStatus.PAUSED, currentImage = null) }
    }

    private fun resumeIndexing() {
        if (currentState.status != IndexStatus.PAUSED) return
        if (pendingImages.isEmpty()) return

        // Slice off already-processed images so we pick up where we left off.
        val remaining = pendingImages.drop(currentState.processedImages)
        if (remaining.isEmpty()) {
            updateState { it.copy(status = IndexStatus.COMPLETED) }
            return
        }

        updateState { it.copy(status = IndexStatus.INDEXING) }

        indexJob = viewModelScope.launch {
            try {
                val config = configRepository.get()
                processImages(remaining, config.batchSize, DEFAULT_RESIZE_PX)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                updateState { it.copy(status = IndexStatus.ERROR, currentImage = null) }
                emitEffect(IndexEffect.ShowError(e.localizedMessage ?: "Indexing failed."))
            }
        }
    }

    private fun cancelIndexing() {
        indexJob?.cancel()
        pendingImages = emptyList()
        totalEncodingNs = 0
        updateState { IndexState() } // back to IDLE
    }

    // ── Core processing loop ────────────────────────────────────────────

    /**
     * Iterate over [images], encoding each into a CLIP embedding and
     * persisting it. Progress state is updated after every batch.
     */
    private suspend fun processImages(
        images: List<LocalImageMetadata>,
        batchSize: Int,
        resizeTarget: Int
    ) {
        val batches = images.chunked(batchSize)

        for (batch in batches) {
            // Check cancellation at the batch boundary.
            coroutineContext.ensureActive()

            val entities = mutableListOf<ImageEntity>()

            for (meta in batch) {
                coroutineContext.ensureActive()

                updateState { it.copy(currentImage = meta.displayName) }

                try {
                    // Load and resize bitmap on I/O dispatcher.
                    val bitmap = withContext(Dispatchers.IO) {
                        loadAndResizeBitmap(meta.uri, resizeTarget)
                    } ?: continue // skip unreadable files

                    // Encode via CLIP (CPU-heavy).
                    val encodeStartNs = System.nanoTime()
                    val embedding = withContext(Dispatchers.Default) {
                        clipBridge.extractImageEmbedding(bitmap)
                    }
                    val encodeElapsedNs = System.nanoTime() - encodeStartNs
                    totalEncodingNs += encodeElapsedNs

                    // Recycle the bitmap immediately to free native memory.
                    bitmap.recycle()

                    if (embedding.isEmpty()) continue

                    entities += ImageEntity(
                        filePath = meta.filePath,
                        fileName = meta.displayName,
                        fileSize = meta.size,
                        fileAddedDate = meta.dateModified,
                        dateIndexed = System.currentTimeMillis(),
                        embedding = embedding
                    )
                } catch (e: CancellationException) {
                    throw e
                } catch (_: Exception) {
                    // Log but skip individual failures.
                    continue
                }
            }

            // Persist the batch via the repository.
            if (entities.isNotEmpty()) {
                withContext(Dispatchers.IO) {
                    imageRepository.upsertBatch(entities)
                }
            }

            // Update progress counters.
            val newProcessed = currentState.processedImages + batch.size
            val avgMs = if (newProcessed > 0) {
                totalEncodingNs / newProcessed / 1_000_000
            } else 0L
            val remaining = currentState.totalImages - newProcessed
            val etaMs = avgMs * remaining

            updateState {
                it.copy(
                    processedImages = newProcessed,
                    averageLatencyMs = avgMs,
                    estimatedTimeRemaining = etaMs
                )
            }

            emitEffect(IndexEffect.ShowNotification(newProcessed, currentState.totalImages))
        }

        // All done.
        updateState { it.copy(status = IndexStatus.COMPLETED, currentImage = null) }
    }

    // ── Helpers ─────────────────────────────────────────────────────────

    /**
     * Build the set of already-indexed file paths by collecting the
     * reactive [ImageRepository.getAll] flow once.
     */
    private suspend fun buildIndexedPathSet(): Set<String> =
        withContext(Dispatchers.IO) {
            imageRepository.getAll()
                .first()
                .mapTo(mutableSetOf()) { it.filePath }
        }

    /**
     * Loads an image from a content [uri] and returns a [Bitmap] scaled
     * to [targetSize] × [targetSize] pixels (ARGB_8888).
     *
     * Returns `null` if the image cannot be decoded.
     */
    private fun loadAndResizeBitmap(uri: Uri, targetSize: Int): Bitmap? {
        return try {
            // First pass: decode bounds only.
            val options = BitmapFactory.Options().apply {
                inJustDecodeBounds = true
            }
            appContext.contentResolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, options)
            }

            // Calculate inSampleSize for efficient memory use.
            options.inSampleSize = calculateInSampleSize(options, targetSize, targetSize)
            options.inJustDecodeBounds = false
            options.inPreferredConfig = Bitmap.Config.ARGB_8888

            // Second pass: decode the actual pixels.
            val rawBitmap = appContext.contentResolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, options)
            } ?: return null

            // Exact resize to the model's expected input dimensions.
            val scaled = Bitmap.createScaledBitmap(rawBitmap, targetSize, targetSize, true)
            if (scaled !== rawBitmap) rawBitmap.recycle()
            scaled
        } catch (_: Exception) {
            null
        }
    }

    /**
     * Computes the largest power-of-two inSampleSize that keeps both
     * dimensions ≥ [reqWidth] × [reqHeight].
     */
    private fun calculateInSampleSize(
        options: BitmapFactory.Options,
        reqWidth: Int,
        reqHeight: Int
    ): Int {
        val (height, width) = options.outHeight to options.outWidth
        var inSampleSize = 1

        if (height > reqHeight || width > reqWidth) {
            val halfHeight = height / 2
            val halfWidth = width / 2
            while (halfHeight / inSampleSize >= reqHeight &&
                halfWidth / inSampleSize >= reqWidth
            ) {
                inSampleSize *= 2
            }
        }
        return inSampleSize
    }
}
