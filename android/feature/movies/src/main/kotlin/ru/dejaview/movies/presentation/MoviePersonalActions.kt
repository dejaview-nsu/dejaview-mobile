package ru.dejaview.movies.presentation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import ru.dejaview.contracts.personal.PersonalMovieState
import ru.dejaview.contracts.session.SessionState
import ru.dejaview.core.ui.theme.DejaViewColors
import ru.dejaview.core.ui.theme.DejaViewSpacing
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

    val canEdit: Boolean get() =
        session != SessionState.Initializing && (session.movieAccountScope == null || current != null)
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun MoviePersonalActions(
    state: MoviePersonalUi,
    onMembership: (MovieList, Boolean) -> Unit,
    onRate: () -> Unit,
    onRetry: () -> Unit,
) {
    Column {
        val listed = state.current?.inWatchlist == true
        val watched = state.current?.isWatched == true
        FlowRow(horizontalArrangement = Arrangement.spacedBy(DejaViewSpacing.small)) {
            FilterChip(
                selected = listed,
                enabled = state.canEdit && !state.membershipBusy,
                onClick = { onMembership(MovieList.WATCHLIST, !listed) },
                label = { Text(stringResource(if (listed) R.string.movie_detail_in_watchlist else R.string.movie_detail_watchlist)) },
            )
            FilterChip(
                selected = watched,
                enabled = state.canEdit && !state.membershipBusy,
                onClick = { onMembership(MovieList.WATCHED, !watched) },
                label = { Text(stringResource(R.string.movie_detail_watched)) },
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
