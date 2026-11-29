package ru.dejaview.movies.presentation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import ru.dejaview.model.MovieList
import ru.dejaview.navigation.PendingAction

@Composable
internal fun MovieDestination(
    movieId: Long,
    state: MovieState,
    personal: MoviePersonalUi,
    model: MovieViewModel,
    onMembership: (PendingAction.SetMembership) -> Unit,
    onLogin: (PendingAction) -> Unit,
    onRegister: ((PendingAction) -> Unit)?,
    onBack: () -> Unit,
) {
    val scope = personal.session.movieAccountScope
    var pending by remember(movieId, scope) { mutableStateOf<PendingAction?>(null) }
    var ratingOpen by rememberSaveable(movieId, scope) { mutableStateOf(false) }

    val chooseMembership: (MovieList, Boolean) -> Unit = { list, present ->
        val action = PendingAction.SetMembership(movieId, list, present)
        if (scope == null) pending = action else onMembership(action)
    }
    MovieScreen(
        state,
        onBack,
        model::retry,
        actions = { MoviePersonalActions(personal, chooseMembership, { ratingOpen = true }, model::retryPersonal) },
        rating = { MovieMyRating(personal.current, { ratingOpen = true }, personal.rating?.busy != true) },
    )
    if (ratingOpen && state is MovieState.Loaded) {
        MovieRatingSheet(state.movie, personal.current?.myRating, { ratingOpen = false }) { score ->
            ratingOpen = false
            if (scope == null) pending = PendingAction.SetRating(movieId, score) else model.setRating(score)
        }
    }
    pending?.let { action ->
        MovieLoginSheet(
            onClose = { pending = null },
            onLogin = {
                pending = null
                onLogin(action)
            },
            onRegister =
                onRegister?.let { register ->
                    {
                        pending = null
                        register(action)
                    }
                },
        )
    }
}
