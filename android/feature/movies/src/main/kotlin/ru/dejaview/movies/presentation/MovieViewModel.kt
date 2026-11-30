package ru.dejaview.movies.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import ru.dejaview.contracts.AppError
import ru.dejaview.contracts.AppResult
import ru.dejaview.contracts.personal.PersonalMovieState
import ru.dejaview.contracts.personal.PersonalMoviesRepository
import ru.dejaview.contracts.session.SessionReader
import ru.dejaview.contracts.session.SessionState
import ru.dejaview.model.MovieList
import ru.dejaview.movies.domain.MovieDetails
import ru.dejaview.movies.domain.MovieDetailsRepository
import ru.dejaview.movies.domain.RatingSummary

internal sealed interface MovieState {
    data object Loading : MovieState

    data class Failed(
        val error: AppError,
    ) : MovieState

    data class Loaded(
        val movie: MovieDetails,
        val refreshingRating: Boolean = false,
    ) : MovieState
}

internal data class RatingEdit(
    val scope: String,
    val busy: Boolean = false,
    val error: AppError? = null,
    val membershipError: AppError? = null,
)

internal data class ScopedMovieState(
    val scope: String?,
    val state: PersonalMovieState,
)

@OptIn(ExperimentalCoroutinesApi::class)
internal class MovieViewModel(
    private val movieId: Long,
    private val movies: MovieDetailsRepository,
    private val personal: PersonalMoviesRepository,
    sessions: SessionReader,
) : ViewModel() {
    private val mutable = MutableStateFlow<MovieState>(MovieState.Loading)
    val state = mutable.asStateFlow()
    private var loading: Job? = null
    private var personalRetry: Job? = null
    private val edit = MutableStateFlow<RatingEdit?>(null)
    val ratingEdit = edit.asStateFlow()
    val session = sessions.state
    val personalState =
        session
            .map { it.movieAccountScope }
            .distinctUntilChanged()
            .flatMapLatest { scope ->
                val states =
                    if (scope == null) {
                        flowOf(PersonalMovieState.Unknown)
                    } else {
                        personal.observe(movieId).onStart {
                            emit(PersonalMovieState.Loading)
                            personal.refresh(movieId)
                        }
                    }
                states.map { ScopedMovieState(scope, it) }
            }.stateIn(viewModelScope, SharingStarted.Eagerly, ScopedMovieState(null, PersonalMovieState.Unknown))

    init {
        reload()
    }

    fun retry() {
        if (loading?.isActive != true) reload()
    }

    fun retryPersonal() {
        if (session.value.movieAccountScope == null || personalRetry?.isActive == true) return
        personalRetry = viewModelScope.launch { personal.refresh(movieId) }
    }

    fun setRating(
        rating: Int?,
        markWatched: Boolean = false,
    ) {
        val scope = session.value.movieAccountScope ?: return
        if (edit.value?.let { it.scope == scope && it.busy } == true) return
        edit.value = RatingEdit(scope, busy = true)
        viewModelScope.launch {
            val result = personal.setRating(movieId, rating)
            if (session.value.movieAccountScope != scope) return@launch
            if (result is AppResult.Failure) {
                edit.value = RatingEdit(scope, error = result.error)
                return@launch
            }
            reload()
            val membership = if (markWatched && rating != null) personal.setMembership(movieId, MovieList.WATCHED, true) else null
            if (session.value.movieAccountScope == scope) {
                edit.value = RatingEdit(scope, membershipError = (membership as? AppResult.Failure)?.error)
            }
        }
    }

    private fun reload() {
        loading?.cancel()
        val previous = (mutable.value as? MovieState.Loaded)?.movie
        mutable.value = previous?.let { MovieState.Loaded(it, refreshingRating = true) } ?: MovieState.Loading
        loading =
            viewModelScope.launch {
                val result = movies.load(movieId)
                ensureActive()
                mutable.value =
                    when (result) {
                        is AppResult.Success -> MovieState.Loaded(result.value)
                        is AppResult.Failure ->
                            previous?.let { MovieState.Loaded(it.copy(rating = RatingSummary.Unavailable)) }
                                ?: MovieState.Failed(result.error)
                    }
            }
    }
}

internal val SessionState.movieAccountScope: String?
    get() = (this as? SessionState.Authenticated)?.accountScope
