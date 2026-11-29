package ru.dejaview.library.data

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import ru.dejaview.contracts.AppError
import ru.dejaview.contracts.AppResult
import ru.dejaview.contracts.personal.PersonalMovieState
import ru.dejaview.contracts.personal.PersonalMoviesRepository
import ru.dejaview.contracts.session.SessionReader
import ru.dejaview.library.domain.LibraryData
import ru.dejaview.library.domain.LibraryPage
import ru.dejaview.library.domain.LibrarySort
import ru.dejaview.library.domain.LibraryWriter
import ru.dejaview.model.MovieList
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
internal class LibraryRepository
    @Inject
    constructor(
        private val source: LibrarySource,
        sessions: SessionReader,
    ) : LibraryData,
        LibraryWriter,
        PersonalMoviesRepository {
        private val cache = PersonalLibraryCache(sessions)
        private val edits = Mutex()
        override val revisions = cache.revisions

        suspend fun clearOnSessionChange() = cache.clearOnSessionChange(source::sessionChanged)

        override fun observe(movieId: Long) = cache.observe(movieId)

        override fun ratingRevision(movieId: Long) = cache.ratingRevision(movieId)

        override suspend fun page(
            list: MovieList,
            sort: LibrarySort,
            page: Int,
        ): AppResult<LibraryPage> {
            val scope = cache.activeScope() ?: return unauthenticated
            if (page < 1) return AppResult.Failure(AppError.Validation("page"))
            val response = source.page(scope, list, sort, page)
            return if (cache.activeScope() == scope) response else unauthenticated
        }

        override suspend fun refresh(movieId: Long): AppResult<Unit> =
            updatePersonal { scope ->
                val cold = cache.ready(scope, movieId) == null
                if (cold) cache.put(scope, movieId, PersonalMovieState.Loading)
                try {
                    readPersonal(scope, movieId).toUnit()
                } catch (cancel: CancellationException) {
                    if (cold) cache.put(scope, movieId, PersonalMovieState.Unknown)
                    throw cancel
                }
            }

        override suspend fun setMembership(
            movieId: Long,
            list: MovieList,
            present: Boolean,
        ): AppResult<Unit> = change(cache.activeScope(), movieId, list, present).toUnit()

        override suspend fun change(
            scope: String?,
            movieId: Long,
            list: MovieList,
            present: Boolean,
        ): AppResult<Boolean> =
            updatePersonal(scope) { account ->
                val previous =
                    cache.ready(account, movieId) ?: when (val response = readPersonal(account, movieId)) {
                        is AppResult.Success -> response.value
                        is AppResult.Failure -> return@updatePersonal response
                    }
                if (cache.activeScope() != account) return@updatePersonal unauthenticated
                val result = source.setMembership(account, movieId, list, present)
                if (cache.activeScope() != account) return@updatePersonal unauthenticated
                if (result is AppResult.Failure) return@updatePersonal result
                val (old, changed) =
                    when (list) {
                        MovieList.WATCHLIST -> previous.inWatchlist to previous.copy(inWatchlist = present)
                        MovieList.WATCHED -> previous.isWatched to previous.copy(isWatched = present)
                    }
                cache.put(account, movieId, changed, list)
                AppResult.Success(old)
            }

        override suspend fun setRating(
            movieId: Long,
            rating: Int?,
        ) = rate(cache.activeScope(), movieId, rating)

        override suspend fun rate(
            scope: String?,
            movieId: Long,
            rating: Int?,
        ): AppResult<Unit> {
            if (rating != null && rating !in 1..10) return AppResult.Failure(AppError.Validation("rating"))
            return updatePersonal(scope) { account ->
                val previous =
                    cache.ready(account, movieId) ?: when (val response = readPersonal(account, movieId)) {
                        is AppResult.Success -> response.value
                        is AppResult.Failure -> return@updatePersonal response
                    }
                if (cache.activeScope() != account) return@updatePersonal unauthenticated
                val result = source.setRating(account, movieId, rating)
                if (cache.activeScope() != account) return@updatePersonal unauthenticated
                if (result is AppResult.Success) {
                    cache.put(account, movieId, previous.copy(myRating = rating), ratingChanged = true)
                }
                result
            }
        }

        private suspend fun <T> updatePersonal(
            expected: String? = cache.activeScope(),
            action: suspend (String) -> AppResult<T>,
        ): AppResult<T> {
            val scope = expected ?: return unauthenticated
            return edits.withLock { if (scope == cache.activeScope()) action(scope) else unauthenticated }
        }

        private suspend fun readPersonal(
            scope: String,
            movieId: Long,
        ): AppResult<PersonalMovieState.Ready> {
            val response = source.state(scope, movieId)
            if (cache.activeScope() != scope) return unauthenticated
            val state =
                when (response) {
                    is AppResult.Success -> response.value
                    is AppResult.Failure -> PersonalMovieState.Error(response.error, cache.ready(scope, movieId))
                }
            cache.put(scope, movieId, state)
            return response
        }
    }
