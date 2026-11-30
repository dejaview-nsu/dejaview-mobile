package ru.dejaview.network

import kotlinx.coroutines.delay
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class RequestTimeoutsTest {
    @Test
    fun matchesTheWebClientsBudgets() {
        val cases =
            mapOf(
                "/api/v1/auth/login" to (null to 10_000L),
                "/api/v1/search/text" to (null to 10_000L),
                "/api/v1/search/image" to (15_000L to 20_000L),
                "/api/v1/search/audio" to (30_000L to 20_000L),
                "/api/v1/search/video" to (90_000L to 30_000L),
            )
        for ((path, expected) in cases) {
            val timeouts = requestTimeouts(HttpMethod.POST, path)
            assertEquals(expected, timeouts.uploadMillis to timeouts.responseMillis)
        }
        assertEquals(10_000L, requestTimeouts(HttpMethod.GET, "/api/v1/movies/1").responseMillis)
    }

    @Test
    fun expiresJsonRequestsAndStalledUploads() =
        runTest {
            val json =
                RequestTimeouts(10).execute {
                    delay(11)
                    "late JSON"
                }
            val upload =
                RequestTimeouts(20, 15).execute {
                    delay(16)
                    "late upload"
                }
            assertNull(json)
            assertNull(upload)
        }

    @Test
    fun givesUploadedMediaItsOwnResponseDeadline() =
        runTest {
            val timeouts = RequestTimeouts(responseMillis = 20, uploadMillis = 15)
            val onTime =
                timeouts.execute { uploaded ->
                    delay(14)
                    uploaded()
                    delay(19)
                    "response"
                }
            assertEquals("response", onTime)
            val late =
                timeouts.execute { uploaded ->
                    delay(1)
                    uploaded()
                    delay(21)
                    "late response"
                }
            assertNull(late)
            assertEquals("early error", timeouts.execute { "early error" })
        }
}
