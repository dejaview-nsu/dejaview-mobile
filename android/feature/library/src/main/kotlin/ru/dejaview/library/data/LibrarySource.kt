package ru.dejaview.library.data

import ru.dejaview.contracts.AppResult
import ru.dejaview.contracts.personal.PersonalMovieState
import ru.dejaview.library.domain.LibraryPage
import ru.dejaview.library.domain.LibrarySort
import ru.dejaview.model.MovieList

internal interface LibrarySource {
    suspend fun page(
        scope: String,
        list: MovieList,
        sort: LibrarySort,
        page: Int,
    ): AppResult<LibraryPage>

    suspend fun state(
        scope: String,
        movieId: Long,
    ): AppResult<PersonalMovieState.Ready>

    suspend fun setMembership(
        scope: String,
        movieId: Long,
        list: MovieList,
        present: Boolean,
    ): AppResult<Unit>

    suspend fun setRating(
        scope: String,
        movieId: Long,
        rating: Int?,
    ): AppResult<Unit>

    fun sessionChanged(scope: String?) = Unit
}
