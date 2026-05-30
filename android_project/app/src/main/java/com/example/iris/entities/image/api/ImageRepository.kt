package com.example.iris.entities.image.api

import kotlinx.coroutines.flow.Flow

/**
 * Repository contract for [ImageEntity] persistence and vector-based retrieval.
 *
 * Implementations back this interface with ObjectBox, using HNSW-indexed
 * cosine-distance queries for nearest-neighbor search.
 */
interface ImageRepository {

    // ── Reactive streams ────────────────────────────────────────────────

    /** Observe all stored entities reactively. Emits on every DB change. */
    fun getAll(): Flow<List<ImageEntity>>

    /** Observe entities tagged with the given [tag]. */
    fun findByTag(tag: String): Flow<List<ImageEntity>>

    // ── Single-shot queries ─────────────────────────────────────────────

    /** Retrieve an entity by its ObjectBox [id], or `null` if absent. */
    suspend fun getById(id: Long): ImageEntity?

    /**
     * Perform an HNSW nearest-neighbor search against stored embeddings.
     *
     * @param queryVector 512-dimensional L2-normalised CLIP embedding.
     * @param limit       maximum number of neighbours to return.
     * @return list of [ImageEntity] paired with their cosine **similarity**
     *         score (higher is more similar), sorted descending.
     */
    suspend fun searchSimilar(
        queryVector: FloatArray,
        limit: Int = 20
    ): List<Pair<ImageEntity, Float>>

    // ── Mutations ───────────────────────────────────────────────────────

    /** Persist a single [ImageEntity] (insert or update). Returns the assigned ID. */
    suspend fun upsert(entity: ImageEntity): Long

    /** Persist a batch of entities in a single transaction. */
    suspend fun upsertBatch(entities: List<ImageEntity>)

    /** Delete an entity by its ObjectBox [id]. */
    suspend fun delete(id: Long)

    // ── Metadata queries ────────────────────────────────────────────────

    /** Total count of indexed images. */
    suspend fun count(): Long

    /** Return `true` if an entity with the given [filePath] already exists. */
    suspend fun isIndexed(filePath: String): Boolean
}
