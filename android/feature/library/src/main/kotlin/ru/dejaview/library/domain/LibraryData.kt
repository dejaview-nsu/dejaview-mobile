package ru.dejaview.library.domain

import kotlinx.coroutines.flow.Flow
import ru.dejaview.contracts.AppResult
import ru.dejaview.model.MovieList
import ru.dejaview.model.MovieSummary

internal const val PAGE_SIZE = 24

internal enum class LibrarySort { NEWEST, OLDEST, TITLE_ASC, TITLE_DESC, BEST, WORST }

internal data class ListedMovie(
    val movie: MovieSummary,
    val averageRating: Double?,
    val userRating: Int?,
)

internal data class LibraryPage(
    val movies: List<ListedMovie>,
    val total: Long,
) {
    fun hasNext(page: Int): Boolean = page < Int.MAX_VALUE && page.toLong() * PAGE_SIZE < total
}

internal data class LibraryRevision(
    val scope: String?,
    val versions: Map<MovieList, Long>,
)

internal interface LibraryData {
    val revisions: Flow<LibraryRevision>

    suspend fun page(
        list: MovieList,
        sort: LibrarySort,
        page: Int,
    ): AppResult<LibraryPage>
}

internal interface LibraryWriter {
    /** Confirms the requested value and returns the previous membership in the same write. */
    suspend fun change(
        scope: String?,
        movieId: Long,
        list: MovieList,
        present: Boolean,
    ): AppResult<Boolean>

    suspend fun rate(
        scope: String?,
        movieId: Long,
        rating: Int?,
    ): AppResult<Unit>
}
