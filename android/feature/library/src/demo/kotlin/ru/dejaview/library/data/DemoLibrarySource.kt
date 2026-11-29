package ru.dejaview.library.data

import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import ru.dejaview.contracts.AppError
import ru.dejaview.contracts.AppResult
import ru.dejaview.contracts.personal.PersonalMovieState
import ru.dejaview.contracts.session.SessionReader
import ru.dejaview.library.domain.LibraryPage
import ru.dejaview.library.domain.LibrarySort
import ru.dejaview.library.domain.PAGE_SIZE
import ru.dejaview.library.domain.accountScope
import ru.dejaview.model.MovieList
import javax.inject.Inject
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
internal interface DemoLibraryModule {
    @Binds fun bind(source: DemoLibrarySource): LibrarySource
}

@Singleton
internal class DemoLibrarySource
    @Inject
    constructor(
        private val sessions: SessionReader,
    ) : LibrarySource {
        private var active: String? = null
        private var lists = emptyMap<MovieList, MutableSet<Long>>()
        private val ratings = mutableMapOf<Long, Int>()

        @Synchronized
        override fun sessionChanged(scope: String?) {
            if (active == scope || sessions.state.value.accountScope != scope) return
            active = scope
            ratings.clear()
            if (scope != null) ratings[2L] = 8
            lists =
                if (scope == null) {
                    emptyMap()
                } else {
                    mapOf(
                        MovieList.WATCHLIST to (1L..25L).toMutableSet(),
                        MovieList.WATCHED to mutableSetOf(2L),
                    )
                }
        }

        override suspend fun page(
            scope: String,
            list: MovieList,
            sort: LibrarySort,
            page: Int,
        ) = inAccount(scope) {
            val movies = sortDemoMovies(lists.getValue(list).reversed().map { demoMovie(it, ratings[it]) }, sort)
            val offset = ((page - 1L) * PAGE_SIZE).coerceAtMost(movies.size.toLong()).toInt()
            LibraryPage(movies.drop(offset).take(PAGE_SIZE), movies.size.toLong())
        }

        override suspend fun state(
            scope: String,
            movieId: Long,
        ) = inAccount(scope) {
            PersonalMovieState.Ready(
                movieId in lists.getValue(MovieList.WATCHLIST),
                movieId in lists.getValue(MovieList.WATCHED),
                ratings[movieId],
            )
        }

        override suspend fun setMembership(
            scope: String,
            movieId: Long,
            list: MovieList,
            present: Boolean,
        ) = inAccount(scope) {
            val current = lists.getValue(list)
            if (present) current.add(movieId) else current.remove(movieId)
            Unit
        }

        override suspend fun setRating(
            scope: String,
            movieId: Long,
            rating: Int?,
        ) = inAccount(scope) {
            if (rating == null) ratings.remove(movieId) else ratings[movieId] = rating
            Unit
        }

        @Synchronized
        private fun <T> inAccount(
            scope: String,
            block: () -> T,
        ): AppResult<T> {
            if (sessions.state.value.accountScope != scope) return AppResult.Failure(AppError.Unauthenticated())
            sessionChanged(scope)
            if (active != scope) return AppResult.Failure(AppError.Unauthenticated())
            return AppResult.Success(block())
        }
    }
