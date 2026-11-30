package ru.dejaview.network

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import ru.dejaview.contracts.AppResult
import ru.dejaview.model.MovieSummary

class MediaResultsTest {
    private fun parse(raw: String) = parseMediaSearchResults(Json.parseToJsonElement(raw).jsonObject)

    @Test fun returnsZeroOrOneFilmWithRealNullableFields() {
        assertEquals(AppResult.Success(emptyList<MovieSummary>()), parse("""{"results":[]}"""))
        val movie = """{"movie_id":12,"title":"Sample","year":null,"poster_url":null,"overview":null}"""
        assertEquals(AppResult.Success(listOf(MovieSummary(12, "Sample"))), parse("""{"results":[$movie]}"""))
        assertTrue(parse("""{"results":[$movie,$movie]}""") is AppResult.Failure)
        assertTrue(parse("""{"results":[{"movie_id":12}]}""") is AppResult.Failure)
        assertTrue(parse("""{}""") is AppResult.Failure)
    }

    @Test
    fun checksEveryRequiredFieldAndAcceptsPopulatedOptionalValues() {
        val pairs =
            mapOf(
                "movie_id" to "12",
                "title" to "\"Train\"",
                "year" to "2020",
                "poster_url" to "\"https://example.test/p.png\"",
                "overview" to "\"A night train\"",
            )

        fun movie(fields: Map<String, String>) =
            fields.entries.joinToString(separator = ",", prefix = "{\"results\":[{", postfix = "}]}") { (key, raw) ->
                "\"$key\":$raw"
            }
        assertEquals(
            AppResult.Success(listOf(MovieSummary(12, "Train", 2020, "https://example.test/p.png", "A night train"))),
            parse(movie(pairs)),
        )
        for (key in pairs.keys) assertTrue(parse(movie(pairs - key)) is AppResult.Failure)
        val invalidValues =
            listOf(
                "movie_id" to "\"12\"",
                "movie_id" to "1.2",
                "title" to "3",
                "year" to "\"2020\"",
                "year" to "true",
                "poster_url" to "1",
                "overview" to "[]",
                "overview" to "false",
            )
        for (bad in invalidValues) assertTrue(parse(movie(pairs + bad)) is AppResult.Failure)
        assertTrue(parse("""{"results":[4]}""") is AppResult.Failure)
    }
}
