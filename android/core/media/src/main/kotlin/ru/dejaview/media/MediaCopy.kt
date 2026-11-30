package ru.dejaview.media

import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import java.io.InputStream
import java.io.OutputStream

internal suspend fun copyWithinLimit(
    source: InputStream,
    target: OutputStream,
    limit: Long,
): Long? {
    val buffer = ByteArray(DEFAULT_BUFFER_SIZE)
    var size = 0L
    while (true) {
        currentCoroutineContext().ensureActive()
        val count = source.read(buffer)
        if (count == -1) return size
        if (count > limit - size) return null
        target.write(buffer, 0, count)
        size += count
    }
}
