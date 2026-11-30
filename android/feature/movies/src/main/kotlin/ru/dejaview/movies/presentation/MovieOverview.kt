package ru.dejaview.movies.presentation

import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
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
import ru.dejaview.movies.domain.MovieDetails
import ru.dejaview.movies.domain.RatingSummary

@Composable
internal fun MovieHero(
    state: MovieState.Loaded,
    onRetry: () -> Unit,
) {
    Box(Modifier.fillMaxWidth()) {
        MovieBackdrop()
        Row(
            Modifier.fillMaxWidth().padding(top = 190.dp, start = DejaViewSpacing.screen, end = DejaViewSpacing.screen),
            horizontalArrangement = Arrangement.spacedBy(DejaViewSpacing.large),
            verticalAlignment = Alignment.Bottom,
        ) {
            val description = stringResource(R.string.movie_detail_poster, state.movie.title)
            MovieImage(
                state.movie.posterUrl,
                Modifier.size(112.dp, 168.dp).semantics { contentDescription = description },
                RoundedCornerShape(12.dp),
            )
            MovieAverage(state.movie.rating, state.refreshingRating, onRetry, Modifier.weight(1f).padding(bottom = 4.dp))
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun MovieOverview(movie: MovieDetails) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(movie.title, Modifier.semantics { heading() }, style = DejaViewType.headline)
        val runtime = movieDuration(movie.runtimeMinutes)
        val metadata = listOfNotNull(movie.originalTitle.takeUnless { it == movie.title }, movie.year?.toString(), movie.ageRating, runtime)
        if (metadata.isNotEmpty()) Text(metadata.joinToString(" · "), style = DejaViewType.bodyMedium, color = DejaViewColors.secondaryText)
    }
    if (movie.genres.isNotEmpty()) {
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            for (genre in movie.genres) MovieTag(genre, DejaViewColors.text)
        }
    }
    if (movie.countries.isNotEmpty()) MovieTag(movie.countries.joinToString(), DejaViewColors.mutedText)
}

@Composable
internal fun movieDuration(minutes: Int?): String? =
    minutes?.let {
        if (it < 60) {
            stringResource(R.string.movie_detail_runtime, it)
        } else {
            stringResource(R.string.movie_detail_runtime_hours, it / 60, it % 60)
        }
    }

@Composable
private fun MovieTag(
    label: String,
    color: Color,
) {
    Surface(
        shape = DejaViewShapes.pill,
        color = DejaViewColors.surface,
        border = BorderStroke(1.dp, DejaViewColors.border),
    ) {
        Box(Modifier.heightIn(min = 32.dp).padding(horizontal = 13.dp, vertical = 4.dp), contentAlignment = Alignment.Center) {
            Text(label, color = color, style = DejaViewType.bodySmall)
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun MovieAverage(
    summary: RatingSummary,
    refreshing: Boolean,
    onRetry: () -> Unit,
    modifier: Modifier,
) {
    Column(modifier) {
        when {
            refreshing -> MovieSupportingText(stringResource(R.string.movie_detail_rating_loading))
            summary is RatingSummary.Available -> {
                val average = summary.average
                if (average == null) {
                    MovieSupportingText(stringResource(R.string.movie_detail_rating_empty))
                } else {
                    val quantity = summary.count.coerceAtMost(Int.MAX_VALUE.toLong()).toInt()
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), itemVerticalAlignment = Alignment.Bottom) {
                        Text(
                            stringResource(R.string.movie_detail_rating_value, average),
                            color = DejaViewColors.accent,
                            style = DejaViewType.display,
                        )
                        Text(
                            pluralStringResource(R.plurals.movie_detail_rating_count, quantity, summary.count),
                            Modifier.padding(bottom = 3.dp),
                            color = DejaViewColors.secondaryText,
                            style = DejaViewType.bodySmall,
                        )
                    }
                    Text(
                        stringResource(R.string.movie_detail_rating_average),
                        color = DejaViewColors.secondaryText,
                        style = DejaViewType.bodySmall,
                    )
                }
            }
            else -> {
                MovieSupportingText(stringResource(R.string.movie_detail_rating_unavailable))
                TextButton(onClick = onRetry) { Text(stringResource(R.string.movie_detail_retry)) }
            }
        }
    }
}

@Composable
internal fun MovieImage(
    url: String?,
    modifier: Modifier,
    shape: Shape = DejaViewShapes.poster,
    avatar: Boolean = false,
) {
    Box(
        modifier.clip(shape).background(if (avatar) DejaViewColors.elevated else MoviePosterColor),
        contentAlignment = Alignment.Center,
    ) {
        if (avatar) Icon(painterResource(R.drawable.movie_person), null, Modifier.size(26.dp), tint = DejaViewColors.mutedText)
        val model = url?.takeIf { Uri.parse(it).let { uri -> uri.scheme == "https" && !uri.host.isNullOrBlank() } }
        if (model != null) AsyncImage(model, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
    }
}
