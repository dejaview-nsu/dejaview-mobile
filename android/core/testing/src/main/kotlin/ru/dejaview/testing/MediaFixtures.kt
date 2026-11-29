package ru.dejaview.testing

import ru.dejaview.contracts.AppError
import ru.dejaview.contracts.AppResult
import ru.dejaview.contracts.media.PreparedMedia

/** Synthetic metadata only. Invalid cases must be rejected by the real importer in D3-02. */
object MediaFixtures {
    val image = PreparedMedia("image", "image/png", 128, null, "synthetic.png")
    val video = PreparedMedia("video", "video/mp4", 1024, 1000, "synthetic.mp4")
    val audio = PreparedMedia("audio", "audio/wav", 2048, 1000, "synthetic.wav")
    val empty = video.copy(id = "empty", byteCount = 0)
    val atVideoLimit = video.copy(id = "limit", byteCount = 50L * 1024 * 1024, durationMs = 30_000)
    val tooLarge = atVideoLimit.copy(id = "large", byteCount = atVideoLimit.byteCount + 1)
    val tooLong = atVideoLimit.copy(id = "long", durationMs = 30_001)
    val unknownDuration = video.copy(id = "unknown-duration", durationMs = null)
    val corrupted = AppResult.Failure(AppError.InvalidFile("FILE_CORRUPTED"))
    val inaccessible = AppResult.Failure(AppError.InvalidFile("SOURCE_UNAVAILABLE"))
}
