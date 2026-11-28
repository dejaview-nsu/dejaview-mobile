package ru.dejaview.network

import kotlinx.coroutines.runBlocking
import okhttp3.OkHttpClient
import okhttp3.Protocol
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import ru.dejaview.contracts.AppError
import ru.dejaview.contracts.session.SessionCookieStore
import ru.dejaview.contracts.session.SessionRequest
import java.net.URI

class ProtectedRequestTest {
    private var currentGeneration = 1L
    private var cookie: String? = "dv_session=sample"
    private val sessions =
        object : SessionCookieStore {
            override fun request(uri: URI): SessionRequest {
                assertEquals(URI("https://api.example.test/api/v1/movies/1"), uri)
                return SessionRequest(currentGeneration, cookie)
            }

            override fun invalidate(generation: Long) {
                assertEquals(currentGeneration, generation)
                currentGeneration++
                cookie = null
            }
        }

    private fun client(
        status: Int,
        onRequest: () -> Unit = {},
    ): BackendClient {
        val http =
            OkHttpClient
                .Builder()
                .addInterceptor {
                    assertEquals("dv_session=sample", it.request().header("Cookie"))
                    onRequest()
                    Response
                        .Builder()
                        .request(it.request())
                        .protocol(Protocol.HTTP_1_1)
                        .code(status)
                        .message("fixture")
                        .body("{}".toResponseBody())
                        .build()
                }.build()
        return BackendClient("https://api.example.test", http)
    }

    @Test
    fun onlyProtectedUnauthorizedExpiresTheSession() =
        runBlocking {
            assertEquals(AppError.Forbidden(), client(403).sendProtected("movies/1", null, sessions).error)
            assertEquals(1L, currentGeneration)
            assertEquals(AppError.Unauthenticated(), client(401).sendProtected("movies/1", null, sessions).error)
            assertEquals(2L, currentGeneration)
            val guest = client(200) { error("Guest request reached transport") }
            assertEquals(AppError.Unauthenticated(), guest.sendProtected("movies/1", null, sessions).error)
        }

    @Test
    fun aSuccessfulReplyCannotCrossSessionGenerations() =
        runBlocking {
            val switched = client(200) { currentGeneration++ }
            val reply = switched.sendProtected("movies/1", null, sessions)
            assertEquals(AppError.Unauthenticated(), reply.error)
            assertNull(reply.body)
        }

    @Test
    fun pathOutsideApiIsRejectedBeforeCookieLookup() =
        runBlocking {
            val result = client(200).sendProtected("../outside", null, sessions)
            assertEquals(AppError.ServiceUnavailable("API_NOT_CONFIGURED"), result.error)
        }
}
