package com.example.iris.entities.image.api

import android.content.Context
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Metadata for a single image discovered on the device through [MediaStore].
 *
 * This is a lightweight descriptor used during the scanning phase — it does
 * **not** contain pixel data or CLIP embeddings.
 */
data class LocalImageMetadata(
    /** Content URI that can be opened via [android.content.ContentResolver]. */
    val uri: Uri,
    /** Human-readable file name (e.g. `IMG_20260101.jpg`). */
    val displayName: String,
    /** Absolute on-disk path (best-effort; may be empty on API 30+). */
    val filePath: String,
    /** File size in bytes. */
    val size: Long,
    /** Intrinsic image width in pixels. */
    val width: Int,
    /** Intrinsic image height in pixels. */
    val height: Int,
    /** MIME type (`image/jpeg`, `image/png`, `image/webp`). */
    val mimeType: String,
    /** Epoch-seconds of the file's last modification. */
    val dateModified: Long
)

/**
 * Scans the device [MediaStore] for local image files.
 *
 * This is the **only** component in the app that touches [MediaStore] directly;
 * all higher layers operate on [ImageEntity] after indexing.
 *
 * Usage:
 * ```
 * val unindexed = scanner.findUnindexed(indexedPaths = repo.allIndexedPaths())
 * ```
 */
@Singleton
class MediaStoreCatalogScanner @Inject constructor(
    @ApplicationContext private val context: Context
) {

    // ── Projection columns ──────────────────────────────────────────────

    private val projection = arrayOf(
        MediaStore.Images.Media._ID,
        MediaStore.Images.Media.DISPLAY_NAME,
        MediaStore.Images.Media.DATA,          // absolute path (legacy but useful)
        MediaStore.Images.Media.SIZE,
        MediaStore.Images.Media.WIDTH,
        MediaStore.Images.Media.HEIGHT,
        MediaStore.Images.Media.MIME_TYPE,
        MediaStore.Images.Media.DATE_MODIFIED
    )

    /** Supported MIME types for indexing. */
    private val supportedMimeTypes = listOf("image/jpeg", "image/png", "image/webp")

    /** SQL selection clause restricting to supported MIME types. */
    private val selection: String =
        "${MediaStore.Images.Media.MIME_TYPE} IN (${supportedMimeTypes.joinToString { "'$it'" }})"

    /** Sort newest-first so the most recent photos are indexed earliest. */
    private val sortOrder = "${MediaStore.Images.Media.DATE_MODIFIED} DESC"

    /** The content URI used for queries (external volume). */
    private val contentUri: Uri =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            MediaStore.Images.Media.getContentUri(MediaStore.VOLUME_EXTERNAL)
        } else {
            MediaStore.Images.Media.EXTERNAL_CONTENT_URI
        }

    // ── Public API ──────────────────────────────────────────────────────

    /**
     * Returns metadata for every image on the device that has **not** yet
     * been indexed (i.e. whose file path is absent from [indexedPaths]).
     *
     * The scan happens on [Dispatchers.IO].
     *
     * @param indexedPaths set of absolute file paths already persisted in
     *                     the local vector database.
     */
    suspend fun findUnindexed(indexedPaths: Set<String>): List<LocalImageMetadata> =
        withContext(Dispatchers.IO) {
            val results = mutableListOf<LocalImageMetadata>()

            context.contentResolver.query(
                contentUri,
                projection,
                selection,
                null,
                sortOrder
            )?.use { cursor ->
                val idCol       = cursor.getColumnIndexOrThrow(MediaStore.Images.Media._ID)
                val nameCol     = cursor.getColumnIndexOrThrow(MediaStore.Images.Media.DISPLAY_NAME)
                val dataCol     = cursor.getColumnIndexOrThrow(MediaStore.Images.Media.DATA)
                val sizeCol     = cursor.getColumnIndexOrThrow(MediaStore.Images.Media.SIZE)
                val widthCol    = cursor.getColumnIndexOrThrow(MediaStore.Images.Media.WIDTH)
                val heightCol   = cursor.getColumnIndexOrThrow(MediaStore.Images.Media.HEIGHT)
                val mimeCol     = cursor.getColumnIndexOrThrow(MediaStore.Images.Media.MIME_TYPE)
                val dateCol     = cursor.getColumnIndexOrThrow(MediaStore.Images.Media.DATE_MODIFIED)

                while (cursor.moveToNext()) {
                    val filePath = cursor.getString(dataCol) ?: continue

                    // Skip images that have already been indexed.
                    if (filePath in indexedPaths) continue

                    val id = cursor.getLong(idCol)
                    val uri = android.content.ContentUris.withAppendedId(contentUri, id)

                    results += LocalImageMetadata(
                        uri          = uri,
                        displayName  = cursor.getString(nameCol) ?: "unknown",
                        filePath     = filePath,
                        size         = cursor.getLong(sizeCol),
                        width        = cursor.getInt(widthCol),
                        height       = cursor.getInt(heightCol),
                        mimeType     = cursor.getString(mimeCol) ?: "image/jpeg",
                        dateModified = cursor.getLong(dateCol)
                    )
                }
            }

            results
        }

    /**
     * Returns the total number of images on the device that match our
     * supported MIME types, regardless of indexing status.
     */
    suspend fun totalMediaCount(): Int = withContext(Dispatchers.IO) {
        var count = 0

        context.contentResolver.query(
            contentUri,
            arrayOf(MediaStore.Images.Media._ID),
            selection,
            null,
            null
        )?.use { cursor ->
            count = cursor.count
        }

        count
    }
}
