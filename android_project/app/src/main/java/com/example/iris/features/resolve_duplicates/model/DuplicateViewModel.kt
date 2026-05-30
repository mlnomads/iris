package com.example.iris.features.resolve_duplicates.model

import androidx.lifecycle.viewModelScope
import com.example.iris.entities.config.api.ConfigRepository
import com.example.iris.entities.image.api.ImageEntity
import com.example.iris.entities.image.api.ImageRepository
import com.example.iris.shared.ui_kit.BaseViewModel
import com.example.iris.shared.util.cosineSimilarity
import dagger.hilt.android.lifecycle.HiltViewModel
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

/** Events dispatched by the UI to the duplicate-resolution feature. */
sealed interface DuplicateEvent {
    /** Kick off a full scan for duplicate image pairs. */
    data object StartScan : DuplicateEvent

    /** Cancel an in-progress scan. */
    data object CancelScan : DuplicateEvent

    /**
     * Toggle whether a specific image inside a duplicate group is
     * marked for deletion.
     */
    data class ToggleImageSelection(val imageId: Long) : DuplicateEvent

    /** Delete every image that has been marked for deletion. */
    data object DeleteSelected : DuplicateEvent

    /** Auto-select all but the "best" image in every group (largest file). */
    data object AutoSelectDuplicates : DuplicateEvent
}

/**
 * Immutable UI state for the duplicate-resolution screen.
 *
 * @property status            current phase.
 * @property groups            detected duplicate clusters.
 * @property selectedForDeletion IDs of images the user has marked for removal.
 * @property potentialSpaceSaved total bytes reclaimable if selected images are deleted.
 * @property scanProgress      0..100 percentage of the pairwise scan completed.
 */
data class DuplicateState(
    val status: DuplicateStatus = DuplicateStatus.IDLE,
    val groups: List<DuplicateGroup> = emptyList(),
    val selectedForDeletion: Set<Long> = emptySet(),
    val potentialSpaceSaved: Long = 0,
    val scanProgress: Int = 0,
    val error: String? = null
)

/** Phases of the duplicate-detection pipeline. */
enum class DuplicateStatus {
    IDLE, SCANNING, COMPLETED, ERROR
}

/**
 * A cluster of images whose pairwise cosine similarity is at or above
 * the configured threshold.
 *
 * @property images          all entities in the cluster.
 * @property maxSimilarity   highest similarity found within the cluster.
 * @property totalSize       sum of [ImageEntity.fileSize] for every member.
 */
data class DuplicateGroup(
    val images: List<ImageEntity>,
    val maxSimilarity: Float,
    val totalSize: Long
)

/** One-shot side effects consumed by the UI layer. */
sealed interface DuplicateEffect {
    /** Inform the user about scan completion. */
    data class ShowResult(val groupCount: Int, val spaceSaved: Long) : DuplicateEffect

    /** Report an error to the user. */
    data class ShowError(val message: String) : DuplicateEffect

    /** Confirm that selected images were deleted. */
    data class DeletionComplete(val deletedCount: Int) : DuplicateEffect
}

// ═══════════════════════════════════════════════════════════════════════
// ViewModel
// ═══════════════════════════════════════════════════════════════════════

/**
 * Detects visually-duplicate images by comparing CLIP embeddings stored
 * in ObjectBox, then lets the user pick which copies to delete.
 *
 * ### Algorithm
 * 1. Load all [ImageEntity] embeddings from the repository.
 * 2. Compute pairwise **cosine similarity** for every pair using the
 *    shared [cosineSimilarity] extension.
 * 3. Pairs whose similarity ≥ the threshold (from [ConfigRepository])
 *    are linked together.
 * 4. A **Union-Find** (disjoint-set) data structure groups linked images
 *    into clusters.
 * 5. Each cluster becomes a [DuplicateGroup] shown to the user.
 *
 * Pairwise comparison is O(n²) but runs on [Dispatchers.Default] and can
 * be cancelled at any time.
 */
