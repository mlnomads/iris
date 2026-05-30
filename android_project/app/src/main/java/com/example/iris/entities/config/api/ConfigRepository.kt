package com.example.iris.entities.config.api

import kotlinx.coroutines.flow.Flow

/**
 * Repository contract for the singleton [ConfigEntity] row.
 *
 * Implementations back this with ObjectBox; a default [ConfigEntity]
 * is created automatically if the box is empty on first read.
 */
interface ConfigRepository {

    /** Observe the configuration reactively. Emits on every DB change. */
    fun observe(): Flow<ConfigEntity>

    /** Read the current configuration snapshot (creates a default if absent). */
    suspend fun get(): ConfigEntity

    /** Persist the given [config] entity. Returns the ObjectBox ID. */
    suspend fun save(config: ConfigEntity): Long

    /**
     * Read-modify-write helper. Reads the current config, applies [transform],
     * and writes it back, preserving the ObjectBox ID.
     *
     * @return the ObjectBox ID of the persisted entity.
     */
    suspend fun update(transform: (ConfigEntity) -> ConfigEntity): Long

    /** Replace the current config with a fresh default. Returns the new ID. */
    suspend fun resetToDefaults(): Long
}
