package ru.dejaview.library.presentation

import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.launch
import ru.dejaview.contracts.personal.PersonalMovieState
import ru.dejaview.contracts.personal.PersonalMoviesRepository
import ru.dejaview.contracts.session.SessionReader
import ru.dejaview.contracts.session.SessionState
import ru.dejaview.library.domain.accountScope
import ru.dejaview.library.domain.lastReady
import ru.dejaview.model.MovieList
import ru.dejaview.navigation.PendingAction

@Composable
internal fun MovieMembership(
    movieId: Long,
    repository: PersonalMoviesRepository,
    sessions: SessionReader,
    edits: LibraryEdits,
    onLogin: (PendingAction.SetMembership) -> Unit,
    onRatingLogin: ((PendingAction.SetRating) -> Unit)?,
    watchlistProminent: Boolean? = null,
) {
    val session by sessions.state.collectAsStateWithLifecycle()
    val scope = session.accountScope
    key(movieId, scope) {
        val state by remember(movieId) { repository.observe(movieId) }.collectAsStateWithLifecycle(PersonalMovieState.Unknown)
        val editsState by edits.state.collectAsStateWithLifecycle()
        val actions = rememberCoroutineScope()
        val ready = state.lastReady()
        val canEdit = !editsState.busy && session != SessionState.Initializing && (scope == null || ready != null)
        LaunchedEffect(movieId, scope) { if (scope != null) repository.refresh(movieId) }
        if (watchlistProminent != null) {
            val listed = ready?.inWatchlist == true
            WatchlistControl(listed, canEdit, watchlistProminent) {
                val action = PendingAction.SetMembership(movieId, MovieList.WATCHLIST, !listed)
                if (scope == null) onLogin(action) else edits.apply(action)
            }
        } else {
            Column {
                MembershipControls(
                    state,
                    movieId,
                    enabled = canEdit,
                    onAction = if (scope == null) onLogin else edits::apply,
                    onRetry = { actions.launch { repository.refresh(movieId) } },
                )
                if (onRatingLogin != null) {
                    RatingControls(
                        rating = ready?.myRating,
                        enabled = canEdit,
                        onRating = { value ->
                            val action = PendingAction.SetRating(movieId, value)
                            if (scope == null) onRatingLogin(action) else edits.apply(action)
                        },
                    )
                }
            }
        }
    }
}
