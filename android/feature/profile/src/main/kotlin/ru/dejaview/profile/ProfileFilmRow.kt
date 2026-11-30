package ru.dejaview.profile

import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import ru.dejaview.core.ui.theme.DejaViewColors
import ru.dejaview.core.ui.theme.DejaViewShapes
import ru.dejaview.core.ui.theme.DejaViewType
import ru.dejaview.feature.profile.R
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle

@Composable
internal fun ProfileFilmRow(
    film: ProfileFilm,
    onOpen: () -> Unit,
) {
    val review = film.review
    val card = if (review == null) Modifier else Modifier.clip(DejaViewShapes.card).background(DejaViewColors.surface)
    Column(
        card.fillMaxWidth().clickable(onClick = onOpen).padding(vertical = 10.dp, horizontal = if (review == null) 0.dp else 16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Box(
                Modifier
                    .size(if (review == null) 48.dp else 36.dp, if (review == null) 72.dp else 54.dp)
                    .clip(DejaViewShapes.poster)
                    .background(DejaViewColors.accentTint),
            ) {
                val url = film.movie.posterUrl?.takeIf { Uri.parse(it).let { uri -> uri.scheme == "https" && !uri.host.isNullOrBlank() } }
                if (url != null) AsyncImage(url, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
            }
            Column(Modifier.weight(1f)) {
                Text(film.movie.title, style = DejaViewType.label)
                if (review != null) {
                    val date =
                        DateTimeFormatter
                            .ofLocalizedDate(
                                FormatStyle.MEDIUM,
                            ).withZone(ZoneId.systemDefault())
                            .format(review.createdAt)
                    val subtitle = if (review.edited) stringResource(R.string.profile_review_edited, date) else date
                    Text(subtitle, color = DejaViewColors.mutedText, style = DejaViewType.caption)
                }
            }
            if (review != null) ProfileVerdict(review.verdict, Modifier.weight(0.67f, fill = false))
            if (review == null && film.rating != null) {
                Text(
                    film.rating.toString(),
                    Modifier.background(DejaViewColors.accentTint, DejaViewShapes.field).padding(10.dp),
                    color = DejaViewColors.accent,
                    style = DejaViewType.subheading,
                )
            }
        }
        if (review != null) {
            review.title?.let { Text(it, style = DejaViewType.label) }
            Text(
                review.body,
                color = DejaViewColors.secondaryText,
                style = DejaViewType.bodySmall,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            if (review.likes > 0) Text("+${review.likes}", color = DejaViewColors.mutedText, style = DejaViewType.caption)
        }
    }
    if (review == null) HorizontalDivider(color = DejaViewColors.elevated)
}

@Composable
private fun ProfileVerdict(
    verdict: String,
    modifier: Modifier,
) {
    val (label, color) =
        when (verdict) {
            "positive" -> R.string.profile_review_positive to DejaViewColors.success
            "negative" -> R.string.profile_review_negative to DejaViewColors.error
            else -> R.string.profile_review_neutral to DejaViewColors.secondaryText
        }
    Text(
        stringResource(label),
        modifier.border(1.dp, color, DejaViewShapes.pill).padding(horizontal = 8.dp, vertical = 3.dp),
        color = color,
        textAlign = TextAlign.Center,
        style = DejaViewType.caption,
    )
}
