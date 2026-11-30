package ru.dejaview.movies.presentation

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import ru.dejaview.core.ui.theme.DejaViewColors
import ru.dejaview.core.ui.theme.DejaViewType
import ru.dejaview.feature.movies.R
import ru.dejaview.movies.domain.MovieReview
import ru.dejaview.movies.domain.ReviewSort

@Composable
internal fun MovieReviewPreview(
    state: MovieReviewsState,
    own: MovieReview?,
    onWrite: () -> Unit,
    onOpen: () -> Unit,
    onRetry: () -> Unit,
    reaction: (Long) -> Boolean?,
    onReact: ((Long, Boolean) -> Unit)?,
) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            SectionHeading(stringResource(R.string.movie_reviews_title))
            TextButton(onClick = onWrite) {
                Icon(painterResource(R.drawable.movie_edit), null, Modifier.padding(end = 8.dp))
                Text(stringResource(R.string.movie_review_write), color = DejaViewColors.text, style = DejaViewType.bodyMedium)
            }
        }
        val preview = state.items.firstOrNull()
        if (preview == null) {
            ReviewPageFeedback(state, onRetry)
        } else {
            MovieReviewCard(
                preview,
                lines = 3,
                reaction = reaction(preview.id),
                onReact = onReact?.let { reviewAction -> { value -> reviewAction(preview.id, value) } },
            )
        }
        if (preview != null || own != null || state.hasMore) {
            TextButton(onClick = onOpen, modifier = Modifier.align(Alignment.CenterHorizontally)) {
                Text(stringResource(R.string.movie_review_all), style = DejaViewType.label)
            }
        }
    }
}

@Composable
internal fun MovieReviewsScreen(
    title: String,
    state: MovieReviewsState,
    demo: DemoReviewState,
    ownActions: OwnReviewActions,
    model: MovieReviewsViewModel,
    onBack: () -> Unit,
    onReact: ((Long, Boolean) -> Unit)?,
) {
    BackHandler(onBack = onBack)
    Column(Modifier.fillMaxSize().navigationBarsPadding()) {
        MovieTopBar(onBack, title = stringResource(R.string.movie_review_list_title, title))
        ReviewSortBar(state.sort, model::sort)
        LazyColumn(
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            demo.own?.let { own -> item(key = own.id) { MovieReviewCard(own, lines = 2, ownActions = ownActions) } }
            items(state.items, key = { it.id }) { review ->
                MovieReviewCard(
                    review,
                    lines = 2,
                    reaction = demo.reactions[review.id],
                    onReact = onReact?.let { reviewAction -> { value -> reviewAction(review.id, value) } },
                )
            }
            item {
                ReviewPageFeedback(state, model::loadNext, showEmpty = demo.own == null)
                if (!state.loading && !state.failed && state.hasMore) {
                    TextButton(onClick = model::loadNext, modifier = Modifier.fillMaxWidth()) {
                        Text(stringResource(R.string.movie_review_more))
                    }
                }
            }
        }
    }
}

@Composable
private fun ReviewSortBar(
    sort: ReviewSort,
    onSort: (ReviewSort) -> Unit,
) {
    var expanded by remember { mutableStateOf(false) }
    FlowRow(
        Modifier.fillMaxWidth().padding(horizontal = 20.dp),
        itemVerticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(stringResource(sort.label), color = DejaViewColors.mutedText, style = DejaViewType.bodySmall)
        Box {
            TextButton(onClick = { expanded = true }) {
                Text(stringResource(R.string.movie_review_sort))
                Icon(painterResource(R.drawable.movie_sort_arrow), null, Modifier.padding(start = 6.dp).size(16.dp))
            }
            DropdownMenu(expanded, onDismissRequest = { expanded = false }) {
                ReviewSort.entries.forEach { option ->
                    DropdownMenuItem(text = { Text(stringResource(option.label)) }, onClick = {
                        expanded = false
                        onSort(option)
                    })
                }
            }
        }
    }
}

@Composable
private fun ReviewPageFeedback(
    state: MovieReviewsState,
    onRetry: () -> Unit,
    showEmpty: Boolean = true,
) {
    when {
        state.loading -> CircularProgressIndicator()
        state.failed -> {
            MovieSupportingText(stringResource(R.string.movie_review_load_error))
            TextButton(onClick = onRetry) { Text(stringResource(R.string.movie_detail_retry)) }
        }
        showEmpty && state.page > 0 && state.items.isEmpty() -> MovieSupportingText(stringResource(R.string.movie_review_empty))
    }
}

private val ReviewSort.label: Int get() =
    when (this) {
        ReviewSort.BEST -> R.string.movie_review_best
        ReviewSort.WORST -> R.string.movie_review_worst
        ReviewSort.NEWEST -> R.string.movie_review_newest
        ReviewSort.OLDEST -> R.string.movie_review_oldest
    }
