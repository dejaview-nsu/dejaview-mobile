package ru.dejaview.profile

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import ru.dejaview.core.ui.components.DejaViewSortMenu
import ru.dejaview.core.ui.components.ScreenHeader
import ru.dejaview.core.ui.components.SecondaryButton
import ru.dejaview.core.ui.theme.DejaViewColors
import ru.dejaview.core.ui.theme.DejaViewShapes
import ru.dejaview.core.ui.theme.DejaViewType
import ru.dejaview.feature.profile.R
import ru.dejaview.core.ui.R as CoreR

@Composable
internal fun ProfileFilmsScreen(
    ratings: Boolean,
    state: ProfileFilmsState,
    details: ProfileDetails?,
    onSort: (ProfileSort) -> Unit,
    onMore: () -> Unit,
    onFilm: (Long) -> Unit,
    onBack: () -> Unit,
) {
    val title = stringResource(if (ratings) R.string.profile_my_ratings else R.string.profile_my_reviews)
    Column {
        ScreenHeader(if (state.total == null) title else stringResource(R.string.profile_collection_count, title, state.total), onBack)
        if (ratings && details != null && details.ratingsCount > 0) {
            Surface(Modifier.fillMaxWidth(), shape = DejaViewShapes.card, color = DejaViewColors.surface) {
                Row(
                    Modifier.padding(16.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        stringResource(R.string.profile_average, details.averageRating),
                        color = DejaViewColors.accent,
                        style = DejaViewType.headline,
                    )
                    Text(
                        stringResource(R.string.profile_average_label, details.ratingsCount),
                        Modifier.weight(1f),
                        color = DejaViewColors.secondaryText,
                        style = DejaViewType.bodySmall,
                    )
                }
            }
        }
        if (ratings && state.films.isNotEmpty()) {
            DejaViewSortMenu(state.sort, ProfileSort.entries, { stringResource(it.label) }, onSort)
        }
        LazyColumn(verticalArrangement = Arrangement.spacedBy(if (ratings) 0.dp else 12.dp)) {
            items(state.films, key = { it.movie.movieId }) { film -> ProfileFilmRow(film) { onFilm(film.movie.movieId) } }
            item {
                when {
                    state.busy -> CircularProgressIndicator(Modifier.padding(16.dp))
                    state.failed -> SecondaryButton(stringResource(R.string.profile_collection_retry), onMore, Modifier.fillMaxWidth())
                    state.films.isEmpty() -> Text(stringResource(R.string.profile_collection_empty), Modifier.padding(vertical = 16.dp))
                    state.page != null -> SecondaryButton(stringResource(R.string.profile_collection_more), onMore, Modifier.fillMaxWidth())
                }
            }
        }
    }
}

private val ProfileSort.label: Int get() =
    when (this) {
        ProfileSort.NEWEST -> CoreR.string.dv_sort_newest
        ProfileSort.OLDEST -> CoreR.string.dv_sort_oldest
        ProfileSort.TITLE_ASC -> CoreR.string.dv_sort_title_asc
        ProfileSort.TITLE_DESC -> CoreR.string.dv_sort_title_desc
        ProfileSort.BEST -> CoreR.string.dv_sort_best
        ProfileSort.WORST -> CoreR.string.dv_sort_worst
    }
