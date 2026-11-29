package ru.dejaview.movies.data

import kotlinx.coroutines.runBlocking
import okhttp3.mockwebserver.MockResponse
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import ru.dejaview.contracts.AppError
import ru.dejaview.contracts.AppResult
import ru.dejaview.movies.domain.MovieActor
import ru.dejaview.movies.domain.MovieCrew
import ru.dejaview.movies.domain.RatingSummary
import ru.dejaview.network.BackendClient
import ru.dejaview.testing.HttpsBackendFixture

class HttpMovieDetailsTest {
    private val fixture = HttpsBackendFixture()
    private val repository = HttpMovieDetails(BackendClient(fixture.origin, fixture.http))

    @After
    fun close() = fixture.close()

    @Test
    fun mapsFullGuestCardFromTheCurrentApi() =
        runBlocking {
            val full =
                """{"movie_id":7,"title":"Пример","original_title":"Sample","year":2025,"age_rating":"12+",
                "poster_url":"https://example.test/poster.png","runtime_min":84,"overview":"Описание",
                "genres":[{"id":1,"name":"Драма"}],"countries":[{"code":"RU","name":"Россия"}],
                "actors":[{"person_id":4,"name":"Актёр","character":null,"photo_url":null}],
                "crew":[{"person_id":5,"name":"Режиссёр","role":"director"}],"average_rating":8.7,"ratings_count":3,"extra":true}"""
            respond(200, full)
            val card = (repository.load(7) as AppResult.Success).value
            assertEquals("Sample", card.originalTitle)
            assertEquals(84, card.runtimeMinutes)
            assertEquals(listOf("Драма"), card.genres)
            assertEquals(listOf("Россия"), card.countries)
            assertEquals(listOf(MovieActor("Актёр", null, null)), card.actors)
            assertEquals(listOf(MovieCrew("Режиссёр", "director")), card.crew)
            assertEquals(RatingSummary.Available(8.7, 3), card.rating)
            val request = fixture.server.takeRequest()
            assertEquals("GET", request.method)
            assertEquals("/api/v1/movies/7", request.path)
            assertNull(request.getHeader("Cookie"))
        }

    @Test
    fun distinguishesNoRatingsFromAnUnavailableSummaryAndRetainsTheCard() =
        runBlocking {
            val summaries =
                listOf(
                    null,
                    """"average_rating":null,"ratings_count":0""",
                    """"average_rating":0,"ratings_count":3""",
                    """"average_rating":null,"ratings_count":"0"""",
                    """"average_rating":8,"ratings_count":0""",
                )
            for ((index, summary) in summaries.withIndex()) {
                respond(200, MINIMAL + (summary?.let { ",$it" } ?: "") + "}")
                val card = (repository.load(7) as AppResult.Success).value
                assertNull(card.year)
                assertEquals(emptyList<MovieActor>(), card.actors)
                assertEquals(if (index == 1) RatingSummary.Available(null, 0) else RatingSummary.Unavailable, card.rating)
            }
        }

    @Test
    fun rejectsBrokenRequiredFieldsAndPreservesTransportErrors() =
        runBlocking {
            val invalid = AppResult.Failure(AppError.Unknown("INVALID_MOVIE_RESPONSE"))
            for (body in listOf(
                "{}",
                MINIMAL.replace("\"movie_id\":7", "\"movie_id\":\"7\"") + "}",
                MINIMAL.replace("\"movie_id\":7", "\"movie_id\":8") + "}",
                MINIMAL.replace("\"year\":null,", "") + "}",
            )) {
                respond(200, body)
                assertEquals(invalid, repository.load(7))
            }
            respond(200, "[]")
            assertEquals(AppResult.Failure(AppError.Unknown("INVALID_RESPONSE")), repository.load(7))
            respond(204, "")
            assertEquals(invalid, repository.load(7))
            respond(404, """{"code":"MOVIE_NOT_FOUND"}""")
            assertEquals(AppResult.Failure(AppError.NotFound("MOVIE_NOT_FOUND")), repository.load(7))
            respond(503, """{"code":"MOVIE_UNAVAILABLE"}""")
            assertEquals(AppResult.Failure(AppError.ServiceUnavailable("MOVIE_UNAVAILABLE")), repository.load(7))
        }

    private fun respond(
        status: Int,
        body: String,
    ) {
        fixture.server.enqueue(MockResponse().setResponseCode(status).setBody(body))
    }

    private companion object {
        const val MINIMAL =
            """{"movie_id":7,"title":"Пример","original_title":"Sample","year":null,"age_rating":null,"poster_url":null,
                "runtime_min":null,"overview":null,"genres":[],"countries":[],"crew":[],"actors":[]"""
    }
}
