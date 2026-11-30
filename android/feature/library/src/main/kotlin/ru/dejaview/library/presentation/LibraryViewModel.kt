package ru.dejaview.library.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import ru.dejaview.contracts.AppResult
import ru.dejaview.library.domain.LibraryData
import ru.dejaview.library.domain.LibrarySort
import ru.dejaview.model.MovieList

internal class LibraryViewModel(
    initial: MovieList,
    private val data: LibraryData,
    private val scope: String,
) : ViewModel() {
    private val mutable = MutableStateFlow(LibraryState(initial))
    val state = mutable.asStateFlow()
    private var request: Job? = null
    private var inactiveCount: Job? = null
    private var revision = 0L
    private var active = true

    init {
        viewModelScope.launch {
            var previous: Map<MovieList, Long>? = null
            data.revisions.collect { snapshot ->
                if (snapshot.scope != scope) {
                    active = false
                    previous = null
                    ++revision
                    request?.cancel()
                    inactiveCount?.cancel()
                    mutable.value = LibraryState(initial, loading = false, nextPage = null)
                    return@collect
                }
                active = true
                val list = mutable.value.list
                val versions = snapshot.versions
                val observed = previous
                if (observed == null || (versions[list] ?: 0L) != (observed[list] ?: 0L)) reload(list, mutable.value.sort)
                val other = MovieList.entries.first { it != list }
                if (observed == null || (versions[other] ?: 0L) != (observed[other] ?: 0L)) loadInactiveCount(other)
                previous = versions
            }
        }
    }

    fun select(list: MovieList) {
        if (mutable.value.list != list) reload(list, mutable.value.sort)
    }

    fun sort(sort: LibrarySort) {
        if (mutable.value.sort != sort) reload(mutable.value.list, sort)
    }

    fun loadNext() {
        val current = mutable.value
        if (!current.loading && current.nextPage != null) load(current)
    }

    private fun reload(
        list: MovieList,
        sort: LibrarySort,
    ) = load(LibraryState(list, sort, totals = mutable.value.totals))

    private fun loadInactiveCount(list: MovieList) {
        inactiveCount?.cancel()
        inactiveCount =
            viewModelScope.launch {
                val response = data.page(list, LibrarySort.NEWEST, 1)
                ensureActive()
                if (active && mutable.value.list != list && response is AppResult.Success) {
                    mutable.update { it.copy(totals = it.totals + (list to response.value.total)) }
                }
            }
    }

    private fun load(current: LibraryState) {
        if (!active) return
        val page = current.nextPage ?: return
        request?.cancel()
        val generation = ++revision
        mutable.value = current.copy(loading = true, error = null)
        request =
            viewModelScope.launch {
                val response = data.page(current.list, current.sort, page)
                if (generation != revision) return@launch
                mutable.value =
                    when (response) {
                        is AppResult.Success ->
                            current.copy(
                                movies = (current.movies + response.value.movies).distinctBy { it.movie.movieId },
                                totals = mutable.value.totals + (current.list to response.value.total),
                                nextPage = (page + 1).takeIf { response.value.hasNext(page) },
                                loading = false,
                                error = null,
                            )
                        is AppResult.Failure -> current.copy(totals = mutable.value.totals, loading = false, error = response.error)
                    }
            }
    }
}
