package ru.dejaview.library.presentation

import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.withContext
import ru.dejaview.contracts.AppError
import ru.dejaview.contracts.AppResult
import ru.dejaview.library.data.TEST_SCOPE
import ru.dejaview.library.domain.LibraryData
import ru.dejaview.library.domain.LibraryPage
import ru.dejaview.library.domain.LibraryRevision
import ru.dejaview.library.domain.LibrarySort
import ru.dejaview.library.domain.ListedMovie
import ru.dejaview.model.MovieList
import ru.dejaview.model.MovieSummary

internal class FakeLibraryPager(
    private val late: CompletableDeferred<Unit>? = null,
) : LibraryData {
    override val revisions = MutableStateFlow(LibraryRevision(TEST_SCOPE, emptyMap()))
    val requests = mutableListOf<Pair<MovieList, Int>>()

    override suspend fun page(
        list: MovieList,
        sort: LibrarySort,
        page: Int,
    ): AppResult<LibraryPage> {
        requests += list to page
        if (late != null && sort == LibrarySort.NEWEST) withContext(NonCancellable) { late.await() }
        if (page == 2 && requests.count { it == (list to 2) } == 1) return AppResult.Failure(AppError.Timeout())
        val ids =
            when {
                list == MovieList.WATCHED -> 1L..1L
                page == 1 -> 1L..24L
                else -> 25L..25L
            }
        val entries = ids.map { ListedMovie(MovieSummary(it, "Film $it"), null, null) }
        return AppResult.Success(LibraryPage(entries, if (list == MovieList.WATCHED) 1 else 25))
    }
}
