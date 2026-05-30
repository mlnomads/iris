package com.example.iris.shared.db

import android.content.Context
import android.util.Log
import dagger.hilt.android.qualifiers.ApplicationContext
import io.objectbox.Box
import io.objectbox.BoxStore
import com.example.iris.entities.MyObjectBox
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Application-scoped provider for the ObjectBox [BoxStore].
 *
 * The store is created lazily on first access so the app can start quickly.
 * Inject this class anywhere you need raw Box access; prefer the
 * repository layer for higher-level operations.
 *
 * Usage:
 * ```kotlin
 * val imageBox = objectBoxProvider.box<ImageEntity>()
 * ```
 */
@Singleton
class ObjectBoxProvider @Inject constructor(
    @ApplicationContext private val context: Context
) {
    companion object {
        private const val TAG = "ObjectBoxProvider"
    }

    /**
     * The single [BoxStore] instance backing all ObjectBox operations.
     * Initialised lazily with the application context.
     */
    val boxStore: BoxStore by lazy {
        Log.i(TAG, "Initialising ObjectBox BoxStore")
        MyObjectBox.builder()
            .androidContext(context.applicationContext)
            .build()
    }

    /**
     * Returns a type-safe [Box] for entity type [T].
     *
     * @param T the ObjectBox `@Entity` class
     */
    inline fun <reified T> box(): Box<T> = boxStore.boxFor(T::class.java)

    /**
     * Closes the [BoxStore] and releases all resources.
     * Call this from `Application.onTerminate()` or when the DI graph is torn down.
     */
    fun close() {
        if (!boxStore.isClosed) {
            boxStore.close()
            Log.i(TAG, "ObjectBox BoxStore closed")
        }
    }
}
