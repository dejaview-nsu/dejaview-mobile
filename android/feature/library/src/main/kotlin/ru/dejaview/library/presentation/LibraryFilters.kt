package ru.dejaview.library.presentation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import ru.dejaview.core.ui.theme.DejaViewSpacing
import ru.dejaview.feature.library.R
import ru.dejaview.library.domain.LibrarySort
import ru.dejaview.model.MovieList

@Composable
internal fun ListTabs(
    selected: MovieList,
    onSelect: (MovieList) -> Unit,
) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(DejaViewSpacing.small)) {
        for (list in MovieList.entries) {
            FilterChip(
                selected = selected == list,
                onClick = { onSelect(list) },
                label = { Text(stringResource(list.label)) },
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
internal fun ListSortMenu(
    sort: LibrarySort,
    onSort: (LibrarySort) -> Unit,
) {
    var expanded by rememberSaveable { mutableStateOf(false) }
    Box {
        TextButton(onClick = { expanded = true }) {
            Text(stringResource(R.string.library_sort_current, stringResource(sort.label)))
        }
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            for (option in LibrarySort.entries) {
                DropdownMenuItem(
                    text = { Text(stringResource(option.label)) },
                    onClick = {
                        expanded = false
                        onSort(option)
                    },
                )
            }
        }
    }
}

internal val MovieList.label: Int get() =
    when (this) {
        MovieList.WATCHLIST -> R.string.library_want
        MovieList.WATCHED -> R.string.library_watched
    }

private val LibrarySort.label: Int get() =
    when (this) {
        LibrarySort.NEWEST -> R.string.library_newest
        LibrarySort.OLDEST -> R.string.library_oldest
        LibrarySort.TITLE_ASC -> R.string.library_title_asc
        LibrarySort.TITLE_DESC -> R.string.library_title_desc
        LibrarySort.BEST -> R.string.library_best
        LibrarySort.WORST -> R.string.library_worst
    }
