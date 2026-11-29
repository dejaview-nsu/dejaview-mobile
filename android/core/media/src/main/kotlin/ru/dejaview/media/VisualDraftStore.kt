package ru.dejaview.media

import android.content.Context
import android.graphics.BitmapFactory
import android.media.MediaCodecList
import android.media.MediaExtractor
import android.media.MediaFormat
import android.media.MediaMetadataRetriever
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import ru.dejaview.contracts.AppError
import ru.dejaview.contracts.AppResult
import ru.dejaview.contracts.media.MediaStore
import ru.dejaview.contracts.media.PreparedMedia
import java.io.File
import java.io.IOException
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap
import kotlin.coroutines.cancellation.CancellationException

enum class VisualMediaKind(
    internal val byteLimit: Long,
) {
    IMAGE(10L * 1024 * 1024),
    VIDEO(50L * 1024 * 1024),
}

internal fun validateVideoDuration(durationMs: Long?): String? =
    when {
        durationMs == null || durationMs <= 0 -> "FILE_CORRUPTED"
        durationMs > 30_000 -> "DURATION_TOO_LONG"
        else -> null
    }

/** Keep one instance for the application so startup cleanup cannot remove active drafts. */
class VisualDraftStore(
    private val context: Context,
) : MediaStore {
    private data class Draft(
        val metadata: PreparedMedia,
        val file: File,
    )

    private val directory by lazy {
        File(context.cacheDir, "visual-drafts").apply {
            mkdirs()
            listFiles()?.filter { it.isFile }?.forEach { it.delete() }
        }
    }
    private val drafts = ConcurrentHashMap<String, Draft>()

    fun prepareCache() {
        directory
    }

    suspend fun importDocument(
        uri: Uri,
        kind: VisualMediaKind,
    ): AppResult<PreparedMedia> {
        if (uri.scheme != "content") return invalid("FILE_ACCESS")
        val id = UUID.randomUUID().toString()
        try {
            return withContext(Dispatchers.IO) { copyDraft(uri, kind, id) }
        } catch (cancelled: CancellationException) {
            // withContext can discard a successful result if its caller was cancelled.
            withContext(kotlinx.coroutines.NonCancellable + Dispatchers.IO) {
                drafts.remove(id)?.file?.delete()
            }
            throw cancelled
        }
    }

    private suspend fun copyDraft(
        uri: Uri,
        kind: VisualMediaKind,
        id: String,
    ): AppResult<PreparedMedia> {
        val file =
            try {
                File.createTempFile("draft-", ".tmp", directory)
            } catch (_: IOException) {
                return invalid("FILE_IO")
            }
        var saved = false
        try {
            val input = context.contentResolver.openInputStream(uri) ?: return invalid("FILE_ACCESS")
            val size =
                input.use { source ->
                    file.outputStream().use { target -> copyWithinLimit(source, target, kind.byteLimit) }
                } ?: return invalid("FILE_TOO_LARGE")
            if (size == 0L) return invalid("FILE_CORRUPTED")
            val (mime, duration) =
                when (kind) {
                    VisualMediaKind.IMAGE -> imageMime(file) to null
                    VisualMediaKind.VIDEO -> videoMetadata(file)
                }
            if (mime !in formats.getValue(kind)) return invalid("UNSUPPORTED_FORMAT")
            if (kind == VisualMediaKind.VIDEO) validateVideoDuration(duration)?.let { return invalid(it) }
            currentCoroutineContext().ensureActive()
            val metadata = PreparedMedia(id, mime, size, duration, formats.getValue(kind).getValue(mime))
            drafts[id] = Draft(metadata, file)
            saved = true
            return AppResult.Success(metadata)
        } catch (_: SecurityException) {
            return invalid("FILE_ACCESS")
        } catch (_: java.io.FileNotFoundException) {
            return invalid("FILE_ACCESS")
        } catch (_: IOException) {
            return invalid("FILE_IO")
        } catch (_: IllegalArgumentException) {
            return invalid("FILE_CORRUPTED")
        } finally {
            if (!saved) file.delete()
        }
    }

    private fun imageMime(file: File): String {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(file.absolutePath, bounds)
        require(bounds.outWidth > 0 && bounds.outHeight > 0)
        val sample =
            BitmapFactory.Options().apply {
                inSampleSize = Integer.highestOneBit(maxOf(bounds.outWidth, bounds.outHeight) / 256).coerceAtLeast(1)
            }
        val decoded = requireNotNull(BitmapFactory.decodeFile(file.absolutePath, sample))
        decoded.recycle()
        return requireNotNull(bounds.outMimeType)
    }

    private fun videoMetadata(file: File): Pair<String, Long?> {
        val reader = MediaMetadataRetriever()
        try {
            reader.setDataSource(file.absolutePath)
            require(reader.extractMetadata(MediaMetadataRetriever.METADATA_KEY_HAS_VIDEO) == "yes")
            val mime = requireNotNull(reader.extractMetadata(MediaMetadataRetriever.METADATA_KEY_MIMETYPE))
            val duration = reader.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull()
            val extractor = MediaExtractor()
            try {
                extractor.setDataSource(file.absolutePath)
                val tracks = (0 until extractor.trackCount).map(extractor::getTrackFormat)
                val track = tracks.firstOrNull { it.getString(MediaFormat.KEY_MIME)?.startsWith("video/") == true }
                if (track == null || MediaCodecList(MediaCodecList.REGULAR_CODECS).findDecoderForFormat(track) == null) {
                    return "" to duration
                }
            } finally {
                extractor.release()
            }

            return mime to duration
        } catch (e: RuntimeException) {
            throw IllegalArgumentException("Unreadable video", e)
        } finally {
            reader.release()
        }
    }

    fun previewUri(id: String): Uri? = drafts[id]?.file?.let(Uri::fromFile)

    /** Data adapters own and close the returned stream. */
    fun open(id: String) = (drafts[id]?.file ?: throw IOException("Draft expired")).inputStream()

    override suspend fun metadata(id: String): AppResult<PreparedMedia> =
        drafts[id]?.metadata?.let { AppResult.Success(it) } ?: invalid("FILE_REQUIRED")

    override suspend fun release(id: String) {
        withContext(Dispatchers.IO) { discard(id) }
    }

    fun discard(id: String) {
        drafts.remove(id)?.file?.delete()
    }

    private fun invalid(code: String) = AppResult.Failure(AppError.InvalidFile(code))

    private companion object {
        val formats =
            mapOf(
                VisualMediaKind.IMAGE to mapOf("image/jpeg" to "image.jpg", "image/png" to "image.png", "image/webp" to "image.webp"),
                VisualMediaKind.VIDEO to mapOf("video/mp4" to "video.mp4", "video/quicktime" to "video.mov", "video/webm" to "video.webm"),
            )
    }
}
