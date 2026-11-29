package ru.dejaview.image.domain

import ru.dejaview.contracts.AppResult
import ru.dejaview.contracts.media.MediaStore
import ru.dejaview.contracts.media.PreparedMedia
import ru.dejaview.model.MovieSummary

internal const val IMAGE_LIMIT = 10L * 1024 * 1024

internal interface ImageDrafts : MediaStore {
    suspend fun import(reference: String): AppResult<PreparedMedia>

    fun discard(id: String)
}

internal fun interface ImageSearch {
    suspend fun search(
        image: PreparedMedia,
        progress: (Long) -> Unit,
    ): AppResult<List<MovieSummary>>
}
