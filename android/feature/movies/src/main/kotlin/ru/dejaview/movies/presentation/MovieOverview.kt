package ru.dejaview.movies.presentation

import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import ru.dejaview.core.ui.theme.DejaViewColors
import ru.dejaview.core.ui.theme.DejaViewShapes
import ru.dejaview.core.ui.theme.DejaViewSpacing
import ru.dejaview.core.ui.theme.DejaViewType
import ru.dejaview.feature.movies.R
import ru.dejaview.movies.domain.RatingSummary
import ru.dejaview.core.ui.R as UiR

@Composable
internal fun MovieOverview(
    state: MovieState.Loaded,
    onRetry: () -> Unit,
) {
    val movie = state.movie
    Column(verticalArrangement = Arrangement.spacedBy(DejaViewSpacing.small)) {
        Box {
            MovieBackdrop(movie.posterUrl)
            Row(
                Modifier.padding(top = 120.dp).padding(horizontal = DejaViewSpacing.small),
                horizontalArrangement = Arrangement.spacedBy(DejaViewSpacing.large),
                verticalAlignment = Alignment.Bottom,
            ) {
                val description = stringResource(R.string.movie_detail_poster, movie.title)
                MovieImage(movie.posterUrl, Modifier.size(112.dp, 168.dp).semantics { contentDescription = description })
                MovieAverage(movie.rating, state.refreshingRating, onRetry, Modifier.weight(1f))
            }
        }
        Text(movie.title, Modifier.semantics { heading() }, style = DejaViewType.heading)
        val runtime = movie.runtimeMinutes?.let { stringResource(R.string.movie_detail_runtime, it) }
        val metadata = listOfNotNull(movie.originalTitle.takeUnless { it == movie.title }, movie.year?.toString(), movie.ageRating, runtime)
        if (metadata.isNotEmpty()) MovieSupportingText(metadata.joinToString(" · "))
        if (movie.genres.isNotEmpty()) Text(movie.genres.joinToString(" · "), style = DejaViewType.bodySmall)
        if (movie.countries.isNotEmpty()) Text(movie.countries.joinToString(), style = DejaViewType.bodySmall)
    }
}

@Composable
private fun MovieAverage(
    summary: RatingSummary,
    refreshing: Boolean,
    onRetry: () -> Unit,
    modifier: Modifier,
) {
    Column(modifier) {
        if (refreshing) {
            Text(stringResource(R.string.movie_detail_rating_loading), style = DejaViewType.bodySmall)
        } else if (summary is RatingSummary.Available) {
            val average = summary.average
            if (average == null) {
                Text(stringResource(R.string.movie_detail_rating_empty), style = DejaViewType.bodySmall)
            } else {
                Text(
                    stringResource(R.string.movie_detail_rating_value, average),
                    color = DejaViewColors.accent,
                    style = DejaViewType.headline,
                )
                val quantity = summary.count.coerceAtMost(Int.MAX_VALUE.toLong()).toInt()
                Text(pluralStringResource(R.plurals.movie_detail_rating_count, quantity, summary.count))
                Text(stringResource(R.string.movie_detail_rating_average), style = DejaViewType.bodySmall)
            }
        } else {
            Text(stringResource(R.string.movie_detail_rating_unavailable), style = DejaViewType.bodySmall)
            TextButton(onClick = onRetry) { Text(stringResource(R.string.movie_detail_retry)) }
        }
    }
}

@Composable
internal fun MovieImage(
    url: String?,
    modifier: Modifier,
    shape: Shape = DejaViewShapes.poster,
) {
    Box(modifier.clip(shape).background(DejaViewColors.elevated), contentAlignment = Alignment.Center) {
        Icon(painterResource(UiR.drawable.dv_poster_placeholder), null, tint = DejaViewColors.mutedText)
        val model = url.httpsArtwork()
        if (model != null) AsyncImage(model, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
    }
}

internal fun String?.httpsArtwork(): String? =
    this?.takeIf { Uri.parse(it).let { uri -> uri.scheme == "https" && !uri.host.isNullOrBlank() } }
