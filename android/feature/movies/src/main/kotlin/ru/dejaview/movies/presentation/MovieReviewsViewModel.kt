package ru.dejaview.movies.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import ru.dejaview.contracts.AppResult
import ru.dejaview.contracts.session.SessionState
import ru.dejaview.movies.domain.MovieReview
import ru.dejaview.movies.domain.MovieReviewsRepository
import ru.dejaview.movies.domain.ReviewSort
import ru.dejaview.movies.domain.ReviewVerdict
import java.time.Instant

internal data class MovieReviewsState(
    val sort: ReviewSort = ReviewSort.BEST,
    val items: List<MovieReview> = emptyList(),
    val page: Int = 0,
    val hasMore: Boolean = false,
    val loading: Boolean = false,
    val failed: Boolean = false,
)

internal data class ReviewDraft(
    val verdict: ReviewVerdict,
    val title: String,
    val body: String,
) {
    val length: Int get() = body.trim().let { it.codePointCount(0, it.length) }
    val valid: Boolean get() = length in MIN_REVIEW_LENGTH..MAX_REVIEW_LENGTH
}

internal const val MIN_REVIEW_LENGTH = 300
internal const val MAX_REVIEW_LENGTH = 10_000

internal data class DemoReviewState(
    val scope: String? = null,
    val own: MovieReview? = null,
    val reactions: Map<Long, Boolean> = emptyMap(),
)

internal class MovieReviewsViewModel(
    private val movieId: Long,
    private val repository: MovieReviewsRepository,
) : ViewModel() {
    private val mutable = MutableStateFlow(MovieReviewsState())
    private val demo = MutableStateFlow(DemoReviewState())
    val state = mutable.asStateFlow()
    val demoState = demo.asStateFlow()
    val allowsDemoEditing = repository.canPublishDemoDrafts
    private var request: Job? = null

    fun ensureLoaded() {
        if (mutable.value.page == 0 && !mutable.value.loading && !mutable.value.failed) loadNext()
    }

    fun sort(sort: ReviewSort) {
        if (sort == mutable.value.sort) return
        request?.cancel()
        mutable.value = MovieReviewsState(sort = sort)
        loadNext()
    }

    fun loadNext() {
        val previous = mutable.value
        if (previous.loading || (previous.page > 0 && !previous.hasMore)) return
        mutable.value = previous.copy(loading = true, failed = false)
        request =
            viewModelScope.launch {
                val response = repository.load(movieId, previous.sort, previous.page + 1)
                ensureActive()
                mutable.value =
                    when (response) {
                        is AppResult.Success ->
                            previous.copy(
                                items = (previous.items + response.value.reviews).distinctBy(MovieReview::id),
                                page = previous.page + 1,
                                hasMore = response.value.hasMore,
                                failed = false,
                            )
                        is AppResult.Failure -> previous.copy(failed = true)
                    }
            }
    }

    fun bindDemoAccount(scope: String?) {
        demo.update { if (it.scope == scope) it else DemoReviewState(scope) }
    }

    fun publish(
        account: SessionState.Authenticated,
        draft: ReviewDraft,
    ) {
        if (!allowsDemoEditing || !draft.valid) return
        demo.update { current ->
            if (current.scope != account.accountScope) return@update current
            val previous = current.own
            current.copy(
                own =
                    MovieReview(
                        Long.MAX_VALUE,
                        account.username,
                        previous?.createdAt ?: Instant.now(),
                        edited = previous != null,
                        draft.verdict,
                        draft.title.trim().ifEmpty { null },
                        draft.body.trim(),
                        0,
                        0,
                    ),
            )
        }
    }

    fun removeOwn(scope: String) {
        if (allowsDemoEditing) demo.update { if (it.scope == scope) it.copy(own = null) else it }
    }

    fun react(
        scope: String,
        reviewId: Long,
        helpful: Boolean,
    ) {
        if (!allowsDemoEditing) return
        demo.update { current ->
            if (current.scope != scope) return@update current
            val reactions = current.reactions
            current.copy(reactions = if (reactions[reviewId] == helpful) reactions - reviewId else reactions + (reviewId to helpful))
        }
    }
}
