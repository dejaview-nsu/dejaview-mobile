package ru.dejaview.library.data

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import ru.dejaview.contracts.AppError
import ru.dejaview.contracts.AppResult
import ru.dejaview.contracts.personal.PersonalMovieState
import ru.dejaview.contracts.session.SessionState
import ru.dejaview.library.domain.LibrarySort
import ru.dejaview.model.MovieList
import ru.dejaview.testing.FakeSession
import java.time.Instant

@OptIn(ExperimentalCoroutinesApi::class)
class LibraryReadFailuresTest {
    private val sessions = FakeSession(SessionState.Authenticated("viewer", Instant.MAX, TEST_SCOPE))
    private val source = LibraryTestSource()
    private val repo = LibraryRepository(source, sessions)

    @Test
    fun cancellingAColdReadClearsLoading() =
        runTest {
            source.read = { awaitCancellation() }
            val reading = async { repo.refresh(7) }
            runCurrent()
            assertEquals(PersonalMovieState.Loading, repo.observe(7).first())
            reading.cancelAndJoin()
            assertEquals(PersonalMovieState.Unknown, repo.observe(7).first())
        }

    @Test
    fun keepsKnownStateWhenRefreshingFailsAndRejectsInvalidPages() =
        runTest {
            repo.refresh(7)
            val error = AppError.Offline()
            source.read = { AppResult.Failure(error) }
            assertEquals(AppResult.Failure(error), repo.refresh(7))
            assertEquals(PersonalMovieState.Error(error, source.membership), repo.observe(7).first())
            assertEquals(AppResult.Failure(error), repo.setMembership(8, MovieList.WATCHED, true))
            assertTrue(source.mutations.isEmpty())
            assertEquals(AppResult.Failure(AppError.Validation("page")), repo.page(MovieList.WATCHED, LibrarySort.NEWEST, 0))
            assertEquals(AppResult.Failure(error), repo.setRating(8, 9))
            assertTrue(source.scores.isEmpty())
            sessions.logout()
            assertEquals(AppResult.Failure(AppError.Unauthenticated()), repo.page(MovieList.WATCHED, LibrarySort.NEWEST, 1))
            assertEquals(AppResult.Failure(AppError.Unauthenticated()), repo.change(TEST_SCOPE, 7, MovieList.WATCHED, true))
        }
}
