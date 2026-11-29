package ru.dejaview.library.data

import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import ru.dejaview.contracts.AppError
import ru.dejaview.contracts.AppResult
import ru.dejaview.contracts.personal.PersonalMovieState
import ru.dejaview.contracts.personal.PersonalMoviesRepository
import ru.dejaview.contracts.session.SessionState
import ru.dejaview.library.domain.LibrarySort
import ru.dejaview.model.MovieList
import ru.dejaview.testing.FakeSession
import java.time.Instant

@OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
class LibraryRepositoryTest {
    private val session = FakeSession(SessionState.Authenticated("viewer", Instant.MAX, TEST_SCOPE))
    private val source = LibraryTestSource()
    private val lists = LibraryRepository(source, session)
    private val card: PersonalMoviesRepository = lists
    private val movieId = 7L

    @Test
    fun aCardMutationRefreshesOnlyTheChangedListAndPreservesRating() =
        runTest {
            assertEquals(PersonalMovieState.Unknown, card.observe(movieId).first())
            card.refresh(movieId)
            card.setMembership(movieId, MovieList.WATCHLIST, true)
            card.setMembership(movieId, MovieList.WATCHED, true)
            assertEquals(PersonalMovieState.Ready(true, true, 8), card.observe(movieId).first())
            assertEquals(mapOf(MovieList.WATCHLIST to 1L, MovieList.WATCHED to 1L), lists.revisions.first().versions)
            card.setMembership(movieId, MovieList.WATCHLIST, false)
            assertEquals(PersonalMovieState.Ready(false, true, 8), card.observe(movieId).first())
            val page = lists.page(MovieList.WATCHED, LibrarySort.NEWEST, 1) as AppResult.Success
            assertEquals(
                7L,
                page.value.movies
                    .single()
                    .movie.movieId,
            )
        }

    @Test
    fun aTimedOutWriteDoesNotPublishNewMembership() =
        runTest {
            source.change = { AppResult.Failure(AppError.Timeout()) }
            assertEquals(AppResult.Failure(AppError.Timeout()), card.setMembership(movieId, MovieList.WATCHLIST, true))
            assertEquals(PersonalMovieState.Ready(false, false, 8), card.observe(movieId).first())
            assertTrue(
                lists.revisions
                    .first()
                    .versions
                    .isEmpty(),
            )
        }

    @Test
    fun clearsTheOldSessionAndIgnoresAnInFlightWriteAfterLogout() =
        runTest {
            backgroundScope.launch { lists.clearOnSessionChange() }
            val release = CompletableDeferred<Unit>()
            source.change = {
                release.await()
                AppResult.Success(Unit)
            }
            val write = async { card.setMembership(movieId, MovieList.WATCHLIST, true) }
            runCurrent()
            assertEquals(listOf(MovieList.WATCHLIST to true), source.mutations)
            session.logout()
            runCurrent()
            release.complete(Unit)
            assertEquals(AppResult.Failure(AppError.Unauthenticated()), write.await())
            assertEquals(PersonalMovieState.Unknown, card.observe(movieId).first())
            session.setState(SessionState.Authenticated("viewer-two", Instant.MAX, "second-session"))
            assertEquals(PersonalMovieState.Unknown, card.observe(movieId).first())
            assertTrue(
                lists.revisions
                    .first()
                    .versions
                    .isEmpty(),
            )
        }
}
