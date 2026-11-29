package ru.dejaview.testing

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.update
import ru.dejaview.contracts.AppError
import ru.dejaview.contracts.AppResult
import ru.dejaview.contracts.personal.PersonalMovieState
import ru.dejaview.contracts.personal.PersonalMoviesRepository
import ru.dejaview.contracts.session.SessionReader
import ru.dejaview.contracts.session.SessionState
import ru.dejaview.model.MovieList

class FakePersonalMoviesRepository(
    private val sessions: SessionReader,
) : PersonalMoviesRepository {
    private data class Snapshot(
        val scope: String,
        val movies: Map<Long, PersonalMovieState.Ready>,
        val ratingRevisions: Map<Long, Long>,
    )

    private val snapshot = MutableStateFlow<Snapshot?>(null)

    override fun observe(movieId: Long) =
        combine(sessions.state, snapshot) { session, current ->
            val scope = (session as? SessionState.Authenticated)?.accountScope
            current?.takeIf { it.scope == scope }?.movies?.get(movieId) ?: PersonalMovieState.Unknown
        }.distinctUntilChanged()

    override suspend fun refresh(movieId: Long) = change(movieId) { it }

    override fun ratingRevision(movieId: Long) =
        combine(sessions.state, snapshot) { session, current ->
            val scope = (session as? SessionState.Authenticated)?.accountScope
            current?.takeIf { it.scope == scope }?.ratingRevisions?.get(movieId) ?: 0L
        }.distinctUntilChanged()

    override suspend fun setMembership(
        movieId: Long,
        list: MovieList,
        present: Boolean,
    ) = change(movieId) {
        when (list) {
            MovieList.WATCHLIST -> it.copy(inWatchlist = present)
            MovieList.WATCHED -> it.copy(isWatched = present)
        }
    }

    override suspend fun setRating(
        movieId: Long,
        rating: Int?,
    ): AppResult<Unit> {
        if (rating != null && rating !in 1..10) return AppResult.Failure(AppError.Validation("rating"))
        return change(movieId, ratingChanged = true) { it.copy(myRating = rating) }
    }

    private fun change(
        movieId: Long,
        ratingChanged: Boolean = false,
        transform: (PersonalMovieState.Ready) -> PersonalMovieState.Ready,
    ): AppResult<Unit> {
        val scope = (sessions.state.value as? SessionState.Authenticated)?.accountScope
        if (scope == null) return AppResult.Failure(AppError.Unauthenticated())
        snapshot.update { current ->
            if ((sessions.state.value as? SessionState.Authenticated)?.accountScope != scope) {
                return AppResult.Failure(AppError.Unauthenticated())
            }
            val account = current?.takeIf { it.scope == scope }
            val movies = account?.movies.orEmpty()
            val revisions = account?.ratingRevisions.orEmpty()
            val previous = movies[movieId] ?: PersonalMovieState.Ready(false, false, null)
            Snapshot(
                scope,
                movies + (movieId to transform(previous)),
                if (ratingChanged) revisions + (movieId to ((revisions[movieId] ?: 0L) + 1)) else revisions,
            )
        }
        return AppResult.Success(Unit)
    }
}
