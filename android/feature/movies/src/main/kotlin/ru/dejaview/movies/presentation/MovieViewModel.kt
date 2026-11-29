package ru.dejaview.movies.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import ru.dejaview.contracts.AppError
import ru.dejaview.contracts.AppResult
import ru.dejaview.movies.domain.MovieDetails
import ru.dejaview.movies.domain.MovieDetailsRepository
import ru.dejaview.movies.domain.RatingSummary

internal sealed interface MovieState {
    data object Loading : MovieState

    data class Failed(val error: AppError) : MovieState

    data class Loaded(val movie: MovieDetails, val refreshingRating: Boolean = false) : MovieState
}

internal class MovieViewModel(
    private val movieId: Long,
    private val movies: MovieDetailsRepository,
) : ViewModel() {
    private val mutable = MutableStateFlow<MovieState>(MovieState.Loading)
    val state = mutable.asStateFlow()
    private var loading: Job? = null

    init {
        reload()
    }

    fun retry() {
        if (loading?.isActive != true) reload()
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
