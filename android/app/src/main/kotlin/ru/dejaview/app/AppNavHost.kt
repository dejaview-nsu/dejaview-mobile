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
import ru.dejaview.contracts.session.SessionController
import ru.dejaview.contracts.session.SessionState
import ru.dejaview.core.ui.theme.DejaViewSpacing
import ru.dejaview.model.SearchMode
import ru.dejaview.navigation.AccountLinkRoute
import ru.dejaview.navigation.HistoryRoute
import ru.dejaview.navigation.LibraryRoute
import ru.dejaview.navigation.LoginRoute
import ru.dejaview.navigation.MovieRoute
import ru.dejaview.navigation.OnboardingRoute
import ru.dejaview.navigation.OpeningRoute
import ru.dejaview.navigation.ProfileRoute
import ru.dejaview.navigation.RegistrationRoute
import ru.dejaview.navigation.ResultsRoute
import ru.dejaview.navigation.SearchAccessRoute
import ru.dejaview.navigation.SearchHomeRoute
import ru.dejaview.navigation.SearchRoute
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
) {
    val actions = viewModel<SessionActions> { SessionActions(controller) }
    val notice by actions.notice.collectAsStateWithLifecycle()
    val destination = navController.currentBackStackEntryAsState().value?.destination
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
    Scaffold { insets ->
        Column(
            Modifier
                .fillMaxSize()
                .padding(insets)
                .consumeWindowInsets(insets)
                .padding(horizontal = if (destination?.hasRoute<OpeningRoute>() != false) 0.dp else DejaViewSpacing.screen),
        ) {
            val badge = stringResource(R.string.demo_badge)
            if (!accountScreen && badge.isNotEmpty()) Text(badge)

            notice?.let {
                Text(stringResource(it))
                TextButton(onClick = actions::dismiss) { Text(stringResource(R.string.notice_close)) }
            }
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
                    SearchHome(
                        guest = session == SessionState.Guest || session == SessionState.Expired,
                        onProfile = { if (navController.isActive(entry)) navController.navigate(ProfileRoute) },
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
                    SearchResultsDestination(navController, entry, entry.toRoute(), vm)
                }
                composable<MovieRoute> { Text(stringResource(R.string.movie_placeholder)) }
                composable<LoginRoute> { entry ->
                    val vm = searchViewModel(searchServices, navController, entry)
                    SearchLoginDestination(navController, entry, entry.toRoute(), vm, searchServices)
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
                composable<LibraryRoute> { Text(stringResource(R.string.library_placeholder)) }
                composable<ProfileRoute> {
                    val session by searchServices.session.state.collectAsStateWithLifecycle()
                    Text(stringResource(R.string.profile_placeholder))
                    (session as? SessionState.Authenticated)?.let { account ->
                        Text(account.username)
                        TextButton(onClick = {
                            actions.logout()
                            navController.popBackStack<SearchHomeRoute>(inclusive = false)
                        }) { Text(stringResource(R.string.logout)) }
                    }
                }
                composable<HistoryRoute> { Text(stringResource(R.string.history_placeholder)) }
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
