package ru.dejaview.media

import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.io.ByteArrayOutputStream
import java.io.OutputStream

class LimitedCopyTest {
    @Test
    fun acceptsExactSizeAndProbesOnlyOneExtraByte() =
        runBlocking {
            val exact = byteArrayOf(1, 2, 3)
            val output = ByteArrayOutputStream()
            assertEquals(3L, exact.inputStream().copyWithinLimit(output, 3))
            assertArrayEquals(exact, output.toByteArray())
            val oversized = (exact + byteArrayOf(4, 5)).inputStream()
            assertNull(oversized.copyWithinLimit(ByteArrayOutputStream(), 3))
            assertEquals(5, oversized.read())
        }

    @Test
    fun enforcesTheTenMebibyteBoundary() =
        runBlocking {
            val limit = 10 * 1024 * 1024
            OutputStream.nullOutputStream().use { output ->
                assertEquals(limit.toLong(), ByteArray(limit).inputStream().copyWithinLimit(output, limit.toLong()))
                assertNull(ByteArray(limit + 1).inputStream().copyWithinLimit(output, limit.toLong()))
            }
        }
}
