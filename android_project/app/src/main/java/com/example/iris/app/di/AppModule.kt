package com.example.iris.app.di

import com.example.iris.entities.config.api.ConfigEntity
import com.example.iris.entities.config.api.ConfigRepository
import com.example.iris.entities.config.api.ConfigRepositoryImpl
import com.example.iris.entities.image.api.ImageEntity
import com.example.iris.entities.image.api.ImageRepository
import com.example.iris.entities.image.api.ImageRepositoryImpl
import com.example.iris.shared.db.ObjectBoxProvider
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import io.objectbox.Box
import javax.inject.Singleton

/**
 * Root Hilt module that wires up the shared infrastructure and entity layers.
 *
 * **Bindings provided:**
 * - [ObjectBoxProvider] — singleton BoxStore lifecycle manager (constructor-injected)
 * - [ClipJniBridge] — singleton CLIP inference bridge (constructor-injected)
 * - [ImageRepository] ← [ImageRepositoryImpl]
 * - [ConfigRepository] ← [ConfigRepositoryImpl]
 * - [Box]<[ImageEntity]> — convenience accessor
 * - [Box]<[ConfigEntity]> — convenience accessor
 */
@Module
@InstallIn(SingletonComponent::class)
abstract class AppModule {

    // ── Interface → Implementation bindings ───────────────────────────────

    /**
     * Binds the [ImageRepository] interface to its ObjectBox-backed implementation.
     */
    @Binds
    @Singleton
    abstract fun bindImageRepository(impl: ImageRepositoryImpl): ImageRepository

    /**
     * Binds the [ConfigRepository] interface to its ObjectBox-backed implementation.
     */
    @Binds
    @Singleton
    abstract fun bindConfigRepository(impl: ConfigRepositoryImpl): ConfigRepository

    companion object {

        // ── Concrete provider methods ─────────────────────────────────────

        /**
         * Provides a type-safe [Box] for [ImageEntity].
         * Useful when injecting directly into workers or use cases
         * that don't need the full repository abstraction.
         */
        @Provides
        @Singleton
        fun provideImageBox(provider: ObjectBoxProvider): Box<ImageEntity> {
            return provider.box()
        }

        /**
         * Provides a type-safe [Box] for [ConfigEntity].
         */
        @Provides
        @Singleton
        fun provideConfigBox(provider: ObjectBoxProvider): Box<ConfigEntity> {
            return provider.box()
        }
    }
}
