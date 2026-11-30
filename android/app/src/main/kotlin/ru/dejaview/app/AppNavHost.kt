package ru.dejaview.app

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import ru.dejaview.auth.PasswordChangeFeature
import ru.dejaview.contracts.session.SessionController
import ru.dejaview.contracts.session.SessionState
import ru.dejaview.core.ui.theme.DejaViewColors
import ru.dejaview.core.ui.theme.DejaViewSpacing
import ru.dejaview.history.HistoryScreen
import ru.dejaview.library.LibraryFeature
import ru.dejaview.library.presentation.LibraryEditFeedback
import ru.dejaview.model.MovieList
import ru.dejaview.model.SearchMode
import ru.dejaview.movies.MovieFeature
import ru.dejaview.navigation.AccountLinkRoute
import ru.dejaview.navigation.HistoryRoute
import ru.dejaview.navigation.LibraryRoute
import ru.dejaview.navigation.LoginRoute
import ru.dejaview.navigation.MovieRoute
import ru.dejaview.navigation.OnboardingRoute
import ru.dejaview.navigation.OpeningRoute
import ru.dejaview.navigation.PendingAction
import ru.dejaview.navigation.ProfileRoute
import ru.dejaview.navigation.RegistrationRoute
import ru.dejaview.navigation.ResultsRoute
import ru.dejaview.navigation.SearchAccessRoute
import ru.dejaview.navigation.SearchHomeRoute
import ru.dejaview.navigation.SearchRoute
import ru.dejaview.profile.ProfileFeature
import ru.dejaview.profile.ProfilePage
import ru.dejaview.profile.ProfileScreen
import ru.dejaview.search.api.SearchModalityUi