@HiltViewModel
class DuplicateViewModel @Inject constructor(
    private val imageRepository: ImageRepository,
    private val configRepository: ConfigRepository
) : BaseViewModel<DuplicateState, DuplicateEvent, DuplicateEffect>(DuplicateState()) {

    /** Handle to the running scan coroutine. */
    private var scanJob: Job? = null

    // ── Event dispatch ──────────────────────────────────────────────────

    override fun onEvent(event: DuplicateEvent) {
        when (event) {
            DuplicateEvent.StartScan           -> startScan()
            DuplicateEvent.CancelScan          -> cancelScan()
            is DuplicateEvent.ToggleImageSelection -> toggleSelection(event.imageId)
            DuplicateEvent.DeleteSelected      -> deleteSelected()
            DuplicateEvent.AutoSelectDuplicates -> autoSelectDuplicates()
        }
    }

    // ── Scan lifecycle ──────────────────────────────────────────────────

    private fun startScan() {
        if (currentState.status == DuplicateStatus.SCANNING) return

        updateState {
            DuplicateState(status = DuplicateStatus.SCANNING, scanProgress = 0)
        }

        scanJob = viewModelScope.launch {
            try {
                val config = configRepository.get()
                val threshold = config.duplicateThreshold

                // Collect all entities from the reactive Flow once.
                val allImages = withContext(Dispatchers.IO) {
                    imageRepository.getAll().first()
                }

                if (allImages.size < 2) {
                    updateState {
                        it.copy(status = DuplicateStatus.COMPLETED, groups = emptyList())
                    }
                    emitEffect(DuplicateEffect.ShowResult(0, 0))
                    return@launch
                }

                // Run pairwise comparison on a background dispatcher.
                val groups = withContext(Dispatchers.Default) {
                    findDuplicateGroups(allImages, threshold)
                }

                val spaceSaved = groups.sumOf { group ->
                    // Space saved = total size minus the largest file (the one we keep).
                    group.totalSize - (group.images.maxOfOrNull { it.fileSize } ?: 0L)
                }

                updateState {
                    it.copy(
                        status = DuplicateStatus.COMPLETED,
                        groups = groups,
                        potentialSpaceSaved = spaceSaved,
                        scanProgress = 100
                    )
                }

                emitEffect(DuplicateEffect.ShowResult(groups.size, spaceSaved))
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                updateState {
                    it.copy(
                        status = DuplicateStatus.ERROR,
                        error = e.localizedMessage ?: "Scan failed."
                    )
                }
                emitEffect(DuplicateEffect.ShowError(e.localizedMessage ?: "Duplicate scan failed."))
            }
        }
    }

    private fun cancelScan() {
        scanJob?.cancel()
        updateState { DuplicateState() }
    }

    // ── Selection helpers ───────────────────────────────────────────────

    /**
     * Flip the deletion-selection state of a single image. Recalculates
     * potential space savings.
     */
    private fun toggleSelection(imageId: Long) {
        val current = currentState.selectedForDeletion.toMutableSet()
        if (imageId in current) current.remove(imageId) else current.add(imageId)

        val spaceSaved = calculateSpaceSaved(currentState.groups, current)
        updateState {
            it.copy(selectedForDeletion = current, potentialSpaceSaved = spaceSaved)
        }
    }

    /**
     * Automatically select every image in each group **except** the one
     * with the largest file size (heuristic for "best quality").
     */
    private fun autoSelectDuplicates() {
        val toSelect = mutableSetOf<Long>()

        for (group in currentState.groups) {
            if (group.images.size < 2) continue
            val bestId = group.images.maxByOrNull { it.fileSize }?.id ?: continue
            for (img in group.images) {
                if (img.id != bestId) toSelect.add(img.id)
            }
        }

        val spaceSaved = calculateSpaceSaved(currentState.groups, toSelect)
        updateState {
            it.copy(selectedForDeletion = toSelect, potentialSpaceSaved = spaceSaved)
        }
    }

    /**
     * Delete all selected images from the vector database and refresh
     * the duplicate groups.
     */
    private fun deleteSelected() {
        val idsToDelete = currentState.selectedForDeletion.toList()
        if (idsToDelete.isEmpty()) return

        viewModelScope.launch {
            try {
                withContext(Dispatchers.IO) {
                    for (id in idsToDelete) {
                        imageRepository.delete(id)
                    }
                }

                // Remove deleted images from existing groups.
                val deletedSet = idsToDelete.toSet()
                val updatedGroups = currentState.groups.mapNotNull { group ->
                    val remaining = group.images.filter { it.id !in deletedSet }
                    if (remaining.size < 2) null // no longer a duplicate group
                    else DuplicateGroup(
                        images = remaining,
                        maxSimilarity = group.maxSimilarity,
                        totalSize = remaining.sumOf { it.fileSize }
                    )
                }

                updateState {
                    it.copy(
                        groups = updatedGroups,
                        selectedForDeletion = emptySet(),
                        potentialSpaceSaved = 0
                    )
                }

                emitEffect(DuplicateEffect.DeletionComplete(idsToDelete.size))
            } catch (e: Exception) {
                emitEffect(DuplicateEffect.ShowError(e.localizedMessage ?: "Deletion failed."))
            }
        }
    }

    // ── Duplicate detection core ────────────────────────────────────────

    /**
     * Performs O(n²) pairwise cosine-similarity comparison and groups
     * duplicates using Union-Find.
     *
     * @param images    all indexed images with non-empty embeddings.
     * @param threshold minimum cosine similarity to consider two images
     *                  as duplicates.
     * @return list of [DuplicateGroup] clusters (size ≥ 2).
     */
    private suspend fun findDuplicateGroups(
        images: List<ImageEntity>,
        threshold: Float
    ): List<DuplicateGroup> {
        // Filter out images without embeddings.
        val valid = images.filter { it.embedding.isNotEmpty() }
        val n = valid.size
        if (n < 2) return emptyList()

        val uf = UnionFind(n)
        // Track the maximum similarity within each eventual group.
        val maxSim = FloatArray(n) { 0f }

        val totalPairs = (n.toLong() * (n - 1)) / 2
        var pairsProcessed = 0L

        for (i in 0 until n) {
            for (j in (i + 1) until n) {
                coroutineContext.ensureActive() // allow cancellation

                val sim = valid[i].embedding.cosineSimilarity(valid[j].embedding)

                if (sim >= threshold) {
                    uf.union(i, j)
                    if (sim > maxSim[i]) maxSim[i] = sim
                    if (sim > maxSim[j]) maxSim[j] = sim
                }

                pairsProcessed++

                // Update progress every 1 000 pairs to avoid UI churn.
                if (pairsProcessed % 1000 == 0L) {
                    val progress = ((pairsProcessed * 100) / totalPairs).toInt().coerceIn(0, 99)
                    updateState { it.copy(scanProgress = progress) }
                }
            }
        }

        // Collect groups from Union-Find.
        val groupMap = mutableMapOf<Int, MutableList<Int>>()
        for (i in 0 until n) {
            val root = uf.find(i)
            groupMap.getOrPut(root) { mutableListOf() }.add(i)
        }

        return groupMap.values
            .filter { it.size >= 2 }
            .map { indices ->
                val groupImages = indices.map { valid[it] }
                val groupMaxSim = indices.maxOf { maxSim[it] }
                DuplicateGroup(
                    images = groupImages,
                    maxSimilarity = groupMaxSim,
                    totalSize = groupImages.sumOf { it.fileSize }
                )
            }
            .sortedByDescending { it.maxSimilarity }
    }

    // ── Utilities ───────────────────────────────────────────────────────

    /**
     * Sum the file sizes of all images in [selected] across all [groups].
     */
    private fun calculateSpaceSaved(
        groups: List<DuplicateGroup>,
        selected: Set<Long>
    ): Long {
        return groups.sumOf { group ->
            group.images
                .filter { it.id in selected }
                .sumOf { it.fileSize }
        }
    }

    // ── Union-Find (Disjoint Set) ───────────────────────────────────────

    /**
     * Weighted Union-Find with path compression.
     *
     * Used to cluster image indices into duplicate groups after pairwise
     * similarity comparison.
     */
    private class UnionFind(size: Int) {
        private val parent = IntArray(size) { it }
        private val rank = IntArray(size) { 0 }

        /** Find the root representative of element [x] with path compression. */
        fun find(x: Int): Int {
            if (parent[x] != x) {
                parent[x] = find(parent[x]) // path compression
            }
            return parent[x]
        }

        /** Merge the sets containing [x] and [y] using union-by-rank. */
        fun union(x: Int, y: Int) {
            val rootX = find(x)
            val rootY = find(y)
            if (rootX == rootY) return

            when {
                rank[rootX] < rank[rootY] -> parent[rootX] = rootY
                rank[rootX] > rank[rootY] -> parent[rootY] = rootX
                else -> {
                    parent[rootY] = rootX
                    rank[rootX]++
                }
            }
        }
    }
}
