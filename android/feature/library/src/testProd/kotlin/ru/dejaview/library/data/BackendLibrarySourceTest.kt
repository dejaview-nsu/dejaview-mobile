package ru.dejaview.library.data

import kotlinx.coroutines.runBlocking
import okhttp3.mockwebserver.MockResponse
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import ru.dejaview.contracts.AppError
import ru.dejaview.contracts.AppResult
import ru.dejaview.contracts.personal.PersonalMovieState
import ru.dejaview.contracts.session.SessionState
import ru.dejaview.library.domain.LibrarySort
import ru.dejaview.model.MovieList
import java.time.Instant

class BackendLibrarySourceTest {
    private val fixture = LibraryApiFixture()
    private val source = fixture.source
    private val server = fixture.server

    @After fun close() = fixture.close()

    @Test
    fun requestsAllSixSortsAndKeepsTheServerPageOrder() =
        runBlocking {
            val wireNames = listOf("newest", "oldest", "title_asc", "title_desc", "best", "worst")
            for ((sort, wire) in LibrarySort.entries.zip(wireNames)) {
                server.enqueue(MockResponse().setBody(responsePage(25, (1..24).reversed())))
                val page = (source.page(ACCOUNT, MovieList.WATCHLIST, sort, 1) as AppResult.Success).value
                val request = server.takeRequest()
                assertEquals("/api/v1/users/me/lists/want_to_watch?sort=$wire&page=1", request.path)
                assertEquals("dv_session=sample", request.getHeader("Cookie"))
                assertEquals((1L..24L).reversed().toList(), page.movies.map { it.movie.movieId })
                assertTrue(page.hasNext(1))
            }

            server.enqueue(MockResponse().setBody(responsePage(25, listOf(25))))
            val page = (source.page(ACCOUNT, MovieList.WATCHED, LibrarySort.NEWEST, 2) as AppResult.Success).value
            assertEquals("/api/v1/users/me/lists/watched?sort=newest&page=2", server.takeRequest().path)
            assertFalse(page.hasNext(2))
        }

    @Test
    fun usesTheMembershipEndpointAndAcceptsOnlyEmpty204Success() =
        runBlocking {
            server.enqueue(MockResponse().setBody(PERSONAL))
            assertEquals(AppResult.Success(PersonalMovieState.Ready(true, false, null)), source.state(ACCOUNT, 7))
            assertEquals("/api/v1/users/me/movies/7", server.takeRequest().path)

            for ((present, method) in listOf(true to "PUT", false to "DELETE")) {
                server.enqueue(MockResponse().setResponseCode(204))
                assertEquals(AppResult.Success(Unit), source.setMembership(ACCOUNT, 7, MovieList.WATCHED, present))
                val request = server.takeRequest()
                assertEquals("/api/v1/users/me/lists/watched/7", request.path)
                assertEquals(method, request.method)
                assertEquals(0L, request.bodySize)
            }
            server.enqueue(MockResponse().setBody("{}"))
            assertEquals(AppResult.Failure(AppError.Unknown("INVALID_RESPONSE")), source.setMembership(ACCOUNT, 7, MovieList.WATCHED, true))
            server.enqueue(MockResponse().setResponseCode(401))
            assertEquals(AppResult.Failure(AppError.Unauthenticated()), source.state(ACCOUNT, 7))
            assertEquals(SessionState.Expired, fixture.session.state.value)
        }

    @Test
    fun usesTheScoreFieldAndProtectedRatingMutationRoutes() =
        runBlocking {
            for ((rating, method) in listOf(9 to "PUT", null to "DELETE")) {
                server.enqueue(MockResponse().setResponseCode(204))
                assertEquals(AppResult.Success(Unit), source.setRating(ACCOUNT, 7, rating))
                val request = server.takeRequest()
                assertEquals("/api/v1/movies/7/rating", request.path)
                assertEquals(method, request.method)
                assertEquals("dv_session=sample", request.getHeader("Cookie"))
                assertEquals(if (rating == null) "" else """{"score":9}""", request.body.readUtf8())
            }
            server.enqueue(MockResponse().setResponseCode(404).setBody("""{"code":"MOVIE_NOT_FOUND"}"""))
            assertEquals(AppResult.Failure(AppError.NotFound("MOVIE_NOT_FOUND")), source.setRating(ACCOUNT, 7, 2))
            server.enqueue(MockResponse().setResponseCode(200).setBody("{}"))
            assertEquals(AppResult.Failure(AppError.Unknown("INVALID_RESPONSE")), source.setRating(ACCOUNT, 7, null))
        }

    @Test
    fun doesNotSendADesiredValueWithAnotherAccountsCookie() =
        runBlocking {
            fixture.onCookie = {
                fixture.session.setState(SessionState.Authenticated("viewer-two", Instant.MAX, "different-scope"))
            }
            assertEquals(AppResult.Failure(AppError.Unauthenticated()), source.setMembership(ACCOUNT, 7, MovieList.WATCHLIST, true))
            assertEquals(0, server.requestCount)
        }
}
