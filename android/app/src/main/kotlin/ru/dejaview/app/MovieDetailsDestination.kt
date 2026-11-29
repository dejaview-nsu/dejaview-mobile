package ru.dejaview.app

import androidx.compose.runtime.Composable
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavBackStackEntry
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavHostController
import androidx.navigation.toRoute
import ru.dejaview.library.presentation.LibraryEdits
import ru.dejaview.movies.MovieFeature
import ru.dejaview.navigation.LoginRoute
import ru.dejaview.navigation.MovieRoute
import ru.dejaview.navigation.PendingAction
import ru.dejaview.navigation.RegistrationRoute
import ru.dejaview.search.presentation.SearchViewModel

@Composable
internal fun MovieDetailsDestination(
    nav: NavHostController,
    entry: NavBackStackEntry,
    search: SearchViewModel,
    movies: MovieFeature,
    edits: LibraryEdits,
    canRegister: Boolean,
) {
    fun authenticate(
        action: PendingAction,
        register: Boolean,
    ) {
        if (!nav.isActive(entry)) return
        nav.navigate(LoginRoute(search.requestLogin(action)))
        if (register) nav.navigate(RegistrationRoute)
    }

    movies.Screen(
        movieId = entry.toRoute<MovieRoute>().movieId,
        membershipBusy = edits.busy.collectAsStateWithLifecycle(false).value,
        onMembership = { if (nav.isActive(entry)) edits.apply(it) },
        onLogin = { authenticate(it, register = false) },
        onRegister = if (canRegister) ({ authenticate(it, register = true) }) else null,
        onBack = { if (nav.isActive(entry)) nav.popBackStack() },
    )
}

internal fun MovieFeature.resumeRatingIfCurrent(
    entry: NavBackStackEntry,
    action: PendingAction.SetRating,
) {
    if (entry.destination.hasRoute<MovieRoute>() && entry.toRoute<MovieRoute>().movieId == action.movieId) {
        resumeRating(entry, action)
    }
}
