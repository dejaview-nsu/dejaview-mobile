package ru.dejaview.library.data

import ru.dejaview.contracts.AppResult
import ru.dejaview.contracts.personal.PersonalMovieState
import ru.dejaview.library.domain.LibraryPage
import ru.dejaview.library.domain.LibrarySort
import ru.dejaview.library.domain.ListedMovie
import ru.dejaview.model.MovieList
import ru.dejaview.model.MovieSummary

internal const val TEST_SCOPE = "first-session"

internal class LibraryTestSource : LibrarySource {
    var membership = PersonalMovieState.Ready(false, false, 8)
    var change: suspend (Boolean) -> AppResult<Unit> = { AppResult.Success(Unit) }
    var read: suspend () -> AppResult<PersonalMovieState.Ready> = { AppResult.Success(membership) }
    val mutations = mutableListOf<Pair<MovieList, Boolean>>()
    val scores = mutableListOf<Int?>()
    var rate: suspend (Int?) -> AppResult<Unit> = { AppResult.Success(Unit) }
    private val entry = ListedMovie(MovieSummary(7, "Synthetic film"), 8.2, 8)

    override suspend fun page(
        scope: String,
        list: MovieList,
        sort: LibrarySort,
        page: Int,
    ): AppResult<LibraryPage> {
        val present =
            when (list) {
                MovieList.WATCHLIST -> membership.inWatchlist
                MovieList.WATCHED -> membership.isWatched
            }
        return AppResult.Success(
            if (present) LibraryPage(listOf(entry.copy(userRating = membership.myRating)), 1) else LibraryPage(emptyList(), 0),
        )
    }

    override suspend fun state(
        scope: String,
        movieId: Long,
    ) = read()

    override suspend fun setMembership(
        scope: String,
        movieId: Long,
        list: MovieList,
        present: Boolean,
    ): AppResult<Unit> {
        mutations += list to present
        val result = change(present)
        if (result is AppResult.Success) {
            membership =
                when (list) {
                    MovieList.WATCHLIST -> membership.copy(inWatchlist = present)
                    MovieList.WATCHED -> membership.copy(isWatched = present)
                }
        }
        return result
    }

    override suspend fun setRating(
        scope: String,
        movieId: Long,
        rating: Int?,
    ): AppResult<Unit> {
        scores += rating
        val result = rate(rating)
        if (result is AppResult.Success) membership = membership.copy(myRating = rating)
        return result
    }
}
