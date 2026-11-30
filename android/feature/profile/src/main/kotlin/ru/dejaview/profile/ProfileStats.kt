package ru.dejaview.profile

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import ru.dejaview.core.ui.theme.DejaViewColors
import ru.dejaview.core.ui.theme.DejaViewShapes
import ru.dejaview.core.ui.theme.DejaViewType
import ru.dejaview.feature.profile.R

@Composable
internal fun ProfileStats(
    details: ProfileDetails,
    onWatched: () -> Unit,
    onWatchlist: () -> Unit,
    onRatings: () -> Unit,
    onReviews: () -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            ProfileStat(details.watchedCount.toString(), stringResource(R.string.profile_watched), Modifier.weight(1f), onWatched)
            ProfileStat(
                if (details.ratingsCount == 0L) "—" else stringResource(R.string.profile_average, details.averageRating),
                stringResource(R.string.profile_average_label, details.ratingsCount),
                Modifier.weight(1f),
                onRatings,
                accent = true,
            )
        }
        Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            ProfileStat(
                details.watchlistCount?.toString() ?: "—",
                stringResource(R.string.profile_wanted),
                Modifier.weight(1f),
                onWatchlist,
            )
            ProfileStat(details.reviewsCount.toString(), stringResource(R.string.profile_reviews), Modifier.weight(1f), onReviews)
        }
    }
}

@Composable
private fun ProfileStat(
    value: String,
    label: String,
    modifier: Modifier,
    onClick: () -> Unit,
    accent: Boolean = false,
) {
    Surface(onClick = onClick, modifier = modifier.fillMaxHeight(), shape = DejaViewShapes.card, color = DejaViewColors.surface) {
        Column(Modifier.padding(12.dp)) {
            Text(value, color = if (accent) DejaViewColors.accent else DejaViewColors.text, style = DejaViewType.heading)
            Text(label, color = DejaViewColors.mutedText, style = DejaViewType.caption)
        }
    }
}
