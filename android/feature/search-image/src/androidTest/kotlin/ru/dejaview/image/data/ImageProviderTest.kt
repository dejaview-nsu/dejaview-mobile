package ru.dejaview.image.data

import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.provider.MediaStore
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.filters.SdkSuppress
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Test
import org.junit.runner.RunWith
import ru.dejaview.contracts.AppError
import ru.dejaview.contracts.AppResult
import ru.dejaview.image.domain.IMAGE_LIMIT
import ru.dejaview.media.VisualDraftStore
import java.io.ByteArrayOutputStream
import java.io.File

@RunWith(AndroidJUnit4::class)
@SdkSuppress(minSdkVersion = 29)
class ImageProviderTest {
    private val context = ApplicationProvider.getApplicationContext<Context>()
    private val resolver = context.contentResolver
    private val drafts = ImageDraftStore(VisualDraftStore(context))

    @Test
    fun acceptsTheExactLimitAndReleasesItsPrivateCopy() =
        runBlocking {
            val draft = (importPng(IMAGE_LIMIT) as AppResult.Success).value
            assertEquals(IMAGE_LIMIT, draft.byteCount)
            assertEquals("image/png", draft.mimeType)
            val file = drafts.previewUri(draft.id)?.path?.let(::File)
            assertNotNull(file)
            drafts.release(draft.id)
            assertEquals(AppResult.Failure(AppError.InvalidFile("FILE_REQUIRED")), drafts.metadata(draft.id))
            assertFalse(file?.exists() == true)
        }

    @Test
    fun rejectsOversizeAndUnreadableContent() =
        runBlocking {
            assertEquals(AppResult.Failure(AppError.InvalidFile("FILE_TOO_LARGE")), importPng(IMAGE_LIMIT + 1))
            assertEquals(AppResult.Failure(AppError.InvalidFile("FILE_ACCESS")), drafts.import("https://example.test/synthetic.png"))
            assertEquals(AppResult.Failure(AppError.InvalidFile("FILE_CORRUPTED")), importPng(0))
        }

    private suspend fun importPng(bytes: Long): AppResult<ru.dejaview.contracts.media.PreparedMedia> {
        val values =
            ContentValues().apply {
                put(MediaStore.Images.Media.DISPLAY_NAME, "synthetic-frame.png")
                put(MediaStore.Images.Media.MIME_TYPE, "image/png")
            }
        val uri = requireNotNull(resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values))
        try {
            requireNotNull(resolver.openOutputStream(uri)).use { stream ->
                if (bytes > 0) {
                    val png = ByteArrayOutputStream()
                    val bitmap = Bitmap.createBitmap(16, 16, Bitmap.Config.ARGB_8888)
                    bitmap.compress(Bitmap.CompressFormat.PNG, 100, png)
                    bitmap.recycle()
                    png.writeTo(stream)
                    val zeros = ByteArray(DEFAULT_BUFFER_SIZE)
                    var pending = bytes - png.size()
                    while (pending > 0) {
                        val size = minOf(zeros.size.toLong(), pending).toInt()
                        stream.write(zeros, 0, size)
                        pending -= size
                    }
                }
            }
            return drafts.import(uri.toString())
        } finally {
            resolver.delete(uri, null, null)
        }
    }
}
