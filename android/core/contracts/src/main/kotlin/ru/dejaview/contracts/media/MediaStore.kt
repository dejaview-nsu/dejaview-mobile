package ru.dejaview.contracts.media

import ru.dejaview.contracts.AppResult

data class PreparedMedia(
    val id: String,
    val mimeType: String,
    val byteCount: Long,
    val durationMs: Long?,
    val displayName: String,
)

interface MediaStore {
    /** Unknown or released IDs return InvalidFile(FILE_REQUIRED); never exposes a raw path. */
    suspend fun metadata(id: String): AppResult<PreparedMedia>

    /** Idempotent. The owner releases on success, cancellation or replacement, not retry. */
    suspend fun release(id: String)
}
