package ru.dejaview.media

import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import java.io.InputStream
import java.io.OutputStream

/** Copies at most the limit and returns null if another byte exists. The caller owns both streams. */
suspend fun InputStream.copyWithinLimit(
    output: OutputStream,
    limit: Long,
): Long? {
    val buffer = ByteArray(DEFAULT_BUFFER_SIZE)
    var total = 0L
    val context = currentCoroutineContext()
    while (true) {
        context.ensureActive()
        val count = read(buffer, 0, minOf(buffer.lastIndex.toLong(), limit - total).toInt() + 1)
        if (count == -1) return total
        total += count
        if (total > limit) return null
        output.write(buffer, 0, count)
    }
}
