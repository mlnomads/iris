package com.example.iris.entities.image.api

import com.example.iris.shared.db.ObjectBoxProvider
import com.example.iris.shared.util.cosineSimilarity
import io.objectbox.Box
import io.objectbox.kotlin.flow
import io.objectbox.query.QueryBuilder
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.mapLatest
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton

/**
 * ObjectBox-backed implementation of [ImageRepository].
 *
 * All database operations are dispatched on [Dispatchers.IO].
 * Reactive [Flow]s leverage ObjectBox's built-in `subscribe()` mechanism
 * via the `io.objectbox.kotlin.flow()` extension.
 */
@Singleton
class ImageRepositoryImpl @Inject constructor(
    private val objectBoxProvider: ObjectBoxProvider
) : ImageRepository {

    private val box: Box<ImageEntity>
        get() = objectBoxProvider.box()

    // ── Reactive streams ──────────────────────────────────────────────────

    @OptIn(ExperimentalCoroutinesApi::class)
    override fun getAll(): Flow<List<ImageEntity>> {
        return box.query().build().flow()
            .mapLatest { it.toList() }
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    override fun findByTag(tag: String): Flow<List<ImageEntity>> {
        return box.query(
            ImageEntity_.semanticTag.equal(tag, QueryBuilder.StringOrder.CASE_INSENSITIVE)
        ).build().flow()
            .mapLatest { it.toList() }
    }

    // ── Single-shot queries ───────────────────────────────────────────────

    override suspend fun getById(id: Long): ImageEntity? = withContext(Dispatchers.IO) {
        box.get(id)
    }

    override suspend fun searchSimilar(
        queryVector: FloatArray,
        limit: Int
    ): List<Pair<ImageEntity, Float>> = withContext(Dispatchers.IO) {
        val query = box.query(
            ImageEntity_.embedding.nearestNeighbors(queryVector, limit)
        ).build()

        val results = query.findWithScores()
        query.close()

        results.map { scoreResult ->
            val entity = scoreResult.get()
            // ObjectBox returns distance scores for COSINE;
            // convert to similarity: similarity = 1 - distance
            // But we also compute exact cosine similarity from embeddings for accuracy.
            val similarity = if (entity.embedding.isNotEmpty()) {
                queryVector.cosineSimilarity(entity.embedding)
            } else {
                (1.0f - scoreResult.score.toFloat()).coerceIn(-1f, 1f)
            }
            entity to similarity
        }.sortedByDescending { it.second }
    }

    // ── Mutations ─────────────────────────────────────────────────────────

    override suspend fun upsert(entity: ImageEntity): Long = withContext(Dispatchers.IO) {
        box.put(entity)
    }

    override suspend fun upsertBatch(entities: List<ImageEntity>): Unit = withContext(Dispatchers.IO) {
        box.put(entities)
    }

    override suspend fun delete(id: Long): Unit = withContext(Dispatchers.IO) {
        box.remove(id)
    }

    // ── Metadata queries ──────────────────────────────────────────────────

    override suspend fun count(): Long = withContext(Dispatchers.IO) {
        box.count()
    }

    override suspend fun isIndexed(filePath: String): Boolean = withContext(Dispatchers.IO) {
        val query = box.query(
            ImageEntity_.filePath.equal(filePath, QueryBuilder.StringOrder.CASE_SENSITIVE)
        ).build()
        val exists = query.count() > 0
        query.close()
        exists
    }
}
