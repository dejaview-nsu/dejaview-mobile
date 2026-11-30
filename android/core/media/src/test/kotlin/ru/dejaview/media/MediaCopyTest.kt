package ru.dejaview.media

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.ByteArrayInputStream
import java.io.InputStream
import java.io.OutputStream

class MediaCopyTest {
    @Test fun acceptsExactLimitAndStopsAtFirstOverflow() =
        runBlocking {
            val limit = 50L * 1024 * 1024
            for (size in listOf(0L, limit, limit + 1)) {
                var remaining = size
                var written = 0L
                val source =
                    object : InputStream() {
                        override fun read(): Int = error("Expected buffered copy")

                        override fun read(
                            buffer: ByteArray,
                            off: Int,
                            len: Int,
                        ): Int {
                            assertTrue(len <= 8192)
                            if (remaining == 0L) return -1
                            val count = minOf(len.toLong(), remaining).toInt()
                            remaining -= count
                            return count
                        }
                    }
                val sink =
                    object : OutputStream() {
                        override fun write(value: Int): Unit = error("Expected buffered copy")

                        override fun write(
                            buffer: ByteArray,
                            off: Int,
                            len: Int,
                        ) {
                            written += len
                        }
                    }
                assertEquals(if (size > limit) null else size, copyWithinLimit(source, sink, limit))
                assertEquals(minOf(size, limit), written)
            }
        }

    @Test fun checksCancellationBetweenChunks() =
        runBlocking {
            var cancelled = false
            val job =
                launch {
                    val sink =
                        object : OutputStream() {
                            override fun write(value: Int) {
                                coroutineContext[kotlinx.coroutines.Job]?.cancel()
                            }
                        }
                    try {
                        copyWithinLimit(ByteArrayInputStream(byteArrayOf(1)), sink, 10)
                    } catch (_: CancellationException) {
                        cancelled = true
                    }
                }
            job.join()
            assertTrue(cancelled)
        }

    @Test fun durationUsesMilliseconds() {
        assertNull(validateVideoDuration(30_000))
        assertEquals("DURATION_TOO_LONG", validateVideoDuration(30_001))
        assertEquals("FILE_CORRUPTED", validateVideoDuration(null))
        assertEquals("FILE_CORRUPTED", validateVideoDuration(0))
    }
}
