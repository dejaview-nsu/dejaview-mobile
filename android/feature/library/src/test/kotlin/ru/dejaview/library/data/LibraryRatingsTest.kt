package ru.dejaview.library.data

import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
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

@OptIn(ExperimentalCoroutinesApi::class)
class LibraryRatingsTest {
    private val sessions = FakeSession(SessionState.Authenticated("viewer", Instant.MAX, TEST_SCOPE))
    private val source = LibraryTestSource()
    private val lists = LibraryRepository(source, sessions)
    private val card: PersonalMoviesRepository = lists

    @Test
    fun confirmedRatingsRefreshTheCardAndBothListsWithoutChangingMembership() =
        runTest {
            source.membership = PersonalMovieState.Ready(true, false, 5)
            val summaryReloads = mutableListOf<Long>()
            backgroundScope.launch { card.ratingRevision(7).collect { summaryReloads += it } }
            runCurrent()
            card.setMembership(7, MovieList.WATCHLIST, true)
            runCurrent()
            assertEquals(listOf(0L), summaryReloads)
            for ((index, score) in listOf(8, 1, 10, 10, null, null).withIndex()) {
                assertEquals(AppResult.Success(Unit), card.setRating(7, score))
                runCurrent()
                assertEquals(index.toLong() + 1, summaryReloads.last())
                assertEquals(0L, card.ratingRevision(9).first())
                assertEquals(PersonalMovieState.Ready(true, false, score), card.observe(7).first())
                val page = (lists.page(MovieList.WATCHLIST, LibrarySort.BEST, 1) as AppResult.Success).value
                assertEquals(score, page.movies.single().userRating)
            }
            assertEquals(listOf(8, 1, 10, 10, null, null), source.scores)
            assertEquals(mapOf(MovieList.WATCHLIST to 7L, MovieList.WATCHED to 6L), lists.revisions.first().versions)
        }

    @Test
    fun invalidAndFailedWritesLeaveTheConfirmedValuesAndRevisionsAlone() =
        runTest {
            for (score in listOf(0, 11)) {
                assertEquals(AppResult.Failure(AppError.Validation("rating")), card.setRating(7, score))
            }
            assertTrue(source.scores.isEmpty())
            source.rate = { AppResult.Failure(AppError.Offline()) }
            assertEquals(AppResult.Failure(AppError.Offline()), card.setRating(7, 5))
            assertEquals(PersonalMovieState.Ready(false, false, 8), card.observe(7).first())
            assertEquals(0L, card.ratingRevision(7).first())
            assertTrue(
                lists.revisions
                    .first()
                    .versions
                    .isEmpty(),
            )
        }

    @Test
    fun aLateRatingDoesNotPublishIntoAnotherSession() =
        runTest {
            card.setRating(7, 9)
            val finish = CompletableDeferred<Unit>()
            source.rate = {
                finish.await()
                AppResult.Success(Unit)
            }
            val request = async { card.setRating(7, 8) }
            runCurrent()
            assertEquals(listOf(9, 8), source.scores)
            sessions.setState(SessionState.Authenticated("viewer-two", Instant.MAX, "new-scope"))
            finish.complete(Unit)
            assertEquals(AppResult.Failure(AppError.Unauthenticated()), request.await())
            assertEquals(PersonalMovieState.Unknown, card.observe(7).first())
            assertEquals(0L, card.ratingRevision(7).first())
            assertTrue(
                lists.revisions
                    .first()
                    .versions
                    .isEmpty(),
            )
        }
}
