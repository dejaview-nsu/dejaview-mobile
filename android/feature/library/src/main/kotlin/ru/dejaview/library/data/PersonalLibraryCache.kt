package ru.dejaview.library.data

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.update
import ru.dejaview.contracts.personal.PersonalMovieState
import ru.dejaview.contracts.session.SessionReader
import ru.dejaview.library.domain.LibraryRevision
import ru.dejaview.library.domain.accountScope
import ru.dejaview.library.domain.lastReady
import ru.dejaview.model.MovieList

internal class PersonalLibraryCache(
    private val sessions: SessionReader,
) {
    private data class Snapshot(
        val scope: String? = null,
        val movies: Map<Long, PersonalMovieState> = emptyMap(),
        val revisions: Map<MovieList, Long> = emptyMap(),
        val ratingRevisions: Map<Long, Long> = emptyMap(),
    )

    private val cache = MutableStateFlow(Snapshot())

    fun activeScope(): String? = sessions.state.value.accountScope

    fun observe(movieId: Long) =
        combine(sessions.state, cache) { session, snapshot ->
            snapshot.movies[movieId].takeIf { session.accountScope == snapshot.scope } ?: PersonalMovieState.Unknown
        }.distinctUntilChanged()

    val revisions =
        combine(sessions.state, cache) { session, snapshot ->
            val scope = session.accountScope
            LibraryRevision(scope, snapshot.revisions.takeIf { scope == snapshot.scope }.orEmpty())
        }.distinctUntilChanged()

    fun ratingRevision(movieId: Long) =
        combine(sessions.state, cache) { session, snapshot ->
            snapshot.ratingRevisions[movieId].takeIf { session.accountScope == snapshot.scope } ?: 0L
        }.distinctUntilChanged()

    suspend fun clearOnSessionChange(onChange: (String?) -> Unit) {
        sessions.state.collect {
            val scope = activeScope()
            cache.update { if (it.scope == scope) it else Snapshot(scope) }
            onChange(scope)
        }
    }

    fun ready(
        scope: String,
        movieId: Long,
    ): PersonalMovieState.Ready? =
        cache.value
            .takeIf { it.scope == scope }
            ?.movies
            ?.get(movieId)
            .lastReady()

    fun put(
        scope: String,
        movieId: Long,
        state: PersonalMovieState,
        changed: MovieList? = null,
        ratingChanged: Boolean = false,
    ) {
        cache.update { old ->
            if (scope != activeScope()) return
            val current = old.takeIf { it.scope == scope } ?: Snapshot(scope)
            val versions = current.revisions
            val ratings = current.ratingRevisions
            current.copy(
                movies = current.movies + (movieId to state),
                revisions =
                    when {
                        ratingChanged -> MovieList.entries.associateWith { (versions[it] ?: 0L) + 1 }
                        changed != null -> versions + (changed to ((versions[changed] ?: 0L) + 1))
                        else -> versions
                    },
                ratingRevisions = if (ratingChanged) ratings + (movieId to ((ratings[movieId] ?: 0L) + 1)) else ratings,
            )
        }
    }
}
