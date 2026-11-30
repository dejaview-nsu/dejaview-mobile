package ru.dejaview.library.presentation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Snackbar
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import ru.dejaview.contracts.AppError
import ru.dejaview.contracts.personal.PersonalMovieState
import ru.dejaview.core.ui.components.PrimaryButton
import ru.dejaview.core.ui.theme.DejaViewColors
import ru.dejaview.core.ui.theme.DejaViewSpacing
import ru.dejaview.feature.library.R
import ru.dejaview.library.domain.lastReady
import ru.dejaview.model.MovieList
import ru.dejaview.navigation.PendingAction
import ru.dejaview.core.ui.R as CoreR

@Composable
internal fun MembershipControls(
    state: PersonalMovieState,
    movieId: Long,
    enabled: Boolean,
    onAction: (PendingAction.SetMembership) -> Unit,
    onRetry: () -> Unit,
) {
    val ready = state.lastReady()
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(DejaViewSpacing.small)) {
        for (list in MovieList.entries) {
            val selected =
                when (list) {
                    MovieList.WATCHLIST -> ready?.inWatchlist == true
                    MovieList.WATCHED -> ready?.isWatched == true
                }
            FilterChip(
                selected = selected,
                onClick = { onAction(PendingAction.SetMembership(movieId, list, !selected)) },
                label = { Text(stringResource(list.label)) },
                enabled = enabled,
                modifier = Modifier.weight(1f),
            )
        }
    }
    if (state is PersonalMovieState.Error && ready == null) {
        TextButton(onClick = onRetry) { Text(stringResource(R.string.library_membership_failed)) }
    }
}

@Composable
fun LibraryEditFeedback(edits: LibraryEdits) {
    val state by edits.state.collectAsStateWithLifecycle()
    if (state.saved || state.error != null) {
        val undo =
            state.undo?.let {
                @Composable { TextButton(onClick = edits::undo) { Text(stringResource(R.string.library_undo)) } }
            }
        Snackbar(
            action = undo,
            dismissAction = { TextButton(onClick = edits::dismiss) { Text(stringResource(R.string.library_dismiss)) } },
        ) {
            Text(stringResource(state.message))
        }
    }
}

private val LibraryEditState.message: Int get() =
    when {
        kind == LibraryEditKind.Membership -> if (saved) R.string.library_saved else R.string.library_save_failed
        error is AppError.Unauthenticated -> R.string.rating_login_expired
        !saved -> R.string.rating_save_failed
        kind == LibraryEditKind.RatingRemoval -> R.string.rating_removed
        else -> R.string.rating_saved
    }

@Composable
internal fun WatchlistControl(
    selected: Boolean,
    enabled: Boolean,
    prominent: Boolean,
    onChange: () -> Unit,
) {
    val label = stringResource(if (selected) R.string.library_in_watchlist else R.string.library_want)
    val icon = painterResource(if (selected) CoreR.drawable.dv_bookmark_filled else CoreR.drawable.dv_bookmark)
    if (prominent) {
        PrimaryButton(label, onChange, Modifier.fillMaxWidth(), enabled = enabled, icon = icon)
    } else {
        IconButton(onClick = onChange, enabled = enabled) {
            Icon(icon, label, tint = if (selected) DejaViewColors.accent else DejaViewColors.secondaryText)
        }
    }
}
