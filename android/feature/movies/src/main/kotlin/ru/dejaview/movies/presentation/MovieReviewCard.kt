package ru.dejaview.movies.presentation

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import ru.dejaview.core.ui.theme.DejaViewColors
import ru.dejaview.core.ui.theme.DejaViewShapes
import ru.dejaview.core.ui.theme.DejaViewType
import ru.dejaview.feature.movies.R
import ru.dejaview.movies.domain.MovieReview
import ru.dejaview.movies.domain.ReviewVerdict
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.time.temporal.ChronoUnit

@Composable
internal fun MovieReviewCard(
    review: MovieReview,
    lines: Int,
    ownActions: OwnReviewActions? = null,
    reaction: Boolean? = null,
    onReact: ((Boolean) -> Unit)? = null,
) {
    Surface(shape = RoundedCornerShape(18.dp), color = DejaViewColors.surface) {
        Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            ReviewAuthor(review, ownActions != null)
            review.title?.let { Text(it, style = DejaViewType.label) }
            Text(
                review.body,
                color = DejaViewColors.secondaryText,
                style = DejaViewType.bodyMedium,
                maxLines = lines,
                overflow = TextOverflow.Ellipsis,
            )
            if (ownActions != null) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    TextButton(ownActions.onEdit) { Text(stringResource(R.string.movie_detail_change_rating)) }
                    TextButton(ownActions.onDelete) { Text(stringResource(R.string.movie_review_delete), color = DejaViewColors.error) }
                }
            } else {
                ReviewReactions(review, reaction, onReact)
            }
        }
    }
}

internal data class OwnReviewActions(
    val onEdit: () -> Unit,
    val onDelete: () -> Unit,
)
