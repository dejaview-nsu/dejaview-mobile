package ru.dejaview.image

import android.content.Context
import android.net.Uri
import androidx.core.content.FileProvider
import java.io.File
import kotlin.time.Duration.Companion.days

class ImageCaptureProvider : FileProvider()

internal class ImageCapture(
    private val context: Context,
) {
    private val directory = File(context.cacheDir, "image-capture")

    fun create(): String {
        directory.mkdirs()
        val staleBefore = System.currentTimeMillis() - 1.days.inWholeMilliseconds
        directory.listFiles()?.filter { it.lastModified() < staleBefore }?.forEach { it.delete() }
        return File.createTempFile("frame-", ".jpg", directory).name
    }

    fun uri(name: String): Uri = FileProvider.getUriForFile(context, context.packageName + ".image-capture", file(name))

    fun delete(name: String) {
        file(name).delete()
    }

    private fun file(name: String): File = File(directory, name)
}
