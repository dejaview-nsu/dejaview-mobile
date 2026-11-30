package ru.dejaview.search.presentation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import ru.dejaview.core.ui.components.FeedbackKind
import ru.dejaview.core.ui.components.MovieCard
import ru.dejaview.core.ui.components.ScreenHeader
import ru.dejaview.core.ui.components.SearchLoadingScreen
import ru.dejaview.core.ui.components.SearchStatusPage
import ru.dejaview.core.ui.theme.DejaViewColors
import ru.dejaview.core.ui.theme.DejaViewShapes
import ru.dejaview.core.ui.theme.DejaViewSpacing
import ru.dejaview.core.ui.theme.DejaViewType
import ru.dejaview.feature.search.R
import ru.dejaview.model.MovieId
import ru.dejaview.model.SearchCompletion
import ru.dejaview.model.SearchMode
import ru.dejaview.core.ui.R as CoreR

@Composable
fun SearchResultsScreen(
    completion: SearchCompletion?,
    restoring: Boolean,
    onReturn: () -> Unit,
    onMovie: (MovieId) -> Unit,
    onChooseMode: () -> Unit,
    onSearchMode: (SearchMode) -> Unit,
    movieActions: (@Composable (MovieId) -> Unit)? = null,
) {
    if (restoring) {
        SearchLoadingScreen(onCancel = onReturn)
        return
    }
    if (completion == null) {
        SearchStatusPage(
            FeedbackKind.Error,
            stringResource(R.string.search_results_header),
            onPrimary = onReturn,
            onSecondary = onChooseMode,
            title = stringResource(R.string.search_result_unavailable),
            message = stringResource(R.string.search_repeat_message),
            primary = stringResource(R.string.search_return),
        )
        return
    }
    if (completion.results.isEmpty()) {
        EmptySearchResults(completion, onReturn, onChooseMode, onSearchMode)
        return
    }
    Column(Modifier.fillMaxSize()) {
        MatchedResultsHeader(completion, onReturn)
        if (completion.mode == SearchMode.TEXT) QuerySummary(completion.inputSummary, onReturn)
        LazyColumn(
            Modifier.weight(1f).padding(top = DejaViewSpacing.large),
            verticalArrangement = Arrangement.spacedBy(DejaViewSpacing.small),
        ) {
            itemsIndexed(completion.results) { index, movie ->
                if (completion.mode == SearchMode.TEXT && index > 0) {
                    TextResultRow(index + 1, movie, onClick = { onMovie(movie.movieId) })
                } else {
                    val url = movie.posterUrl.httpsPoster()
                    val poster: (@Composable () -> Unit)? = if (url == null) null else ({ ResultPoster(url) })
                    MovieCard(
                        movie,
                        highlighted = index == 0,
                        onClick = { onMovie(movie.movieId) },
                        overviewMaxLines = if (completion.mode == SearchMode.TEXT) 2 else 3,
                        poster = poster,
                    )
                    movieActions?.invoke(movie.movieId)
                }
            }
        }
        HorizontalDivider(color = DejaViewColors.border)
        TextButton(onClick = onReturn, modifier = Modifier.fillMaxWidth().heightIn(min = 64.dp)) {
            Text(stringResource(R.string.search_refine_description), style = DejaViewType.bodySmallMedium)
        }
    }
}

@Composable
private fun MatchedResultsHeader(
    completion: SearchCompletion,
    onReturn: () -> Unit,
) {
    if (completion.mode == SearchMode.TEXT) {
        val count = completion.results.size
        ScreenHeader(pluralStringResource(R.plurals.search_match_count, count, count), onReturn)
    } else {
        ScreenHeader(stringResource(R.string.search_movie_found), onReturn, close = true)
    }
}

@Composable
internal fun QuerySummary(
    query: String,
    onEdit: () -> Unit,
) {
    Surface(onClick = onEdit, shape = DejaViewShapes.field, color = DejaViewColors.surface, modifier = Modifier.fillMaxWidth()) {
        Row(
            Modifier.heightIn(min = 44.dp).padding(horizontal = 14.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(painterResource(CoreR.drawable.dv_search_text), null, tint = DejaViewColors.mutedText)
            Text(query, Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis, style = DejaViewType.bodySmall)
            Icon(painterResource(R.drawable.search_edit), stringResource(R.string.search_edit_query), tint = DejaViewColors.accent)
        }
    }
}
