package ru.dejaview.movies.presentation

import androidx.annotation.DrawableRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import ru.dejaview.contracts.personal.PersonalMovieState
import ru.dejaview.contracts.session.SessionState
import ru.dejaview.core.ui.theme.DejaViewColors
import ru.dejaview.core.ui.theme.DejaViewShapes
import ru.dejaview.core.ui.theme.DejaViewType
import ru.dejaview.feature.movies.R
import ru.dejaview.model.MovieList

internal data class MoviePersonalUi(
    val session: SessionState,
    val state: PersonalMovieState,
    val rating: RatingEdit?,
    val membershipBusy: Boolean,
) {
    val current: PersonalMovieState.Ready?
        get() =
            when (state) {
                is PersonalMovieState.Ready -> state
                is PersonalMovieState.Error -> state.previous
                else -> null
            }

    val canEdit: Boolean
        get() = session != SessionState.Initializing && (session.movieAccountScope == null || current != null)
}

internal data class MovieWatchlist(
    val listed: Boolean,
    val enabled: Boolean,
    val onClick: () -> Unit,
)

@Composable
internal fun MoviePersonalActions(
    state: MoviePersonalUi,
    watchlist: MovieWatchlist,
    onMembership: (MovieList, Boolean) -> Unit,
    onRate: () -> Unit,
    onRetry: () -> Unit,
) {
    Column {
        BoxWithConstraints(Modifier.fillMaxWidth()) {
            val stacked = maxWidth < 340.dp || LocalDensity.current.fontScale > 1.25f
            val watched = state.current?.isWatched == true
            val watchButton: @Composable (Modifier) -> Unit = { modifier ->
                MoviePill(
                    stringResource(if (watchlist.listed) R.string.movie_detail_in_watchlist else R.string.movie_detail_watchlist),
                    if (watchlist.listed) R.drawable.movie_bookmark_filled else R.drawable.movie_bookmark,
                    watchlist.onClick,
                    modifier.semantics { selected = watchlist.listed },
                    primary = watchlist.listed,
                    enabled = watchlist.enabled,
                )
            }
            val watchedButton: @Composable (Modifier) -> Unit = { modifier ->
                MoviePill(
                    stringResource(R.string.movie_detail_watched),
                    R.drawable.movie_eye,
                    { onMembership(MovieList.WATCHED, !watched) },
                    modifier.semantics { selected = watched },
                    primary = false,
                    enabled = watchlist.enabled,
                )
            }
            val ratingButton: @Composable () -> Unit = {
                MovieIconButton(
                    R.drawable.movie_star,
                    stringResource(R.string.movie_detail_rate),
                    onRate,
                    DejaViewColors.elevated,
                    tint = if (state.current?.myRating == null) DejaViewColors.text else DejaViewColors.accent,
                    enabled = state.canEdit && state.rating?.busy != true,
                    diameter = 52.dp,
                )
            }
            if (stacked) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    watchButton(Modifier.fillMaxWidth())
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                        watchedButton(Modifier.weight(1f))
                        ratingButton()
                    }
            )
            TextButton(onClick = onRate, enabled = state.canEdit && state.rating?.busy != true) {
                Text(stringResource(R.string.movie_detail_rate))
            }
        }
        if (state.state is PersonalMovieState.Error) {
            Text(stringResource(R.string.movie_detail_personal_error), color = DejaViewColors.error, style = DejaViewType.bodySmall)
            TextButton(onClick = onRetry) { Text(stringResource(R.string.movie_detail_retry)) }
        }
        if (state.rating?.error != null) {
            Text(stringResource(R.string.movie_detail_rating_error), color = DejaViewColors.error, style = DejaViewType.bodySmall)
        }
    }
}

@Composable
internal fun MovieMyRating(
    state: PersonalMovieState.Ready?,
    onRate: () -> Unit,
    enabled: Boolean,
) {
    if (state == null) return
    MovieSection(R.string.movie_detail_my_rating) {
        val rating = state.myRating
        MovieSupportingText(
            if (rating ==
                null
            ) {
                stringResource(R.string.movie_detail_no_rating)
            } else {
                stringResource(R.string.movie_detail_my_rating_value, rating)
            },
        )
        if (rating != null) {
            TextButton(onClick = onRate, enabled = enabled) { Text(stringResource(R.string.movie_detail_change_rating)) }
        }
    }
}
