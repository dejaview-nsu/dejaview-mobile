package ru.dejaview.movies.presentation

import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.cancel
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlinx.coroutines.yield
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import ru.dejaview.contracts.AppError
import ru.dejaview.contracts.AppResult
import ru.dejaview.contracts.personal.PersonalMovieState
import ru.dejaview.contracts.personal.PersonalMoviesRepository
import ru.dejaview.contracts.session.SessionState
import ru.dejaview.movies.domain.MovieDetails
import ru.dejaview.movies.domain.RatingSummary
import ru.dejaview.testing.FakePersonalMoviesRepository
import ru.dejaview.testing.FakeSession
import java.time.Instant

@OptIn(ExperimentalCoroutinesApi::class)
class MovieViewModelTest {
    private val dispatcher = StandardTestDispatcher()
    private val session = FakeSession()
    private val fake = FakePersonalMoviesRepository(session)
    private val movie = MovieDetails(7, "Synthetic title", "Original", rating = RatingSummary.Available(7.5, 2))
    private var reply: AppResult<MovieDetails> = AppResult.Success(movie)
    private var loads = 0
    private var reads = 0
    private val writes = mutableListOf<Int?>()
    private var beforeWrite: suspend () -> Unit = {}
    private lateinit var model: MovieViewModel

    @Before
    fun setUp() {
        Dispatchers.setMain(dispatcher)
    }

    private fun openMovie() {
        val personal =
            object : PersonalMoviesRepository by fake {
                override suspend fun refresh(movieId: Long): AppResult<Unit> {
                    reads++
                    yield()
                    return fake.refresh(movieId)
                }

                override suspend fun setRating(
                    movieId: Long,
                    rating: Int?,
                ): AppResult<Unit> {
                    writes += rating
                    beforeWrite()
                    return fake.setRating(movieId, rating)
                }
            }
        model =
            MovieViewModel(7, {
                loads++
                yield()
                reply
            }, personal, session)
    }

    @After
    fun tearDown() {
        model.viewModelScope.cancel()
        Dispatchers.resetMain()
    }

    @Test
    fun guestLoadsAndRetriesThePublicCardWithoutPrivateCalls() =
        runTest(dispatcher) {
            val missing = AppError.NotFound()
            reply = AppResult.Failure(missing)
            openMovie()
            runCurrent()
            assertEquals(MovieState.Failed(missing), model.state.value)
            reply = AppResult.Success(movie)
            model.retryPersonal()
            model.setRating(9)
            model.retry()
            model.retry()
            runCurrent()
            assertEquals(MovieState.Loaded(movie), model.state.value)
            assertEquals(2, loads)
            assertEquals(0, reads)
            assertEquals(emptyList<Int>(), writes)
        }

    @Test
    fun confirmedRatingRefreshesPublicDetailsAndLogoutClearsPrivateState() =
        runTest(dispatcher) {
            session.setState(SessionState.Authenticated("viewer", Instant.MAX, "synthetic"))
            openMovie()
            runCurrent()
            assertEquals(PersonalMovieState.Ready(false, false, null), model.personalState.value.state)
            reply = AppResult.Failure(AppError.Offline())
            model.setRating(9)
            model.setRating(3)
            runCurrent()
            assertEquals(listOf(9), writes)
            assertEquals(PersonalMovieState.Ready(false, false, 9), model.personalState.value.state)
            assertEquals(MovieState.Loaded(movie.copy(rating = RatingSummary.Unavailable)), model.state.value)
            session.logout()
            runCurrent()
            assertEquals(PersonalMovieState.Unknown, model.personalState.value.state)
        }

    @Test
    fun ratingMarksWatchedOnlyWhenSelectedAndRemovalLeavesMembershipAlone() =
        runTest(dispatcher) {
            session.setState(SessionState.Authenticated("viewer", Instant.MAX, "synthetic"))
            openMovie()
            runCurrent()
            model.setRating(8, markWatched = true)
            runCurrent()
            assertEquals(PersonalMovieState.Ready(false, true, 8), model.personalState.value.state)
            model.setRating(null)
            runCurrent()
            assertEquals(PersonalMovieState.Ready(false, true, null), model.personalState.value.state)
        }

    @Test
    fun retriesPrivateStateAndKeepsThePublicCardWhenRatingFailsOrTheSessionChanges() =
        runTest(dispatcher) {
            val account = SessionState.Authenticated("viewer", Instant.MAX, "synthetic")
            session.setState(account)
            openMovie()
            runCurrent()
            model.retryPersonal()
            model.retryPersonal()
            runCurrent()
            assertEquals(2, reads)
            model.retryPersonal()
            runCurrent()
            assertEquals(3, reads)

            model.setRating(11)
            runCurrent()
            assertEquals(AppError.Validation("rating"), model.ratingEdit.value?.error)
            assertEquals(MovieState.Loaded(movie), model.state.value)
            assertEquals(1, loads)

            beforeWrite = { session.logout() }
            model.setRating(9)
            runCurrent()
            assertEquals(PersonalMovieState.Unknown, model.personalState.value.state)
            assertEquals(1, loads)

            session.setState(account.copy(accountScope = "second-scope"))
            beforeWrite = {}
            model.setRating(null)
            runCurrent()
            assertEquals(RatingEdit("second-scope"), model.ratingEdit.value)
            assertEquals(2, loads)
        }
}
