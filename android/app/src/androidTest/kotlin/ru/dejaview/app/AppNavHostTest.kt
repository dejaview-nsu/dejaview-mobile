package ru.dejaview.app

import androidx.activity.compose.setContent
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.navigation.compose.ComposeNavigator
import androidx.navigation.testing.TestNavHostController
import androidx.navigation.toRoute
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import ru.dejaview.core.ui.theme.DejaViewTheme
import ru.dejaview.model.MovieList
import ru.dejaview.model.SearchMode
import ru.dejaview.navigation.HistoryRoute
import ru.dejaview.navigation.LibraryRoute
import ru.dejaview.navigation.LoginRoute
import ru.dejaview.navigation.MovieRoute
import ru.dejaview.navigation.ProfileRoute
import ru.dejaview.navigation.ResultsRoute
import ru.dejaview.navigation.SearchHomeRoute
import ru.dejaview.navigation.SearchRoute

class AppNavHostTest {
    @get:Rule
    val compose = createAndroidComposeRule<MainActivity>()

    private lateinit var navController: TestNavHostController

    @Before
    fun beginWithoutAnActiveSession() {
        runBlocking {
            compose.activity.sessions.controller
                .logout()
        }
    }

    @Test
    fun launchesSearchWithBadgeOnlyInDemo() {
        assertStartScreen()
        val badge = compose.onNodeWithText("Демо")
        if (compose.activity.packageName.endsWith(".demo")) {
            badge.assertIsDisplayed()
        } else {
            badge.assertDoesNotExist()
        }
    }

    @Test
    fun registeredDestinationsAcceptTypedArguments() {
        compose.runOnUiThread {
            navController =
                TestNavHostController(compose.activity).apply {
                    navigatorProvider.addNavigator(ComposeNavigator())
                }
            compose.activity.setContent {
                DejaViewTheme {
                    AppNavHost(
                        searchModes = emptyMap(),
                        searchServices = compose.activity.searchServices,
                        controller = compose.activity.sessions.controller,
                        navController = navController,
                    )
                }
            }
        }
        assertStartScreen()
        compose.runOnIdle { assertEquals(SearchHomeRoute, navController.currentBackStackEntry?.toRoute<SearchHomeRoute>()) }
        navigateTo(SearchRoute(SearchMode.IMAGE, "draft/?#Ю"), R.string.search_login_required)
        navigateTo(ResultsRoute("request/?#Ю"), ru.dejaview.feature.search.R.string.search_result_unavailable)
        navigateTo(MovieRoute(Long.MAX_VALUE), R.string.movie_placeholder)
        navigateTo(LoginRoute("action/?#Ю"), ru.dejaview.feature.auth.R.string.auth_welcome)
        navigateTo(LibraryRoute(MovieList.WATCHED), R.string.library_placeholder)
        navigateTo(ProfileRoute, ru.dejaview.feature.profile.R.string.profile_title)
        navigateTo(HistoryRoute, ru.dejaview.feature.history.R.string.history_title)
        compose.runOnIdle { assertTrue(navController.popBackStack()) }
        assertDestination(ProfileRoute, ru.dejaview.feature.profile.R.string.profile_title)
    }

    private inline fun <reified T : Any> navigateTo(
        route: T,
        title: Int,
    ) {
        compose.runOnIdle { navController.navigate(route) }
        assertDestination(route, title)
    }

    private inline fun <reified T : Any> assertDestination(
        route: T,
        title: Int,
    ) {
        assertScreen(title)
        compose.runOnIdle { assertEquals(route, navController.currentBackStackEntry?.toRoute<T>()) }
    }

    @Test
    fun cancellingProtectedModeLoginReturnsToTheModePicker() {
        compose.onNodeWithText("Кадр").performClick()
        compose.onNodeWithText("Войти").performClick()
        assertScreen(ru.dejaview.feature.auth.R.string.auth_welcome)
        compose.onNodeWithContentDescription("Назад").performClick()
        assertStartScreen()
    }

    private fun assertStartScreen() {
        listOf("Описание", "Кадр", "Видео", "Звук").forEach { mode ->
            compose.onNodeWithText(mode).assertIsDisplayed()
        }
    }

    private fun assertScreen(title: Int) {
        compose.onAllNodesWithText(compose.activity.getString(title))[0].assertIsDisplayed()
    }
}
