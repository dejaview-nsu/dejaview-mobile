package ru.dejaview.library.presentation

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import ru.dejaview.core.ui.components.DejaViewSheet
import ru.dejaview.core.ui.theme.DejaViewColors
import ru.dejaview.core.ui.theme.DejaViewShapes
import ru.dejaview.core.ui.theme.DejaViewSpacing
import ru.dejaview.core.ui.theme.DejaViewType
import ru.dejaview.feature.library.R
import ru.dejaview.library.domain.LibrarySort
import ru.dejaview.model.MovieList

@Composable
internal fun ListTabs(
    selected: MovieList,
    totals: Map<MovieList, Long>,
    onSelect: (MovieList) -> Unit,
) {
    Row(
        Modifier.fillMaxWidth().background(DejaViewColors.surface, DejaViewShapes.pill).padding(4.dp).selectableGroup(),
        horizontalArrangement = Arrangement.spacedBy(DejaViewSpacing.extraSmall),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        for (list in MovieList.entries) {
            val active = list == selected
            Box(
                Modifier.weight(1f).clip(DejaViewShapes.pill)
                    .then(if (active) Modifier.background(DejaViewColors.accent) else Modifier)
                    .selectable(active, role = Role.Tab, onClick = { onSelect(list) })
                    .padding(horizontal = 8.dp, vertical = 11.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    totals[list]?.let { stringResource(R.string.library_tab_count, stringResource(list.label), it) }
                        ?: stringResource(list.label),
                    color = if (active) DejaViewColors.onAccent else DejaViewColors.secondaryText,
                    textAlign = TextAlign.Center,
                    style = DejaViewType.bodySmallMedium,
                )
            }
        }
    }
}

@Composable
internal fun ListSortMenu(
    sort: LibrarySort,
    onSort: (LibrarySort) -> Unit,
) {
    var expanded by rememberSaveable { mutableStateOf(false) }
    Row(
        Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(
            stringResource(sort.label),
            Modifier.weight(1f),
            color = DejaViewColors.mutedText,
            style = DejaViewType.bodySmall,
        )
        TextButton(onClick = { expanded = true }) {
            Text(stringResource(R.string.library_sort), textAlign = TextAlign.End, style = DejaViewType.bodySmallMedium)
        }
    }
    if (expanded) {
        DejaViewSheet(onClose = { expanded = false }) {
            Text(stringResource(R.string.library_sort_title), style = DejaViewType.subheading)
            for (option in LibrarySort.entries) {
                if (option != LibrarySort.entries.first()) HorizontalDivider(color = DejaViewColors.elevated)
                Row(
                    Modifier.fillMaxWidth().heightIn(min = 56.dp)
                        .selectable(sort == option, role = Role.RadioButton, onClick = {
                            expanded = false
                            onSort(option)
                        }).padding(vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    RadioButton(
                        selected = sort == option,
                        onClick = null,
                        colors = RadioButtonDefaults.colors(unselectedColor = DejaViewColors.strongBorder),
                    )
                    Text(stringResource(option.label), style = DejaViewType.body)
                }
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
