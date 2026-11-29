package ru.dejaview.movies.presentation

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
