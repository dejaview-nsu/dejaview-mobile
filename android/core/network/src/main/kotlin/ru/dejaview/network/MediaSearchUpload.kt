package ru.dejaview.network

import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MultipartBody
import okhttp3.RequestBody
import okio.BufferedSink
import ru.dejaview.contracts.AppError
import ru.dejaview.contracts.AppResult
import ru.dejaview.contracts.media.PreparedMedia
import ru.dejaview.contracts.session.SessionCookieStore
import ru.dejaview.model.MovieSummary
import java.io.InputStream

suspend fun BackendClient.searchMediaFile(
    path: String,
    media: PreparedMedia,
    cookies: SessionCookieStore,
    open: () -> InputStream,
    progress: (Long) -> Unit,
): AppResult<List<MovieSummary>> {
    val body =
        object : RequestBody() {
            override fun contentType() = media.mimeType.toMediaType()

            override fun contentLength() = media.byteCount

            override fun isOneShot() = true

            override fun writeTo(sink: BufferedSink) {
                open().use { input ->
                    val buffer = ByteArray(16 * 1024)
                    var sent = 0L
                    while (true) {
                        val count = input.read(buffer)
                        if (count < 0) break
                        sink.write(buffer, 0, count)
                        sent += count
                        progress(sent)
                    }
                }
            }
        }
    val multipart =
        MultipartBody
            .Builder()
            .setType(MultipartBody.FORM)
            .addFormDataPart("file", media.displayName, body)
            .build()
    val reply = sendProtected(path, multipart, cookies)
    reply.error?.let { return AppResult.Failure(it) }
    if (reply.status != 200) return AppResult.Failure(AppError.Unknown("INVALID_RESPONSE"))
    return parseMediaSearchResults(reply.body)
}
