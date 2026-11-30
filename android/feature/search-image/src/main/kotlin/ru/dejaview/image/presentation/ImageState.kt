package ru.dejaview.image.presentation

import ru.dejaview.contracts.AppError
import ru.dejaview.contracts.media.PreparedMedia
import ru.dejaview.model.SearchCompletion

internal enum class ImagePhase { Ready, Importing, Uploading, Processing }

internal data class ImageState(
    val draft: PreparedMedia? = null,
    val phase: ImagePhase = ImagePhase.Ready,
    val sent: Long = 0,
    val retryAfter: Long = 0,
    val error: AppError? = null,
    val completion: SearchCompletion? = null,
) {
    val searching: Boolean get() = phase == ImagePhase.Uploading || phase == ImagePhase.Processing
}
