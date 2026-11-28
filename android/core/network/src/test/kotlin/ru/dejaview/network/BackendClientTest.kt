package ru.dejaview.network

import kotlinx.coroutines.runBlocking
import okhttp3.OkHttpClient
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import okhttp3.mockwebserver.SocketPolicy
import okhttp3.tls.HandshakeCertificates
import okhttp3.tls.HeldCertificate
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import ru.dejaview.contracts.AppError
import java.net.InetAddress
import java.net.Proxy

class BackendClientTest {
    private val server = MockWebServer()
    private lateinit var client: BackendClient

    @Before
    fun start() {
        val certificate = HeldCertificate.Builder().addSubjectAlternativeName("127.0.0.1").build()
        val tls = HandshakeCertificates.Builder().heldCertificate(certificate).build()
        val trust = HandshakeCertificates.Builder().addTrustedCertificate(certificate.certificate).build()
        server.useHttps(tls.sslSocketFactory(), false)
        server.start(InetAddress.getByName("127.0.0.1"), 0)
        val http =
            OkHttpClient
                .Builder()
                .proxy(Proxy.NO_PROXY)
                .sslSocketFactory(trust.sslSocketFactory(), trust.trustManager)
                .build()
        client = BackendClient("https://127.0.0.1:${server.port}", http)
    }

    @After
    fun stop() = server.shutdown()

    @Test
    fun mapsHttpErrorsAndKeepsTheirStatus() =
        runBlocking {
            val cases =
                mapOf(
                    400 to AppError.Validation("file", "ERR"),
                    401 to AppError.Unauthenticated("ERR"),
                    403 to AppError.Forbidden("ERR"),
                    404 to AppError.NotFound("ERR"),
                    413 to AppError.InvalidFile("ERR"),
                    415 to AppError.InvalidFile("ERR"),
                    422 to AppError.Validation("file", "ERR"),
                    429 to AppError.RateLimit(12, "ERR"),
                    503 to AppError.ServiceUnavailable("ERR"),
                    500 to AppError.Unknown("ERR"),
                )
            for ((status, error) in cases) {
                server.enqueue(
                    MockResponse().setResponseCode(status).addHeader("Retry-After", "12").setBody("""{"code":"ERR","field":"file"}"""),
                )
                val reply = client.send("search/image")
                assertEquals(status, reply.status)
                assertEquals(error, reply.error)
                assertEquals("12", reply.retryAfter)
            }
        }

    @Test
    fun parsesJsonAndAcceptsEmptyMutations() =
        runBlocking {
            server.enqueue(MockResponse().setBody("""{"watched":true}"""))
            assertEquals(
                "true",
                client
                    .send("users/me/movies/1")
                    .body
                    ?.get("watched")
                    .toString(),
            )
            server.takeRequest()
            for (method in listOf(HttpMethod.PUT, HttpMethod.DELETE)) {
                server.enqueue(MockResponse().setResponseCode(204))
                val body = if (method == HttpMethod.PUT) "{}".toRequestBody() else null
                val reply = client.send("movies/1/rating", body, method = method)
                assertNull(reply.body)
                assertNull(reply.error)
                val request = server.takeRequest()
                assertEquals(method.name, request.method)
                assertEquals("/api/v1/movies/1/rating", request.path)
                assertEquals(if (method == HttpMethod.PUT) "{}" else "", request.body.readUtf8())
            }
        }

    @Test
    fun sendsBodylessMembershipPut() =
        runBlocking {
            server.enqueue(MockResponse().setResponseCode(204))
            val reply = client.send("users/me/lists/watched/1", method = HttpMethod.PUT)
            val request = server.takeRequest()
            assertEquals(204, reply.status)
            assertEquals("PUT", request.method)
            assertEquals(0L, request.bodySize)
        }

    @Test
    fun interruptedBodyReadKeepsTheReceivedStatus() =
        runBlocking {
            server.enqueue(MockResponse().setBody("x".repeat(4096)).setSocketPolicy(SocketPolicy.DISCONNECT_DURING_RESPONSE_BODY))
            val reply = client.send("movies/1")
            assertEquals(200, reply.status)
            assertEquals(AppError.Offline(), reply.error)
        }

    @Test
    fun rejectsOversizedJsonAndInvalidRetryDelays() =
        runBlocking {
            server.enqueue(MockResponse().setBody(" ".repeat(1024 * 1024) + "{}"))
            assertEquals(AppError.Unknown("INVALID_RESPONSE"), client.send("movies/1").error)
            server.enqueue(MockResponse().setResponseCode(429).setHeader("Retry-After", "later"))
            assertEquals(AppError.RateLimit(null), client.send("movies/1").error)
        }

    @Test
    fun rejectsMalformedSuccessAndReturnsProxyFailureWithoutReplayingPost() =
        runBlocking {
            server.enqueue(MockResponse().setBody("<html>broken</html>"))
            assertEquals(AppError.Unknown("INVALID_RESPONSE"), client.send("movies/1").error)
            server.enqueue(MockResponse().setResponseCode(503).addHeader("Retry-After", "0").setBody("<html>busy</html>"))
            server.enqueue(MockResponse().setBody("{}"))
            assertEquals(AppError.ServiceUnavailable(), client.send("search/image", "image".toRequestBody()).error)
            assertEquals(2, server.requestCount)
        }
}
