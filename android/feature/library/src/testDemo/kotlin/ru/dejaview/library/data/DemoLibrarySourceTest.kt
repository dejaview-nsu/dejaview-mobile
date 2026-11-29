package ru.dejaview.library.data

import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import ru.dejaview.contracts.AppError
import ru.dejaview.contracts.AppResult
import ru.dejaview.contracts.session.SessionState
import ru.dejaview.library.domain.LibrarySort
import ru.dejaview.model.MovieList
import ru.dejaview.testing.FakeSession
import java.time.Instant

class DemoLibrarySourceTest {
    private val session = FakeSession(SessionState.Authenticated("viewer", Instant.MAX, TEST_SCOPE))
    private val source = DemoLibrarySource(session)

    @Test
    fun fakeUsesIndependentListsPagesAndEverySort() =
        runTest {
            for (sort in LibrarySort.entries) {
                val first = (source.page(TEST_SCOPE, MovieList.WATCHLIST, sort, 1) as AppResult.Success).value
                val second = (source.page(TEST_SCOPE, MovieList.WATCHLIST, sort, 2) as AppResult.Success).value
                assertEquals(24, first.movies.size)
                assertTrue(first.hasNext(1))
                assertEquals(1, second.movies.size)
                assertFalse(second.hasNext(2))
                assertEquals(25, (first.movies + second.movies).map { it.movie.movieId }.toSet().size)
            }
            repeat(2) { source.setMembership(TEST_SCOPE, 2, MovieList.WATCHLIST, false) }
            val personal = (source.state(TEST_SCOPE, 2) as AppResult.Success).value
            assertFalse(personal.inWatchlist)
            assertTrue(personal.isWatched)
            assertEquals(8, personal.myRating)
            session.logout()
            source.sessionChanged(null)
            assertEquals(AppResult.Failure(AppError.Unauthenticated()), source.state(TEST_SCOPE, 2))
        }
}
