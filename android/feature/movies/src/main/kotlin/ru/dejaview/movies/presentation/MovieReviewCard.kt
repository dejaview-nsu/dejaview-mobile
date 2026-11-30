package ru.dejaview.movies.presentation

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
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
                FlowRow(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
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

@Composable
private fun ReviewAuthor(
    review: MovieReview,
    own: Boolean,
) {
    BoxWithConstraints {
        val stacked = maxWidth < 280.dp || LocalDensity.current.fontScale > 1.35f
        FlowRow(
            maxItemsInEachRow = if (stacked) 1 else 2,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
            itemVerticalAlignment = Alignment.CenterVertically,
        ) {
            Row(
                Modifier.weight(if (stacked) 1f else .64f),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Surface(
                    color = if (own) DejaViewColors.accent else DejaViewColors.accentTint,
                    shape = DejaViewShapes.pill,
                ) {
                    Icon(
                        painterResource(R.drawable.movie_person),
                        null,
                        Modifier.size(32.dp).padding(7.dp),
                        tint = if (own) DejaViewColors.onAccent else DejaViewColors.accent,
                    )
                }
                Column(Modifier.weight(1f)) {
                    val author =
                        if (own) {
                            stringResource(R.string.movie_review_own)
                        } else {
                            review.author
                                ?: stringResource(R.string.movie_review_deleted_author)
                        }
                    Text(author, style = DejaViewType.bodySmallMedium)
                    val date = reviewAge(review.createdAt)
                    Text(
                        if (review.edited) stringResource(R.string.movie_review_edited, date) else date,
                        style = DejaViewType.caption,
                        color = DejaViewColors.mutedText,
                    )
                }
            }
            Box(
                Modifier.weight(if (stacked) 1f else .36f),
                contentAlignment = if (stacked) Alignment.CenterStart else Alignment.CenterEnd,
            ) {
                Surface(shape = DejaViewShapes.pill, color = Color.Transparent, border = BorderStroke(1.dp, review.verdict.tint)) {
                    Text(
                        stringResource(review.verdict.label),
                        Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        color = review.verdict.tint,
                        style = DejaViewType.caption,
                        textAlign = TextAlign.Center,
                    )
                }
            }
        }
    }
}

@Composable
private fun ReviewReactions(
    review: MovieReview,
    reaction: Boolean?,
    onReact: ((Boolean) -> Unit)?,
) {
    val score =
        review.likes - review.dislikes +
            when (reaction) {
                true -> 1
                false -> -1
                null -> 0
            }
    Row(verticalAlignment = Alignment.CenterVertically) {
        ReactionButton(true, reaction == true, onReact)
        Text(if (score > 0) "+$score" else score.toString(), style = DejaViewType.bodySmallMedium)
        ReactionButton(false, reaction == false, onReact)
    }
}

@Composable
private fun ReactionButton(
    helpful: Boolean,
    selected: Boolean,
    onReact: ((Boolean) -> Unit)?,
) {
    val tint = if (selected) DejaViewColors.accent else DejaViewColors.mutedText
    val label = stringResource(if (helpful) R.string.movie_review_helpful else R.string.movie_review_unhelpful)
    if (onReact == null) {
        Icon(
            painterResource(R.drawable.movie_thumb),
            label,
            Modifier.padding(10.dp).size(20.dp).rotate(if (helpful) 0f else 180f),
            tint = tint,
        )
    } else {
        androidx.compose.material3.IconButton(onClick = { onReact(helpful) }) {
            Icon(painterResource(R.drawable.movie_thumb), label, Modifier.rotate(if (helpful) 0f else 180f), tint = tint)
        }
    }
}

private val reviewDate = DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM)

@Composable
private fun reviewAge(createdAt: Instant): String {
    val zone = ZoneId.systemDefault()
    val date = createdAt.atZone(zone).toLocalDate()
    val today = LocalDate.now(zone)
    val days = ChronoUnit.DAYS.between(date, today).toInt()
    return when (days) {
        0 -> stringResource(R.string.movie_review_today)
        1 -> stringResource(R.string.movie_review_yesterday)
        in 2..30 -> pluralStringResource(R.plurals.movie_review_days_ago, days, days)
        in 31..365 -> {
            val months =
                ChronoUnit.MONTHS
                    .between(date, today)
                    .toInt()
                    .coerceAtLeast(1)
            pluralStringResource(R.plurals.movie_review_months_ago, months, months)
        }
        else -> reviewDate.format(date)
    }
}

internal val ReviewVerdict.label: Int get() =
    when (this) {
        ReviewVerdict.POSITIVE -> R.string.movie_review_positive
        ReviewVerdict.NEUTRAL -> R.string.movie_review_neutral
        ReviewVerdict.NEGATIVE -> R.string.movie_review_negative
    }

internal val ReviewVerdict.tint: Color get() =
    when (this) {
        ReviewVerdict.POSITIVE -> DejaViewColors.success
        ReviewVerdict.NEUTRAL -> DejaViewColors.secondaryText
        ReviewVerdict.NEGATIVE -> DejaViewColors.error
    }
