package ru.dejaview.image.data

import kotlinx.coroutines.runBlocking
import okhttp3.mockwebserver.MockResponse
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import ru.dejaview.contracts.AppError
import ru.dejaview.contracts.AppResult
import ru.dejaview.contracts.media.PreparedMedia
import ru.dejaview.contracts.session.SessionCookieStore
import ru.dejaview.contracts.session.SessionRequest
import ru.dejaview.model.MovieSummary
import ru.dejaview.network.BackendClient
import ru.dejaview.testing.HttpsBackendFixture
import java.net.URI

class ImageBackendTest {
    private val fixture = HttpsBackendFixture()
    private val image = PreparedMedia("draft", "image/png", 3, null, "frame.png")
    private var sessionGeneration = 1L
    private val sessions =
        object : SessionCookieStore {
            override fun request(uri: URI): SessionRequest = SessionRequest(sessionGeneration, "dv_session=sample")

            override fun invalidate(generation: Long) {
                assertEquals(1L, generation)
                sessionGeneration++
            }
        }
    private val search = imageSearch(BackendClient(fixture.origin, fixture.http), sessions) { byteArrayOf(1, 2, 3).inputStream() }

    @After
    fun close() = fixture.close()

    @Test
    fun postsOneFileAndMapsZeroOrOneMovie() =
        runBlocking {
            val movieId = 4_294_967_297L
            val movie = """{"movie_id":$movieId,"title":"Train","year":null,"poster_url":null,"overview":null}"""
            val sent = mutableListOf<Long>()
            fixture.server.enqueue(MockResponse().setBody("""{"results":[$movie]}"""))
            assertEquals(AppResult.Success(listOf(MovieSummary(movieId, "Train"))), search.search(image, sent::add))
            val request = fixture.server.takeRequest()
            assertEquals("POST", request.method)
            assertEquals("/api/v1/search/image", request.path)
            assertEquals("dv_session=sample", request.getHeader("Cookie"))
            assertTrue(request.getHeader("Content-Type")?.startsWith("multipart/form-data") == true)
            val multipart = request.body.readUtf8()
            assertEquals(1, Regex("name=\"file\"").findAll(multipart).count())
            assertTrue(multipart.contains("filename=\"frame.png\""))
            assertTrue(multipart.contains("Content-Type: image/png"))
            assertEquals(listOf(3L), sent)
            fixture.server.enqueue(MockResponse().setBody("""{"results":[]}"""))
            assertEquals(AppResult.Success(emptyList<MovieSummary>()), search.search(image) {})
        }

    @Test
    fun returnsASchemaFailureForMissingNullableFieldsOrStringIds() =
        runBlocking {
            val valid = """{"movie_id":5,"title":"Train","year":null,"poster_url":null,"overview":null}"""
            val absentYear = valid.replace(""","year":null""", "")
            val stringId = valid.replace(""""movie_id":5""", """"movie_id":"5"""")
            for (movie in listOf(absentYear, stringId)) {
                fixture.server.enqueue(MockResponse().setBody("""{"results":[$movie]}"""))
                assertEquals(AppResult.Failure(AppError.Unknown("INVALID_RESPONSE")), search.search(image) {})
            }
        }

    @Test
    fun mapsBackendErrorsAndInvalidatesOnlyUnauthorized() =
        runBlocking {
            val cases =
                mapOf(
                    413 to AppError.InvalidFile("FILE_TOO_LARGE"),
                    415 to AppError.InvalidFile("UNSUPPORTED_FORMAT"),
                    422 to AppError.Validation("file", "FILE_CORRUPTED"),
                    503 to AppError.ServiceUnavailable("SEARCH_UNAVAILABLE"),
                    401 to AppError.Unauthenticated("SESSION_REQUIRED"),
                )
            for ((status, error) in cases) {
                val field = if (status in listOf(413, 415, 422)) "\"file\"" else "null"
                val body = """{"code":"${error.code}","message":"Synthetic response","field":$field}"""
                fixture.server.enqueue(MockResponse().setResponseCode(status).setBody(body))
                assertEquals(AppResult.Failure(error), search.search(image) {})
                assertEquals(if (status == 401) 2L else 1L, sessionGeneration)
            }
        }
}
