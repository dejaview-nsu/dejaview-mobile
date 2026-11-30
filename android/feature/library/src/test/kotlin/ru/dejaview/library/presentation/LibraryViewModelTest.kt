package ru.dejaview.library.presentation

import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import ru.dejaview.contracts.AppError
import ru.dejaview.library.data.TEST_SCOPE
import ru.dejaview.library.domain.LibraryRevision
import ru.dejaview.library.domain.LibrarySort
import ru.dejaview.library.domain.ListedMovie
import ru.dejaview.model.MovieList

@OptIn(ExperimentalCoroutinesApi::class)
class LibraryViewModelTest {
    private val dispatcher = StandardTestDispatcher()

    @Before fun main() = Dispatchers.setMain(dispatcher)

    @After fun reset() = Dispatchers.resetMain()

    @Test
    fun retriesTheSamePageAndReloadsAfterMembershipChanges() =
        runTest {
            val source = FakeLibraryPager()
            val vm = LibraryViewModel(MovieList.WATCHLIST, source, TEST_SCOPE)
            runCurrent()
            assertEquals(24, vm.state.value.movies.size)
            assertEquals(mapOf(MovieList.WATCHLIST to 25L, MovieList.WATCHED to 1L), vm.state.value.totals)
            vm.loadNext()
            runCurrent()
            assertEquals(AppError.Timeout(), vm.state.value.error)
            assertEquals(24, vm.state.value.movies.size)
            vm.loadNext()
            vm.loadNext()
            runCurrent()
            assertEquals(listOf(1, 2, 2), source.requests.filter { it.first == MovieList.WATCHLIST }.map { it.second })
            assertEquals(25, vm.state.value.movies.size)
            assertNull(vm.state.value.nextPage)
            vm.loadNext()
            vm.select(MovieList.WATCHLIST)
            vm.sort(LibrarySort.NEWEST)
            runCurrent()
            assertEquals(listOf(1, 2, 2), source.requests.filter { it.first == MovieList.WATCHLIST }.map { it.second })
            source.revisions.value = LibraryRevision(TEST_SCOPE, mapOf(MovieList.WATCHED to 1))
            runCurrent()
            assertEquals(listOf(1, 2, 2), source.requests.filter { it.first == MovieList.WATCHLIST }.map { it.second })
            assertEquals(listOf(1, 1), source.requests.filter { it.first == MovieList.WATCHED }.map { it.second })
            source.revisions.value = LibraryRevision(TEST_SCOPE, mapOf(MovieList.WATCHLIST to 1, MovieList.WATCHED to 1))
            runCurrent()
            assertEquals(listOf(1, 2, 2, 1), source.requests.filter { it.first == MovieList.WATCHLIST }.map { it.second })
            source.revisions.value = LibraryRevision(null, emptyMap())
            runCurrent()
            assertEquals(emptyList<ListedMovie>(), vm.state.value.movies)
            assertEquals(emptyMap<MovieList, Long>(), vm.state.value.totals)
            assertFalse(vm.state.value.loading)
        }

    @Test
    fun lateResponseFromAnOldSortCannotReplaceTheNewSelection() =
        runTest {
            val late = CompletableDeferred<Unit>()
            val source = FakeLibraryPager(late)
            val vm = LibraryViewModel(MovieList.WATCHLIST, source, TEST_SCOPE)
            runCurrent()
            vm.sort(LibrarySort.TITLE_ASC)
            vm.select(MovieList.WATCHED)
            runCurrent()
            late.complete(Unit)
            runCurrent()
            assertEquals(MovieList.WATCHED, vm.state.value.list)
            assertEquals(LibrarySort.TITLE_ASC, vm.state.value.sort)
            assertEquals(
                1L,
                vm.state.value.movies
                    .single()
                    .movie.movieId,
            )
        }
}
