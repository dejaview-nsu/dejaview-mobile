package ru.dejaview.media

import android.content.ContentValues
import android.graphics.Bitmap
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import androidx.test.platform.app.InstrumentationRegistry
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assume.assumeTrue
import org.junit.Test
import ru.dejaview.contracts.AppError
import ru.dejaview.contracts.AppResult

class VisualDraftStoreTest {
    @Test
    fun importsContentAndReleasesOnlyPrivateCopy() =
        runBlocking {
            assumeTrue(Build.VERSION.SDK_INT >= 29)
            val context = InstrumentationRegistry.getInstrumentation().targetContext
            val resolver = context.contentResolver
            val store = VisualDraftStore(context)
            val values =
                ContentValues().apply {
                    put(MediaStore.Images.Media.DISPLAY_NAME, "synthetic.png")
                    put(MediaStore.Images.Media.MIME_TYPE, "image/png")
                    put(MediaStore.Images.Media.IS_PENDING, 1)
                }
            val uri = requireNotNull(resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values))
            try {
                val bitmap = Bitmap.createBitmap(16, 16, Bitmap.Config.ARGB_8888)
                try {
                    requireNotNull(resolver.openOutputStream(uri)).use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
                } finally {
                    bitmap.recycle()
                }
                val draft = (store.importDocument(uri, VisualMediaKind.IMAGE) as AppResult.Success).value
                assertEquals("image/png", draft.mimeType)
                assertEquals(draft.byteCount, store.open(draft.id).use { it.readBytes().size.toLong() })
                store.prepareCache()
                assertNotNull(store.previewUri(draft.id))
                store.release(draft.id)
                store.release(draft.id)
                assertNull(store.previewUri(draft.id))
                resolver.openInputStream(uri).use { assertNotNull(it) }
            } finally {
                resolver.delete(uri, null, null)
            }
            Unit
        }

    @Test
    fun rejectsInaccessibleSource() =
        runBlocking {
            val context = InstrumentationRegistry.getInstrumentation().targetContext
            val store = VisualDraftStore(context)
            val result = store.importDocument(Uri.parse("content://ru.dejaview.invalid/missing"), VisualMediaKind.VIDEO)
            assertEquals(AppResult.Failure(AppError.InvalidFile("FILE_ACCESS")), result)
        }
}
