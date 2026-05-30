package com.example.iris.entities.config.api

import io.objectbox.annotation.Entity
import io.objectbox.annotation.Id

/**
 * ObjectBox entity storing application-level configuration.
 *
 * A single row is maintained; the repository ensures that at most one
 * [ConfigEntity] exists in the box at any time.
 *
 * @property id                  ObjectBox auto-generated primary key.
 * @property modelPath           File-system path to the quantized CLIP GGUF model.
 * @property inferenceThreads    Number of CPU threads used for CLIP inference.
 * @property batchSize           Number of images processed per indexing batch.
 * @property maxSearchResults    Maximum images returned by a semantic search query.
 * @property duplicateThreshold  Cosine similarity threshold (≥ this → duplicate).
 * @property autoIndexEnabled    Whether background gallery scanning is active.
 */
@Entity
data class ConfigEntity(
    @Id var id: Long = 0,

    /** Absolute path to the GGUF model file on local storage. */
    var modelPath: String = "",

    /** Number of threads allocated for native CLIP inference. */
    var inferenceThreads: Int = 4,

    /** How many images to embed in a single batch. */
    var batchSize: Int = 8,

    /** Upper bound on the number of results returned per search query. */
    var maxSearchResults: Int = 50,

    /** Cosine similarity at or above which two images are flagged as duplicates. */
    var duplicateThreshold: Float = 0.985f,

    /** Whether the background indexing WorkManager task is enabled. */
    var autoIndexEnabled: Boolean = true
)
