package ru.dejaview.library.data

import kotlinx.coroutines.runBlocking
import okhttp3.mockwebserver.MockResponse
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import ru.dejaview.contracts.AppError
import ru.dejaview.contracts.AppResult
import ru.dejaview.contracts.session.SessionState

class BackendRatingTest {
    private val fixture = LibraryApiFixture()
    private val source = fixture.source
    private val server = fixture.server

    @After fun clear() = fixture.close()

    @Test
    fun sendsTheExactScoreInPutAndAnEmptyDelete() =
        runBlocking {
            for (score in listOf(1, 5, 8, 8, 10, null, null)) {
                server.enqueue(MockResponse().setResponseCode(204))
                assertEquals(AppResult.Success(Unit), source.setRating(ACCOUNT, 7, score))
                val request = server.takeRequest()
                assertEquals("dv_session=sample", request.getHeader("Cookie"))
                assertEquals("/api/v1/movies/7/rating", request.path)
                if (score == null) {
                    assertEquals("DELETE", request.method)
                    assertEquals(0L, request.bodySize)
                } else {
                    assertEquals("PUT", request.method)
                    assertTrue(requireNotNull(request.getHeader("Content-Type")).startsWith("application/json"))
                    assertEquals("{\"score\":$score}", request.body.readUtf8())
                }
            }
        }

    @Test
    fun rejectsUnexpectedSuccessAndExpiresTheSessionOn401() =
        runBlocking {
            server.enqueue(MockResponse().setBody("{}"))
            assertEquals(AppResult.Failure(AppError.Unknown("INVALID_RESPONSE")), source.setRating(ACCOUNT, 7, 8))
            server.enqueue(MockResponse().setResponseCode(401))
            assertEquals(AppResult.Failure(AppError.Unauthenticated()), source.setRating(ACCOUNT, 7, null))
            assertEquals(SessionState.Expired, fixture.session.state.value)
        }

    @Test
    fun keepsTheScoreValidationFieldAndNotFoundStatusForAnInt64Id() =
        runBlocking {
            val movieId = 4_294_967_297L
            server.enqueue(
                MockResponse().setResponseCode(400).setBody(
                    """{"code":"INVALID_PARAMETER","message":"Synthetic validation","field":"score"}""",
                ),
            )
            assertEquals(AppResult.Failure(AppError.Validation("score", "INVALID_PARAMETER")), source.setRating(ACCOUNT, movieId, 11))
            assertEquals("/api/v1/movies/$movieId/rating", server.takeRequest().path)
            server.enqueue(
                MockResponse().setResponseCode(404).setBody("""{"code":"MOVIE_NOT_FOUND","message":"Synthetic response","field":null}"""),
            )
            assertEquals(AppResult.Failure(AppError.NotFound("MOVIE_NOT_FOUND")), source.setRating(ACCOUNT, movieId, null))
            assertTrue(fixture.session.state.value is SessionState.Authenticated)
        }
}
