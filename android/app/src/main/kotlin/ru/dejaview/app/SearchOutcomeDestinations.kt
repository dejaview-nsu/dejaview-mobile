package ru.dejaview.app

import androidx.activity.compose.BackHandler
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavBackStackEntry
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavHostController
import ru.dejaview.contracts.session.SessionState
import ru.dejaview.model.MovieId
import ru.dejaview.model.MovieSummary
import ru.dejaview.model.SearchCompletion
import ru.dejaview.model.SearchMode
import ru.dejaview.navigation.LoginRoute
import ru.dejaview.navigation.MovieRoute
import ru.dejaview.navigation.PendingAction
import ru.dejaview.navigation.RegistrationRoute
import ru.dejaview.navigation.ResultsRoute
import ru.dejaview.navigation.SearchHomeRoute
import ru.dejaview.navigation.SearchRoute
import ru.dejaview.search.presentation.SearchResultsScreen
import ru.dejaview.search.presentation.SearchViewModel

@Composable
internal fun SearchLoginDestination(
    nav: NavHostController,
    entry: NavBackStackEntry,
    route: LoginRoute,
    vm: SearchViewModel,
    services: SearchServices,
    onMembership: (PendingAction.SetMembership) -> Unit = {},
    onRating: (PendingAction.SetRating) -> Unit = {},
) {
    val session by vm.session.collectAsStateWithLifecycle()
    LaunchedEffect(session, route.pendingActionId) {
        if (session is SessionState.Authenticated && nav.currentBackStackEntry == entry) {
            val target = vm.finishLogin(route.pendingActionId)
            nav.popBackStack()
            when (target) {
                is PendingAction.OpenMode -> nav.openSearch(SearchRoute(target.mode, target.draftId), vm)
                is PendingAction.SetMembership -> onMembership(target)
                is PendingAction.SetRating -> onRating(target)
                null -> Unit
            }
        }
    }
    val cancel = {
        if (nav.currentBackStackEntry == entry) {
            vm.cancelLogin(route.pendingActionId)
            nav.popBackStack()
        }
        Unit
    }
    BackHandler(onBack = cancel)
    val login = services.login
    if (login == null) {
        SearchLoginScreen(onCancel = cancel, onDemoLogin = services.demoLogin)
    } else {
        login.Content(
            onCancel = cancel,
            onRegister = { if (nav.isActive(entry)) nav.navigate(RegistrationRoute) },
            onHome = {
                if (nav.isActive(entry)) {
                    vm.cancelLogin(route.pendingActionId)
                    nav.returnToSearchHome()
                }
            },
        )
    }
}

@Composable
internal fun SearchResultsDestination(
    nav: NavHostController,
    entry: NavBackStackEntry,
    route: ResultsRoute,
    vm: SearchViewModel,
    matchFacts: (@Composable (MovieSummary) -> Unit)? = null,
    watchlist: (@Composable (MovieId, Boolean) -> Unit)? = null,
) {
    val session by vm.session.collectAsStateWithLifecycle()
    key(route.requestId, session) {
        val result by produceState<RestoredResult?>(initialValue = null) {
            value = RestoredResult(vm.result(route.requestId))
        }
        val completion = result?.completion
        var dismissedMatch by rememberSaveable(route.requestId) { mutableStateOf(false) }
        BackHandler(enabled = dismissedMatch) { dismissedMatch = false }
        SearchResultsScreen(
            completion = completion,
            restoring = result == null,
            onReturn = {
                if (nav.isActive(entry)) {
                    if (nav.previousBackStackEntry?.destination?.hasRoute<SearchRoute>() == true) {
                        nav.popBackStack()
                    } else if (completion?.mode == SearchMode.TEXT) {
                        nav.openSearch(SearchRoute(SearchMode.TEXT, route.requestId), vm)
                    } else {
                        nav.popBackStack<SearchHomeRoute>(inclusive = false)
                    }
                }
            },
            onMovie = { movieId ->
                if (nav.isActive(entry)) nav.navigate(MovieRoute(movieId))
            },
            onChooseMode = {
                if (nav.isActive(entry)) nav.popBackStack<SearchHomeRoute>(inclusive = false)
            },
            onSearchMode = { mode -> if (nav.isActive(entry)) nav.openSearch(SearchRoute(mode), vm) },
            dismissedMatch = dismissedMatch,
            onRejectMatch = { dismissedMatch = true },
            matchFacts = matchFacts,
            watchlist = watchlist,
        )
    }
}

private data class RestoredResult(
    val completion: SearchCompletion?,
)
