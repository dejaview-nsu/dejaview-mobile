package ru.dejaview.testing

import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Test
import ru.dejaview.contracts.AppError
import ru.dejaview.contracts.AppResult
import ru.dejaview.contracts.personal.PersonalMovieState
import ru.dejaview.contracts.session.SessionState
import ru.dejaview.model.MovieList
import java.time.Instant

class FakePersonalMoviesTest {
    private val account = SessionState.Authenticated("viewer", Instant.MAX, "first-login")
    private val sessions = FakeSession(account)
    private val movies = FakePersonalMoviesRepository(sessions)

    @Test
    fun independentMembershipAndRatingSurviveRepeatsAndInvalidWrites() =
        runBlocking {
            val card = movies.observe(4)
            val revision = movies.ratingRevision(4)
            assertEquals(PersonalMovieState.Unknown, card.first())
            assertEquals(0L, revision.first())
            movies.refresh(4)
            assertEquals(PersonalMovieState.Ready(false, false, null), card.first())
            for (rating in listOf(1, 10)) {
                movies.setRating(4, rating)
                assertEquals(PersonalMovieState.Ready(false, false, rating), card.first())
            }
            for (invalid in listOf(0, 11)) {
                assertEquals(AppResult.Failure(AppError.Validation("rating")), movies.setRating(4, invalid))
            }
            repeat(2) { movies.setMembership(4, MovieList.WATCHLIST, true) }
            movies.setMembership(4, MovieList.WATCHED, true)
            assertEquals(PersonalMovieState.Ready(true, true, 10), movies.observe(4).first())
            assertEquals(2L, revision.first())
            movies.setMembership(4, MovieList.WATCHLIST, false)
            movies.setRating(4, null)
            assertEquals(PersonalMovieState.Ready(false, true, null), card.first())
            assertEquals(3L, revision.first())
            assertEquals(0L, movies.ratingRevision(5).first())
            assertEquals(PersonalMovieState.Unknown, movies.observe(5).first())
        }

    @Test
    fun guestAndNextLoginCannotReadOrChangePreviousPersonalState() =
        runBlocking {
            val card = movies.observe(4)
            movies.setRating(4, 8)
            sessions.logout()
            assertEquals(PersonalMovieState.Unknown, card.first())
            assertEquals(0L, movies.ratingRevision(4).first())
            assertEquals(AppResult.Failure(AppError.Unauthenticated()), movies.refresh(4))
            assertEquals(AppResult.Failure(AppError.Unauthenticated()), movies.setMembership(4, MovieList.WATCHED, true))
            sessions.setState(account.copy(accountScope = "second-login"))
            assertEquals(PersonalMovieState.Unknown, card.first())
            movies.refresh(4)
            assertEquals(PersonalMovieState.Ready(false, false, null), card.first())
        }
}
