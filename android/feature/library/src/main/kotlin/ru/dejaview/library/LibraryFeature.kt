package ru.dejaview.library

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import ru.dejaview.contracts.session.SessionReader
import ru.dejaview.contracts.session.SessionState
import ru.dejaview.core.ui.theme.DejaViewType
import ru.dejaview.feature.library.R
import ru.dejaview.library.data.LibraryRepository
import ru.dejaview.library.domain.accountScope
import ru.dejaview.library.presentation.LibraryEdits
import ru.dejaview.library.presentation.LibraryScreen
import ru.dejaview.library.presentation.LibraryViewModel
import ru.dejaview.library.presentation.MovieMembership
import ru.dejaview.model.MovieList
import ru.dejaview.navigation.PendingAction
import javax.inject.Inject

class LibraryFeature
    @Inject
    internal constructor(
        private val repository: LibraryRepository,
        private val sessions: SessionReader,
    ) {
        fun createEdits(): LibraryEdits = LibraryEdits(repository, sessions)

        suspend fun clearOnSessionChange() = repository.clearOnSessionChange()

        @Composable
        fun DetailActions(
            movieId: Long,
            edits: LibraryEdits,
            onRatingLogin: ((PendingAction.SetRating) -> Unit)? = null,
            onLogin: (PendingAction.SetMembership) -> Unit,
        ) {
            MovieMembership(movieId, repository, sessions, edits, onLogin, onRatingLogin)
        }

        @Composable
        fun ResultWatchlist(
            movieId: Long,
            edits: LibraryEdits,
            prominent: Boolean,
            onLogin: (PendingAction.SetMembership) -> Unit,
        ) {
            MovieMembership(movieId, repository, sessions, edits, onLogin, onRatingLogin = null, watchlistProminent = prominent)
        }

        @Composable
        fun Screen(
            initial: MovieList,
            edits: LibraryEdits,
            onOpen: (Long) -> Unit,
            onLogin: () -> Unit,
        ) {
            val session by sessions.state.collectAsStateWithLifecycle()
            val scope = session.accountScope
            if (scope == null) {
                Column {
                    Text(stringResource(R.string.library_title), Modifier.padding(vertical = 16.dp), style = DejaViewType.headline)
                    if (session == SessionState.Initializing) {
                        CircularProgressIndicator()
                    } else {
                        Text(stringResource(R.string.library_login))
                        TextButton(onClick = onLogin) { Text(stringResource(R.string.library_sign_in)) }
                    }
                }
                return
            }
            val model = viewModel<LibraryViewModel>(key = scope) { LibraryViewModel(initial, repository, scope) }
            val state by model.state.collectAsStateWithLifecycle()
            val edit by edits.state.collectAsStateWithLifecycle()
            LibraryScreen(
                state,
                edit.busy,
                model::select,
                model::sort,
                model::loadNext,
                onOpen,
                onRemove = { edits.apply(PendingAction.SetMembership(it, state.list, false)) },
                onRating = { id, score -> edits.apply(PendingAction.SetRating(id, score)) },
                onMarkWatched = { edits.apply(PendingAction.SetMembership(it, MovieList.WATCHED, true)) },
            )
        }
    }
