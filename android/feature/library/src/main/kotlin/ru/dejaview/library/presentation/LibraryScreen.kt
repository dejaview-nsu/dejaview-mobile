package ru.dejaview.library.presentation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import ru.dejaview.contracts.AppError
import ru.dejaview.core.ui.components.ContentFeedback
import ru.dejaview.core.ui.components.FeedbackKind
import ru.dejaview.core.ui.components.SecondaryButton
import ru.dejaview.core.ui.theme.DejaViewSpacing
import ru.dejaview.core.ui.theme.DejaViewType
import ru.dejaview.feature.library.R
import ru.dejaview.library.domain.LibrarySort
import ru.dejaview.model.MovieList

@Composable
internal fun LibraryScreen(
    state: LibraryState,
    busy: Boolean,
    onSelect: (MovieList) -> Unit,
    onSort: (LibrarySort) -> Unit,
    onNext: () -> Unit,
    onFilm: (Long) -> Unit,
    onRemove: (Long) -> Unit,
    onMarkWatched: (Long) -> Unit,
) {
    Column(Modifier.fillMaxSize()) {
        Text(
            stringResource(R.string.library_title),
            Modifier.padding(top = DejaViewSpacing.large, bottom = DejaViewSpacing.medium),
            style = DejaViewType.headline,
        )
        ListTabs(state.list, state.totals, onSelect)
        if (state.movies.isNotEmpty()) ListSortMenu(state.sort, onSort)
        LazyColumn(
            modifier = Modifier.fillMaxWidth().weight(1f).padding(vertical = DejaViewSpacing.small),
            verticalArrangement = Arrangement.spacedBy(DejaViewSpacing.medium),
        ) {
            items(state.movies, key = { it.movie.movieId }) { entry ->
                val id = entry.movie.movieId
                LibraryRow(
                    entry,
                    enabled = !busy,
                    onFilm = { onFilm(id) },
                    onRemove = { onRemove(id) },
                    onMarkWatched = if (state.list == MovieList.WATCHLIST) ({ onMarkWatched(id) }) else null,
                )
            }
            item {
                ListTail(state, onNext)
            }
        }
    }
}

@Composable
private fun ListTail(
    state: LibraryState,
    onNext: () -> Unit,
) {
    Column(
        Modifier.fillMaxWidth().padding(vertical = DejaViewSpacing.large),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        when {
            state.loading -> CircularProgressIndicator()
            state.error != null -> {
                val feedback = if (state.error is AppError.Offline) FeedbackKind.Offline else FeedbackKind.Error
                ContentFeedback(feedback, message = stringResource(R.string.library_failed))
                SecondaryButton(stringResource(R.string.library_retry), onNext, Modifier.fillMaxWidth())
            }
            state.movies.isEmpty() ->
                ContentFeedback(
                    FeedbackKind.Empty,
                    title = stringResource(R.string.library_empty),
                    message = stringResource(R.string.library_empty_message),
                )
            state.nextPage != null -> SecondaryButton(stringResource(R.string.library_more), onNext, Modifier.fillMaxWidth())
        }
    }
}
