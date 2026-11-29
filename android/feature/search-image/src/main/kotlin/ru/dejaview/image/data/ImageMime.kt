package ru.dejaview.image.data

import java.io.DataInputStream
import java.io.File

internal fun imageMime(file: File): String? {
    val header = ByteArray(minOf(12L, file.length()).toInt())
    DataInputStream(file.inputStream()).use { it.readFully(header) }
    return when {
        header.take(3) == jpegSignature -> "image/jpeg"
        header.take(8) == pngSignature -> "image/png"
        header.size == 12 && header.decodeToString(0, 4) == "RIFF" && header.decodeToString(8, 12) == "WEBP" -> "image/webp"
        else -> null
    }
}

private val jpegSignature = listOf(0xff.toByte(), 0xd8.toByte(), 0xff.toByte())
private val pngSignature = listOf<Byte>(0x89.toByte(), 0x50, 0x4e, 0x47, 0x0d, 0x0a, 0x1a, 0x0a)
