package ru.dejaview.profile

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import ru.dejaview.contracts.AppResult

internal data class ProfileFilmsState(
    val sort: ProfileSort = ProfileSort.NEWEST,
    val films: List<ProfileFilm> = emptyList(),
    val total: Long? = null,
    val page: Int? = 1,
    val busy: Boolean = false,
    val failed: Boolean = false,
)

internal class ProfileFilmsViewModel(
    private val data: ProfileData,
    private val collection: ProfileCollection,
    private val scope: String,
) : ViewModel() {
    private val mutable = MutableStateFlow(ProfileFilmsState())
    val state = mutable.asStateFlow()
    private var request: Job? = null

    init {
        loadNext()
    }

    fun sort(sort: ProfileSort) {
        if (mutable.value.sort == sort) return
        request?.cancel()
        mutable.value = ProfileFilmsState(sort)
        loadNext()
    }

    fun loadNext() {
        val current = mutable.value
        val page = current.page ?: return
        if (current.busy) return
        mutable.value = current.copy(busy = true, failed = false)
        request =
            viewModelScope.launch {
                val response = data.films(scope, collection, current.sort, page)
                ensureActive()
                mutable.value =
                    when (response) {
                        is AppResult.Success -> {
                            val result = response.value
                            current.copy(
                                films = (current.films + result.films).distinctBy { it.movie.movieId },
                                total = result.total,
                                page = if (result.hasNext(page)) page + 1 else null,
                            )
                        }
                        is AppResult.Failure -> current.copy(failed = true)
                    }
            }
    }
}
