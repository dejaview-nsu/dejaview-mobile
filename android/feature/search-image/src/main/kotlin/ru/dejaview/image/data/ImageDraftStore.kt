package ru.dejaview.image.data

import android.content.Context
import android.net.Uri
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import ru.dejaview.contracts.AppError
import ru.dejaview.contracts.AppResult
import ru.dejaview.contracts.media.PreparedMedia
import ru.dejaview.image.domain.IMAGE_LIMIT
import ru.dejaview.image.domain.ImageDrafts
import ru.dejaview.media.copyWithinLimit
import java.io.File
import java.io.IOException
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
internal class ImageDraftStore
    @Inject
    constructor(
        @param:ApplicationContext private val context: Context,
        private val cache: ImageDraftCache,
    ) : ImageDrafts {
        private val drafts = ConcurrentHashMap<String, Pair<PreparedMedia, File>>()

        override suspend fun import(reference: String): AppResult<PreparedMedia> {
            val uri = Uri.parse(reference)
            if (uri.scheme != "content") return invalid("FILE_ACCESS")
            var temporary: File? = null
            try {
                val file = File.createTempFile("frame-", ".tmp", cache.directory)
                temporary = file
                val input = context.contentResolver.openInputStream(uri) ?: return invalid("FILE_ACCESS")
                val size =
                    input.use { source ->
                        file.outputStream().use { target -> source.copyWithinLimit(target, IMAGE_LIMIT) }
                    } ?: return invalid("FILE_TOO_LARGE")
                if (size == 0L) return invalid("FILE_CORRUPTED")
                val mime = imageMime(file) ?: return invalid("UNSUPPORTED_FORMAT")
                if (!isDecodableImage(file)) return invalid("FILE_CORRUPTED")
                currentCoroutineContext().ensureActive()
                val suffix = mime.substringAfter('/').replace("jpeg", "jpg")
                val draft = PreparedMedia(UUID.randomUUID().toString(), mime, size, null, "frame.$suffix")
                drafts[draft.id] = draft to file
                temporary = null
                return AppResult.Success(draft)
            } catch (_: SecurityException) {
                return invalid("FILE_ACCESS")
            } catch (_: java.io.FileNotFoundException) {
                return invalid("FILE_ACCESS")
            } catch (_: IOException) {
                return invalid("FILE_CORRUPTED")
            } finally {
                temporary?.delete()
            }
        }

        fun file(id: String): File? = drafts[id]?.second

        override suspend fun metadata(id: String): AppResult<PreparedMedia> =
            drafts[id]?.first?.let { AppResult.Success(it) } ?: invalid("FILE_REQUIRED")

        override suspend fun release(id: String) = discard(id)

        override fun discard(id: String) {
            drafts.remove(id)?.second?.delete()
        }

        private fun invalid(code: String) = AppResult.Failure(AppError.InvalidFile(code))
    }
