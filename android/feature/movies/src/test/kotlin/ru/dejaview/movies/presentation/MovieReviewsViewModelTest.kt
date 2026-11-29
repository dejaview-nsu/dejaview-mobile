package ru.dejaview.movies.presentation

import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.cancel
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import ru.dejaview.contracts.AppError
import ru.dejaview.contracts.AppResult
import ru.dejaview.contracts.session.SessionState
import ru.dejaview.movies.domain.MovieReview
import ru.dejaview.movies.domain.MovieReviewsRepository
import ru.dejaview.movies.domain.ReviewSort
import ru.dejaview.movies.domain.ReviewVerdict
import ru.dejaview.movies.domain.ReviewsPage
import java.time.Instant

@OptIn(ExperimentalCoroutinesApi::class)
class MovieReviewsViewModelTest {
    private val dispatcher = StandardTestDispatcher()
    private val review = MovieReview(1, null, Instant.EPOCH, false, ReviewVerdict.NEUTRAL, null, "sample", 0, 0)
    private val account = SessionState.Authenticated("viewer", Instant.MAX, "session")
    private var demo = true
    private var reply: suspend (ReviewSort, Int) -> AppResult<ReviewsPage> = { _, _ -> AppResult.Success(ReviewsPage(emptyList(), false)) }
    private lateinit var model: MovieReviewsViewModel

    @Before
    fun setup() {
        Dispatchers.setMain(dispatcher)
        model =
            MovieReviewsViewModel(
                7,
                object : MovieReviewsRepository {
                    override val canPublishDemoDrafts: Boolean get() = demo

                    override suspend fun load(
                        movieId: Long,
                        sort: ReviewSort,
                        page: Int,
                    ) = reply(sort, page)
                },
            )
    }

    @After
    fun close() {
        model.viewModelScope.cancel()
        Dispatchers.resetMain()
    }

    @Test
    fun sortsCancelsAndRetriesTheRequestedPage() =
        runTest(dispatcher) {
            var firstAttempt = true
            reply = { sort, page ->
                when {
                    sort == ReviewSort.BEST -> awaitCancellation()
                    page == 1 -> AppResult.Success(ReviewsPage(listOf(review), true))
                    firstAttempt -> {
                        firstAttempt = false
                        AppResult.Failure(AppError.Offline())
                    }
                    else -> AppResult.Success(ReviewsPage(listOf(review, review.copy(id = 2)), false))
                }
            }
            model.ensureLoaded()
            model.ensureLoaded()
            runCurrent()
            model.sort(ReviewSort.WORST)
            model.sort(ReviewSort.WORST)
            runCurrent()
            assertEquals(listOf(review), model.state.value.items)
            model.loadNext()
            runCurrent()
            assertTrue(model.state.value.failed)
            model.loadNext()
            runCurrent()
            model.loadNext()
            assertEquals(
                listOf(1L, 2L),
                model.state.value.items
                    .map { it.id },
            )
            assertFalse(model.state.value.hasMore)
        }
