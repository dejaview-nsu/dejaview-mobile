package ru.dejaview.media

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class ImageMimeTest {
    @get:Rule val files = TemporaryFolder()

    @Test
    fun recognizesJpegPngAndWebpByBytes() {
        val file = files.newFile("misleading.ext")
        val signatures =
            mapOf(
                "image/jpeg" to byteArrayOf(0xff.toByte(), 0xd8.toByte(), 0xff.toByte()),
                "image/png" to byteArrayOf(0x89.toByte(), 0x50, 0x4e, 0x47, 0x0d, 0x0a, 0x1a, 0x0a),
                "image/webp" to "RIFF1234WEBP".encodeToByteArray(),
            )
        for ((mime, header) in signatures) {
            file.writeBytes(header)
            assertEquals(mime, imageMime(file))
        }
        for (header in listOf("GIF89a", "RIFF1234WAVE", "RIFX1234WEBP")) {
            file.writeText(header)
            assertNull(imageMime(file))
        }
    }
}