@Composable
internal fun AppNavHost(
    searchModes: Map<SearchMode, SearchModalityUi>,
    searchServices: SearchServices,
    controller: SessionController,
    navController: NavHostController = rememberNavController(),
    showIntroduction: Boolean = false,
    accountLink: AccountLink? = null,
    onLinkClosed: (AccountLink) -> Unit = {},
    library: LibraryFeature? = null,
    movies: MovieFeature? = null,
    profile: ProfileFeature? = null,
    passwordChange: PasswordChangeFeature? = null,
) {
    val actions = viewModel<SessionActions> { SessionActions(controller) }
    val notice by actions.notice.collectAsStateWithLifecycle()
    val edits = library?.let { viewModel { it.createEdits() } }
    val destination = navController.currentBackStackEntryAsState().value?.destination
    val fullBleedMovie = movies != null && edits != null && destination?.hasRoute<MovieRoute>() == true
    val accessScreen = destination?.hasRoute<SearchAccessRoute>() == true
    val accountScreen =
        destination?.let {
            it.hasRoute<OpeningRoute>() || it.hasRoute<OnboardingRoute>() ||
                it.hasRoute<LoginRoute>() || it.hasRoute<RegistrationRoute>() || it.hasRoute<AccountLinkRoute>()
        } ?: true
    LaunchedEffect(accountLink) {
        if (accountLink != null && searchServices.login != null) {
            navController.navigate(AccountLinkRoute) {
                popUpTo<OpeningRoute> { inclusive = true }
                launchSingleTop = true
            }
        }
    }
    Scaffold(
        containerColor = if (accessScreen) DejaViewColors.scrim else DejaViewColors.background,
        bottomBar = {
            val tab =
                when {
                    destination?.hasRoute<SearchHomeRoute>() == true -> HomeTab.SEARCH
                    destination?.hasRoute<LibraryRoute>() == true -> HomeTab.LIBRARY
                    destination?.hasRoute<ProfileRoute>() == true -> HomeTab.PROFILE
                    else -> null
                }
            if (tab != null) {
                SearchHomeBar(
                    selectedTab = tab,
                    onSearch = { if (tab != HomeTab.SEARCH) navController.popBackStack<SearchHomeRoute>(inclusive = false) },
                    onLibrary = {
                        if (tab != HomeTab.LIBRARY) {
                            navController.navigate(LibraryRoute(MovieList.WATCHLIST)) {
                                popUpTo<SearchHomeRoute>()
                                launchSingleTop = true
                            }
                        }
                    },
                    onProfile = {
                        if (tab != HomeTab.PROFILE) {
                            navController.navigate(ProfileRoute) {
                                popUpTo<SearchHomeRoute>()
                                launchSingleTop = true
                            }
                        }
                    },
                )
            }
        },
    ) { insets ->
        Column(
            if (fullBleedMovie) {
                Modifier.fillMaxSize()
            } else {
                Modifier
                    .fillMaxSize()
                    .padding(insets)
                    .consumeWindowInsets(insets)
                    .padding(
                        horizontal =
                            if (accessScreen ||
                                destination?.hasRoute<OpeningRoute>() != false
                            ) {
                                0.dp
                            } else {
                                DejaViewSpacing.screen
                            },
                    )
            },
        ) {
            val badge = stringResource(R.string.demo_badge)
            if (!accountScreen && !fullBleedMovie && badge.isNotEmpty() &&
                destination?.hasRoute<ResultsRoute>() != true && destination?.hasRoute<LibraryRoute>() != true &&
                destination?.hasRoute<ProfileRoute>() != true && destination?.hasRoute<HistoryRoute>() != true &&
                ProfilePage.entries.none { it.route == destination?.route }
            ) {
                Text(badge)
            }

            notice?.let {
                Text(stringResource(it))
                TextButton(onClick = actions::dismiss) { Text(stringResource(R.string.notice_close)) }
            }
            if (!fullBleedMovie && edits != null) LibraryEditFeedback(edits)
            NavHost(navController = navController, startDestination = OpeningRoute) {
                composable<OpeningRoute> { entry ->
                    OpeningSplash {
                        if (navController.currentBackStackEntry == entry) {
                            val destination = if (showIntroduction) OnboardingRoute else SearchHomeRoute
                            navController.navigate(destination) { popUpTo<OpeningRoute> { inclusive = true } }
                        }
                    }
                }
                composable<OnboardingRoute> { entry ->
                    val continueFromIntroduction: (Boolean) -> Unit = { login ->
                        if (navController.isActive(entry)) {
                            navController.navigate(SearchHomeRoute) { popUpTo<OnboardingRoute> { inclusive = true } }
                            if (login) navController.navigate(LoginRoute())
                        }
                    }
                    OnboardingScreen(onLogin = { continueFromIntroduction(true) }, onSearch = { continueFromIntroduction(false) })
                }
                composable<SearchHomeRoute> { entry ->
                    val vm = searchViewModel(searchServices, navController, entry)
                    val session by vm.session.collectAsStateWithLifecycle()
                    val scope = (session as? SessionState.Authenticated)?.accountScope
                    val onHistory: () -> Unit = { if (navController.isActive(entry)) navController.navigate(HistoryRoute) }
                    SearchHome(
                        guest = session == SessionState.Guest || session == SessionState.Expired,
                        onHistory = onHistory,
                        recent = {
                            if (scope != null) {
                                key(scope) {
                                    val entries by remember(vm, scope) { vm.recent(scope) }.collectAsStateWithLifecycle(emptyList())
                                    SearchRecent(entries, onHistory) { completion ->
                                        if (navController.isActive(entry)) navController.navigate(ResultsRoute(completion.requestId))
                                    }
                                }
                            }
                        },
                        onRegister =
                            searchServices.login?.let {
                                {
                                    if (navController.isActive(entry)) {
                                        navController.navigate(LoginRoute())
                                        navController.navigate(RegistrationRoute)
                                    }
                                }
                            },
                        onLogin = {
                            if (navController.isActive(entry)) navController.navigate(LoginRoute())
                        },
                    ) { mode ->
                        if (navController.isActive(entry)) {
                            if (vm.canOpen(mode)) {
                                navController.openSearch(SearchRoute(mode), vm)
                            } else {
                                navController.navigate(SearchAccessRoute(mode))
                            }
                        }
                    }
                }
                composable<SearchAccessRoute> { entry ->
                    val route = entry.toRoute<SearchAccessRoute>()
                    val vm = searchViewModel(searchServices, navController, entry)
                    val proceed = { mode: SearchMode, register: Boolean ->
                        if (navController.isActive(entry)) {
                            navController.popBackStack()
                            navController.openSearch(SearchRoute(mode), vm)
                            if (register && !vm.canOpen(mode) && searchServices.login != null) {
                                navController.navigate(RegistrationRoute)
                            }
                        }
                    }
                    SearchAccessScreen(
                        route.mode,
                        onLogin = { proceed(route.mode, false) },
                        onRegister = { proceed(route.mode, true) },
                        onTextSearch = { proceed(SearchMode.TEXT, false) },
                    )
                }
                composable<SearchRoute> { entry ->
                    val route = entry.toRoute<SearchRoute>()
                    val vm = searchViewModel(searchServices, navController, entry)
                    SearchInputDestination(navController, entry, route, searchModes[route.mode], vm)
                }
                composable<ResultsRoute> { entry ->
                    val vm = searchViewModel(searchServices, navController, entry)
                    SearchResultsDestination(
                        navController,
                        entry,
                        entry.toRoute(),
                        vm,
                        matchFacts = movies?.let { feature -> { summary -> feature.ResultFacts(summary) } },
                    ) { movieId, prominent ->
                        if (library != null && edits != null) {
                            library.ResultWatchlist(movieId, edits, prominent) { action ->
                                if (navController.isActive(entry)) navController.navigate(LoginRoute(vm.requestLogin(action)))
                            }
                        }
                    }
                }
                composable<MovieRoute> { entry ->
                    val vm = searchViewModel(searchServices, navController, entry)
                    if (movies == null || edits == null) {
                        Column {
                            Text(stringResource(R.string.movie_placeholder))
                            if (library != null && edits != null) {
                                val onLogin: (PendingAction) -> Unit = { action ->
                                    if (navController.isActive(entry)) navController.navigate(LoginRoute(vm.requestLogin(action)))
                                }
                                library.DetailActions(
                                    entry.toRoute<MovieRoute>().movieId,
                                    edits,
                                    onRatingLogin = onLogin,
                                    onLogin = onLogin,
                                )
                            }
                        }
                    } else {
                        MovieDetailsDestination(navController, entry, vm, movies, edits, searchServices.login != null)
                    }
                }
                composable<LoginRoute> { entry ->
                    val vm = searchViewModel(searchServices, navController, entry)
                    SearchLoginDestination(
                        navController,
                        entry,
                        entry.toRoute(),
                        vm,
                        searchServices,
                        onMembership = { edits?.apply(it) },
                        onRating = { action ->
                            val current = navController.currentBackStackEntry
                            if (current == null || movies?.resumeRatingIfCurrent(current, action) != true) {
                                edits?.apply(action)
                            }
                        },
                    )
                }
                composable<RegistrationRoute> { entry ->
                    val vm = searchViewModel(searchServices, navController, entry)
                    searchServices.login?.Registration(
                        onReturnToLogin = { if (navController.isActive(entry)) navController.popBackStack() },
                        onHome = {
                            if (navController.isActive(entry)) {
                                val previous = navController.previousBackStackEntry
                                if (previous?.destination?.hasRoute<LoginRoute>() == true) {
                                    vm.cancelLogin(previous.toRoute<LoginRoute>().pendingActionId)
                                }
                                navController.returnToSearchHome()
                            }
                        },
                    )
                }
                composable<AccountLinkRoute> { entry ->
                    val login = searchServices.login
                    if (accountLink == null || login == null) {
                        LaunchedEffect(entry) { navController.leaveAccountLink() }
                    } else {
                        key(accountLink) {
                            login.EmailLink(
                                accountLink.token,
                                accountLink.resetPassword,
                                accountLink.id,
                                onClose = {
                                    if (navController.currentBackStackEntry == entry) {
                                        navController.leaveAccountLink()
                                        val authenticated = searchServices.session.state.value is SessionState.Authenticated
                                        if (authenticated && navController.currentDestination?.hasRoute<RegistrationRoute>() == true) {
                                            navController.popBackStack()
                                        }
                                    }
                                    onLinkClosed(accountLink)
                                },
                                onHome = {
                                    if (navController.currentBackStackEntry == entry) navController.returnToSearchHome()
                                    onLinkClosed(accountLink)
                                },
                            )
                        }
                    }
                }
                composable<LibraryRoute> { entry ->
                    if (library != null && edits != null) {
                        library.Screen(
                            initial = entry.toRoute<LibraryRoute>().list,
                            edits = edits,
                            onOpen = { if (navController.isActive(entry)) navController.navigate(MovieRoute(it)) },
                            onLogin = { if (navController.isActive(entry)) navController.navigate(LoginRoute()) },
                        )
                    } else {
                        Text(stringResource(R.string.library_placeholder))
                    }
                }
                composable<ProfileRoute> { entry ->
                    val session by searchServices.session.state.collectAsStateWithLifecycle()
                    val login: () -> Unit = { if (navController.isActive(entry)) navController.navigate(LoginRoute()) }
                    val history: () -> Unit = { if (navController.isActive(entry)) navController.navigate(HistoryRoute) }
                    if (profile != null) {
                        profile.Screen(
                            session,
                            onLogin = login,
                            onLibrary = {
                                if (navController.isActive(entry)) navController.navigate(LibraryRoute(it))
                            },
                            onHistory = history,
                            onPage = { if (navController.isActive(entry)) navController.navigate(it.route) },
                        )
                    } else {
                        ProfileScreen(
                            session,
                            onBack = { navController.popBackStack() },
                            onLogin = login,
                            onLibrary = { navController.navigate(LibraryRoute(MovieList.WATCHLIST)) },
                            onHistory = history,
                            onLogout = actions::logout,
                        )
                    }
                }
                for (page in ProfilePage.entries) {
                    composable(page.route) { entry ->
                        val session by searchServices.session.state.collectAsStateWithLifecycle()
                        val back: () -> Unit = { if (navController.isActive(entry)) navController.popBackStack() }
                        when (val account = session) {
                            is SessionState.Authenticated ->
                                key(account.accountScope) {
                                    if (page == ProfilePage.PASSWORD) {
                                        passwordChange?.Screen(account, back)
                                    } else {
                                        profile?.Page(
                                            page,
                                            account,
                                            onPassword = {
                                                if (navController.isActive(
                                                        entry,
                                                    )
                                                ) {
                                                    navController.navigate(ProfilePage.PASSWORD.route)
                                                }
                                            },
                                            onLogout = {
                                                actions.logout()
                                                navController.popBackStack<SearchHomeRoute>(inclusive = false)
                                            },
                                            onFilm = { if (navController.isActive(entry)) navController.navigate(MovieRoute(it)) },
                                            onBack = back,
                                        )
                                    }
                                }
                            SessionState.Initializing -> Unit
                            else -> LaunchedEffect(entry) { back() }
                        }
                    }
                }
                composable<HistoryRoute> { entry ->
                    val session by searchServices.session.state.collectAsStateWithLifecycle()
                    val scope = (session as? SessionState.Authenticated)?.accountScope
                    val vm = searchViewModel(searchServices, navController, entry)
                    if (session != SessionState.Initializing) {
                        key(scope) {
                            HistoryScreen(
                                searchServices.history,
                                scope,
                                onBack = { navController.popBackStack() },
                                onMovie = { if (navController.isActive(entry)) navController.navigate(MovieRoute(it)) },
                                onResults = {
                                    if (navController.isActive(entry)) navController.navigate(ResultsRoute(it.requestId))
                                },
                                onRepeat = { completion ->
                                    if (navController.isActive(entry)) {
                                        val id = completion.requestId.takeIf { completion.mode == SearchMode.TEXT }
                                        navController.openSearch(SearchRoute(completion.mode, id), vm)
                                    }
                                },
                            )
                        }
                    }
                }
            }
        }
    }
}

private fun NavHostController.leaveAccountLink() {
    val popped = popBackStack()
    if (!popped) navigate(SearchHomeRoute)
}

internal fun NavHostController.returnToSearchHome() {
    navigate(SearchHomeRoute) {
        popUpTo(graph.id)
        launchSingleTop = true
    }
}

private val ProfilePage.route: String get() = "account/${name.lowercase()}"
