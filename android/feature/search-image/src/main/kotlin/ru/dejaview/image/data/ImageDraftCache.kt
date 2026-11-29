package ru.dejaview.image.data

import android.content.Context
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.File
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ImageDraftCache
    @Inject
    constructor(
        @ApplicationContext context: Context,
    ) {
        private val cache =
            lazy {
                File(context.cacheDir, "image-drafts").apply {
                    mkdirs()
                    listFiles()?.filter { it.isFile }?.forEach { it.delete() }
                }
            }

        internal val directory: File by cache

        fun prepare() {
            cache.value
        }
    }
