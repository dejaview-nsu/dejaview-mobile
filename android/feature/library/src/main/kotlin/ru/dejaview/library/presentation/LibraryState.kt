package ru.dejaview.library.presentation

import ru.dejaview.contracts.AppError
import ru.dejaview.library.domain.LibrarySort
import ru.dejaview.library.domain.ListedMovie
import ru.dejaview.model.MovieList

internal data class LibraryState(
    val list: MovieList,
    val sort: LibrarySort = LibrarySort.NEWEST,
    val movies: List<ListedMovie> = emptyList(),
    val totals: Map<MovieList, Long> = emptyMap(),
    val nextPage: Int? = 1,
    val loading: Boolean = true,
    val error: AppError? = null,
)
