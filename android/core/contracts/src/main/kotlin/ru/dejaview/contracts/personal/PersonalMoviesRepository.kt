package ru.dejaview.contracts.personal

import kotlinx.coroutines.flow.Flow
import ru.dejaview.contracts.AppError
import ru.dejaview.contracts.AppResult
import ru.dejaview.model.MovieList

sealed interface PersonalMovieState {
    data object Unknown : PersonalMovieState

    data object Loading : PersonalMovieState

    data class Ready(
        val inWatchlist: Boolean,
        val isWatched: Boolean,
        val myRating: Int?,
    ) : PersonalMovieState

    data class Error(
        val cause: AppError,
        val previous: Ready?,
    ) : PersonalMovieState
}

interface PersonalMoviesRepository {
    fun observe(movieId: Long): Flow<PersonalMovieState>

    /** Observe for the initial summary load and after a confirmed rating write for this movie. */
    fun ratingRevision(movieId: Long): Flow<Long>

    suspend fun refresh(movieId: Long): AppResult<Unit>

    suspend fun setMembership(
        movieId: Long,
        list: MovieList,
        present: Boolean,
    ): AppResult<Unit>

    suspend fun setRating(
        movieId: Long,
        rating: Int?,
    ): AppResult<Unit>
}
