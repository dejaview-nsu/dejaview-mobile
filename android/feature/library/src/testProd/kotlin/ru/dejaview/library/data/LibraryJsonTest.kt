package ru.dejaview.library.data

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Test
import ru.dejaview.contracts.personal.PersonalMovieState

class LibraryJsonTest {
    @Test
    fun keepsExactPageBoundariesIncludingAnEmptyPagePastTheEnd() {
        for (total in listOf(0, 1, 24)) {
            val page = requireNotNull(libraryPage(parse(responsePage(total, 1..total)), 1))
            assertEquals(total, page.movies.size)
            assertEquals(total.toLong(), page.total)
            assertFalse(page.hasNext(1))
        }
        val pastEnd = requireNotNull(libraryPage(parse(responsePage(24, emptyList())), 2))
        assertEquals(emptyList<Any>(), pastEnd.movies)
        assertNull(libraryPage(parse(responsePage(25, listOf(1))), 1))
        assertNull(libraryPage(parse(responsePage(2, listOf(1, 1))), 1))
    }

    @Test
    fun acceptsExplicitNullsAndRejectsInvalidServerFieldTypes() {
        val body =
            """
            {"movies":[{"movie_id":9,"title":"Film","poster_url":"https://example.test/p",
            "average_rating":8.5,"user_rating":10}],"total":1}
            """.trimIndent()
        val page = requireNotNull(libraryPage(parse(body), 1))
        val entry = page.movies.single()
        assertEquals(8.5, requireNotNull(entry.averageRating), 0.0)
        assertEquals(10, entry.userRating)
        for ((old, bad) in listOf(
            "\"movies\"" to "\"items\"",
            "\"total\"" to "\"page\"",
            "\"total\":1" to "\"total\":-1",
            "\"movie_id\":9" to "\"movie_id\":0",
            "\"movie_id\":9" to "\"movie_id\":\"9\"",
            "\"Film\"" to "true",
            "\"https://example.test/p\"" to "4",
            "8.5" to "\"8.5\"",
            "8.5" to "11",
            "\"user_rating\":10" to "\"user_rating\":0",
            "\"user_rating\":10" to "\"user_rating\":[]",
        )) {
            assertNull(libraryPage(parse(body.replace(old, bad)), 1))
        }
        assertNull(libraryPage(parse("""{"total":1,"movies":[3]}"""), 1))
        assertEquals(PersonalMovieState.Ready(true, false, 1), membership(parse(PERSONAL.replace("null", "1"))))
        assertNull(membership(parse(PERSONAL.replace("true", "\"true\""))))
        assertNull(membership(parse(PERSONAL.replace("false", "0"))))
        assertNull(membership(parse(PERSONAL.replace("null", "\"8\""))))
    }

    @Test
    fun preservesInt64IdsAndRequiresKeysEvenWhenTheirValuesMayBeNull() {
        val id = 4_294_967_297L
        val fields =
            listOf(
                "\"movie_id\":$id",
                "\"title\":\"Film\"",
                "\"poster_url\":null",
                "\"average_rating\":null",
                "\"user_rating\":null",
            )

        fun pageWith(movie: List<String>) = libraryPage(parse("""{"total":1,"movies":[{${movie.joinToString(",")}}]}"""), 1)
        assertEquals(
            id,
            requireNotNull(pageWith(fields))
                .movies
                .single()
                .movie.movieId,
        )
        for (field in fields) assertNull(pageWith(fields - field))
        assertNull(membership(parse("""{"want_to_watch":true,"watched":false}""")))
    }

    private fun parse(raw: String) = Json.parseToJsonElement(raw).jsonObject
}
