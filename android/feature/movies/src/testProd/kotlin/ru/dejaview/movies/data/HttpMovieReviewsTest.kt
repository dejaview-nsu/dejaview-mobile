package ru.dejaview.movies.data

import kotlinx.coroutines.runBlocking
import okhttp3.mockwebserver.MockResponse
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import ru.dejaview.contracts.AppError
import ru.dejaview.contracts.AppResult
import ru.dejaview.movies.domain.ReviewSort
import ru.dejaview.movies.domain.ReviewVerdict
import ru.dejaview.movies.domain.ReviewsPage
import ru.dejaview.network.BackendClient
import ru.dejaview.testing.HttpsBackendFixture
import java.time.Instant

class HttpMovieReviewsTest {
    private val https = HttpsBackendFixture()
    private val repository = HttpMovieReviews(BackendClient(https.origin, https.http))

    @After
    fun close() = https.close()

    @Test
    fun loadsTheRequestedPublicPageAndMapsDeletedAuthors() =
        runBlocking {
            https.server.enqueue(MockResponse().setBody(PAGE))
            val value = (repository.load(7, ReviewSort.WORST, 2) as AppResult.Success).value
            val request = https.server.takeRequest()
            assertEquals("GET", request.method)
            assertEquals("/api/v1/movies/7/reviews?sort=worst&page=2", request.path)
            assertNull(request.getHeader("Cookie"))
            assertFalse(repository.canPublishDemoDrafts)
            assertTrue(value.hasMore)
            val review = value.reviews.single()
            assertEquals(ReviewVerdict.NEUTRAL, review.verdict)
            assertEquals(Instant.parse("2026-01-02T03:04:05Z"), review.createdAt)
            assertEquals(2L, review.likes)
            assertNull(review.author)
            assertNull(review.title)
        }

    @Test
    fun distinguishesEmptyReviewsMalformedPagesAndTransportErrors() =
        runBlocking {
            https.server.enqueue(MockResponse().setBody("""{"reviews":[],"has_more":false}"""))
            assertEquals(AppResult.Success(ReviewsPage(emptyList(), false)), repository.load(7, ReviewSort.BEST, 1))

            val malformed = AppResult.Failure(AppError.Unknown("INVALID_REVIEWS_RESPONSE"))
            val cases = listOf("{}", PAGE.replace("neutral", "bogus"), PAGE.replace("2026-01-02T03:04:05Z", "yesterday"))
            for (body in cases) {
                https.server.enqueue(MockResponse().setBody(body))
                assertEquals(malformed, repository.load(7, ReviewSort.NEWEST, 1))
            }
            https.server.enqueue(MockResponse().setResponseCode(204))
            assertEquals(malformed, repository.load(7, ReviewSort.OLDEST, 1))
            https.server.enqueue(MockResponse().setResponseCode(503))
            assertEquals(AppResult.Failure(AppError.ServiceUnavailable()), repository.load(7, ReviewSort.BEST, 1))
        }

    private companion object {
        const val PAGE = """{"reviews":[{"review_id":1,"username":null,"created_at":"2026-01-02T03:04:05Z",
            "is_edited":true,"verdict":"neutral","title":null,"body":"A synthetic review","likes":2,"dislikes":1,"extra":0}],"has_more":true}"""
    }
}
