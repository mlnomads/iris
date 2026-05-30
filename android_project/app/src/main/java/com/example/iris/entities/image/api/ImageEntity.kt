package com.example.iris.entities.image.api

import io.objectbox.annotation.Entity
import io.objectbox.annotation.HnswIndex
import io.objectbox.annotation.Id
import io.objectbox.annotation.Index
import io.objectbox.annotation.VectorDistanceType

/**
 * ObjectBox entity representing an indexed image in the local gallery.
 *
 * Each image stores its file metadata and a 512-dimensional CLIP embedding
 * vector that enables semantic nearest-neighbour search via the HNSW index.
 *
 * @property id           ObjectBox auto-generated primary key.
 * @property filePath      Absolute path on the device filesystem (indexed for fast lookup).
 * @property fileName      Human-readable file name extracted from the path.
 * @property mimeType      MIME type of the image (e.g. "image/jpeg", "image/png").
 * @property width         Image width in pixels.
 * @property height        Image height in pixels.
 * @property fileSize      File size in bytes.
 * @property fileAddedDate Epoch millis when the file was added to the device gallery.
 * @property dateIndexed   Epoch millis when the embedding was computed.
 * @property embedding     512-D CLIP embedding vector (HNSW-indexed for cosine similarity search).
 * @property semanticTag   Optional semantic label assigned by auto-tagging (e.g. "sunset", "document").
 */
@Entity
data class ImageEntity(
    @Id var id: Long = 0,

    @Index
    var filePath: String = "",

    var fileName: String = "",

    /** MIME type of the image, e.g. "image/jpeg". */
    var mimeType: String = "",

    /** Width of the image in pixels. */
    var width: Int = 0,

    /** Height of the image in pixels. */
    var height: Int = 0,

    var fileSize: Long = 0,

    var fileAddedDate: Long = 0,

    var dateIndexed: Long = System.currentTimeMillis(),

    @HnswIndex(dimensions = 512, distanceType = VectorDistanceType.COSINE)
    var embedding: FloatArray = FloatArray(0),

    var semanticTag: String? = null
) {
    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is ImageEntity) return false
        return id == other.id &&
                filePath == other.filePath &&
                fileName == other.fileName &&
                mimeType == other.mimeType &&
                width == other.width &&
                height == other.height &&
                fileSize == other.fileSize &&
                fileAddedDate == other.fileAddedDate &&
                dateIndexed == other.dateIndexed &&
                embedding.contentEquals(other.embedding) &&
                semanticTag == other.semanticTag
    }

    override fun hashCode(): Int {
        var result = id.hashCode()
        result = 31 * result + filePath.hashCode()
        result = 31 * result + fileName.hashCode()
        result = 31 * result + mimeType.hashCode()
        result = 31 * result + width
        result = 31 * result + height
        result = 31 * result + fileSize.hashCode()
        result = 31 * result + fileAddedDate.hashCode()
        result = 31 * result + dateIndexed.hashCode()
        result = 31 * result + embedding.contentHashCode()
        result = 31 * result + (semanticTag?.hashCode() ?: 0)
        return result
    }
}