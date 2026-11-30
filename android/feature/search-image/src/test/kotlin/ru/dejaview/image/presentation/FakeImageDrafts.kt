package ru.dejaview.image.presentation

import ru.dejaview.contracts.AppResult
import ru.dejaview.contracts.media.PreparedMedia
import ru.dejaview.image.domain.ImageDrafts

internal class FakeImageDrafts : ImageDrafts {
    val discarded = mutableListOf<String>()

    override suspend fun import(reference: String) = metadata(reference)

    override suspend fun metadata(id: String) = AppResult.Success(PreparedMedia(id, "image/png", 3, null, "frame.png"))

    override suspend fun release(id: String) = discard(id)

    override fun discard(id: String) {
        discarded += id
    }
}
