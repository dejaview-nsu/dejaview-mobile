package ru.dejaview.library.presentation

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import ru.dejaview.core.ui.components.DejaViewSortMenu
import ru.dejaview.core.ui.theme.DejaViewColors
import ru.dejaview.core.ui.theme.DejaViewShapes
import ru.dejaview.core.ui.theme.DejaViewSpacing
import ru.dejaview.core.ui.theme.DejaViewType
import ru.dejaview.feature.library.R
import ru.dejaview.library.domain.LibrarySort
import ru.dejaview.model.MovieList
import ru.dejaview.core.ui.R as CoreR

@Composable
internal fun ListTabs(
    selected: MovieList,
    totals: Map<MovieList, Long>,
    onSelect: (MovieList) -> Unit,
) {
    Row(
        Modifier
            .fillMaxWidth()
            .background(DejaViewColors.surface, DejaViewShapes.pill)
            .padding(4.dp)
            .selectableGroup(),
        horizontalArrangement = Arrangement.spacedBy(DejaViewSpacing.extraSmall),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        for (list in MovieList.entries) {
            val active = list == selected
            Box(
                Modifier
                    .weight(1f)
                    .clip(DejaViewShapes.pill)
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
    DejaViewSortMenu(sort, LibrarySort.entries, { stringResource(it.label) }, onSort)
}

internal val MovieList.label: Int get() =
    when (this) {
        MovieList.WATCHLIST -> R.string.library_want
        MovieList.WATCHED -> R.string.library_watched
    }

private val LibrarySort.label: Int get() =
    when (this) {
        LibrarySort.NEWEST -> CoreR.string.dv_sort_newest
        LibrarySort.OLDEST -> CoreR.string.dv_sort_oldest
        LibrarySort.TITLE_ASC -> CoreR.string.dv_sort_title_asc
        LibrarySort.TITLE_DESC -> CoreR.string.dv_sort_title_desc
        LibrarySort.BEST -> CoreR.string.dv_sort_best
        LibrarySort.WORST -> CoreR.string.dv_sort_worst
    }
