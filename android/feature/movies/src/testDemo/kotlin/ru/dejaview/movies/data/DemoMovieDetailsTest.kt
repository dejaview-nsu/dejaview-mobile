package ru.dejaview.movies.data

import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import ru.dejaview.contracts.AppError
import ru.dejaview.contracts.AppResult
import ru.dejaview.movies.domain.RatingSummary

class DemoMovieDetailsTest {
    private val repository = DemoMovieDetails()

    @Test
    fun opensDemoSearchAndLibraryMoviesAndExposesTheMissingStates() =
        runTest {
            val full = (repository.load(1) as AppResult.Success).value
            assertTrue(full.actors.isNotEmpty())
            assertEquals(RatingSummary.Available(8.2, 14), full.rating)
            val incomplete = (repository.load(2) as AppResult.Success).value
            assertTrue(incomplete.actors.isEmpty())
            assertNull(incomplete.posterUrl)
            assertEquals(RatingSummary.Unavailable, (repository.load(25) as AppResult.Success).value.rating)
            assertEquals(AppResult.Failure(AppError.NotFound("MOVIE_NOT_FOUND")), repository.load(Long.MAX_VALUE))
        }
}
