package ru.dejaview.image.data

import android.graphics.BitmapFactory
import android.graphics.ImageDecoder
import android.os.Build
import java.io.File
import java.io.IOException

internal fun isDecodableImage(file: File): Boolean =
    if (Build.VERSION.SDK_INT >= 28) {
        try {
            ImageDecoder
                .decodeBitmap(ImageDecoder.createSource(file)) { decoder, info, _ ->
                    decoder.setTargetSampleSize((maxOf(info.size.width, info.size.height) / 256).coerceAtLeast(1))
                }.recycle()
            true
        } catch (_: IOException) {
            false
        }
    } else {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(file.path, bounds)
        val options =
            BitmapFactory.Options().apply {
                val ratio = maxOf(bounds.outWidth, bounds.outHeight) / 256
                inSampleSize = Integer.highestOneBit(ratio.coerceAtLeast(1))
            }
        BitmapFactory.decodeFile(file.path, options)?.let {
            it.recycle()
            true
        } ?: false
    }
