package com.example.iris.entities.config.api

import com.example.iris.shared.db.ObjectBoxProvider
import io.objectbox.Box
import io.objectbox.kotlin.flow
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.mapLatest
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton

/**
 * ObjectBox-backed implementation of [ConfigRepository].
 *
 * Maintains a single [ConfigEntity] row. If the box is empty, a default
 * entity is created automatically on first read.
 *
 * All mutations are dispatched on [Dispatchers.IO].
 */
@Singleton
class ConfigRepositoryImpl @Inject constructor(
    private val objectBoxProvider: ObjectBoxProvider
) : ConfigRepository {

    private val box: Box<ConfigEntity>
        get() = objectBoxProvider.box()

    @OptIn(ExperimentalCoroutinesApi::class)
    override fun observe(): Flow<ConfigEntity> {
        return box.query().build().flow()
            .mapLatest { entities ->
                entities.firstOrNull() ?: createDefault()
            }
    }

    override suspend fun get(): ConfigEntity = withContext(Dispatchers.IO) {
        box.all.firstOrNull() ?: createDefault()
    }

    override suspend fun save(config: ConfigEntity): Long = withContext(Dispatchers.IO) {
        // Ensure we overwrite the existing singleton row
        val existing = box.all.firstOrNull()
        if (existing != null && config.id == 0L) {
            config.id = existing.id
        }
        box.put(config)
    }

    override suspend fun update(transform: (ConfigEntity) -> ConfigEntity): Long =
        withContext(Dispatchers.IO) {
            val current = box.all.firstOrNull() ?: ConfigEntity()
            val updated = transform(current)
            // Preserve the id so ObjectBox performs an update, not an insert
            updated.id = current.id
            box.put(updated)
        }

    override suspend fun resetToDefaults(): Long = withContext(Dispatchers.IO) {
        box.removeAll()
        createDefault().id
    }

    /**
     * Creates and persists a [ConfigEntity] with all default values.
     */
    private fun createDefault(): ConfigEntity {
        val default = ConfigEntity()
        box.put(default)
        return default
    }
}
