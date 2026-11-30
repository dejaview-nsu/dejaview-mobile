package ru.dejaview.movies.data

import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test
import ru.dejaview.contracts.AppResult
import ru.dejaview.movies.domain.ReviewSort

class DemoMovieReviewsTest {
    private val repository = DemoMovieReviews()

    @Test
    fun demoReviewsHaveStableSortOrderAndAreScopedToTheSampleFilm() =
        runTest {
            val expected =
                mapOf(
                    ReviewSort.BEST to listOf(1L, 2L),
                    ReviewSort.WORST to listOf(2L, 1L),
                    ReviewSort.NEWEST to listOf(1L, 2L),
                    ReviewSort.OLDEST to listOf(2L, 1L),
                )
            expected.forEach { (sort, ids) ->
                val page = (repository.load(1, sort, 1) as AppResult.Success).value
                assertEquals(ids, page.reviews.map { it.id })
                assertFalse(page.hasMore)
            }
            assertEquals(emptyList<Long>(), ids(1, 2))
            assertEquals(emptyList<Long>(), ids(2, 1))
        }

    private suspend fun ids(
        film: Long,
        page: Int,
    ): List<Long> = (repository.load(film, ReviewSort.BEST, page) as AppResult.Success).value.reviews.map { it.id }
}
