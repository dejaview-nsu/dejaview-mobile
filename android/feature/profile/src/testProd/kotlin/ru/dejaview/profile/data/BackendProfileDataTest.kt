package ru.dejaview.profile.data

import kotlinx.coroutines.runBlocking
import okhttp3.mockwebserver.Dispatcher
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.RecordedRequest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import ru.dejaview.contracts.AppError
import ru.dejaview.contracts.AppResult
import ru.dejaview.contracts.session.SessionCookieStore
import ru.dejaview.contracts.session.SessionRequest
import ru.dejaview.contracts.session.SessionState
import ru.dejaview.network.BackendClient
import ru.dejaview.profile.ProfileCollection
import ru.dejaview.profile.ProfileSort
import ru.dejaview.testing.FakeSession
import ru.dejaview.testing.HttpsBackendFixture
import java.net.URI
import java.time.Instant

class BackendProfileDataTest {
    @Test
    fun usesTheCookieForSummaryAndEachCollection() =
        withBackend { fixture, source, _ ->
            fixture.server.dispatcher =
                object : Dispatcher() {
                    override fun dispatch(request: RecordedRequest): MockResponse {
                        if (request.getHeader("Cookie") != "dv_session=sample") return MockResponse().setResponseCode(401)
                        return when (request.path) {
                            "/api/v1/users/me" -> MockResponse().setBody(PROFILE)
                            "/api/v1/users/me/lists/want_to_watch" -> MockResponse().setBody("""{"total":5,"movies":[]}""")
                            "/api/v1/users/me/ratings?sort=best&page=2" -> MockResponse().setBody("""{"movies":[],"total":24}""")
                            "/api/v1/users/me/reviews?sort=newest&page=1" -> MockResponse().setBody(REVIEWS)
                            else -> MockResponse().setResponseCode(404)
                        }
                    }
                }
            val summary = (source.details(ACCOUNT) as AppResult.Success).value
            assertEquals(5L, summary.watchlistCount)
            assertEquals(7.6, summary.averageRating, 0.0)
            val ratings = source.films(ACCOUNT, ProfileCollection.RATINGS, ProfileSort.BEST, 2)
            assertTrue(ratings is AppResult.Success && ratings.value.films.isEmpty())
            val reviews = source.films(ACCOUNT, ProfileCollection.REVIEWS, ProfileSort.NEWEST, 1)
            assertEquals(
                "positive",
                (reviews as AppResult.Success)
                    .value.films
                    .single()
                    .review
                    ?.verdict,
            )
            assertEquals(4, fixture.server.requestCount)
        }

    @Test
    fun refusesOldAccountAndExpiresCurrentSessionOnUnauthorizedResponse() =
        withBackend { fixture, source, session ->
            val oldAccount = source.films("previous", ProfileCollection.RATINGS, ProfileSort.NEWEST, 1)
            assertEquals(AppResult.Failure(AppError.Unauthenticated()), oldAccount)
            assertEquals(0, fixture.server.requestCount)
            fixture.server.enqueue(MockResponse().setResponseCode(401))
            val expired = source.films(ACCOUNT, ProfileCollection.RATINGS, ProfileSort.NEWEST, 1)
            assertEquals(AppResult.Failure(AppError.Unauthenticated()), expired)
            assertEquals(SessionState.Expired, session.state.value)
        }

    private fun withBackend(block: suspend (HttpsBackendFixture, BackendProfileData, FakeSession) -> Unit) {
        HttpsBackendFixture().use { fixture ->
            val session = FakeSession(SessionState.Authenticated("viewer", Instant.MAX, ACCOUNT))
            val cookies =
                object : SessionCookieStore {
                    override fun request(uri: URI) = SessionRequest(1, "dv_session=sample")

                    override fun invalidate(generation: Long) = session.expire()
                }
            val source = BackendProfileData(BackendClient(fixture.origin, fixture.http), cookies, session)
            runBlocking { block(fixture, source, session) }
        }
    }

    private companion object {
        const val ACCOUNT = "synthetic-account"
        const val PROFILE = """
            {"username":"viewer","birth_year":2000,"registered_at":"2026-01-02T12:00:00Z",
             "stats":{"watched_count":3,"ratings_count":5,"average_rating":7.6,"reviews_count":1}}
        """
        const val REVIEWS = """
            {"total":1,"items":[{"movie":{"movie_id":42,"title":"Synthetic film","poster_url":null,"user_rating":null},
             "review":{"title":null,"body":"Review body","verdict":"positive","created_at":"2026-01-02T12:00:00Z",
                       "is_edited":false,"likes":0}}]}
        """
    }
}
