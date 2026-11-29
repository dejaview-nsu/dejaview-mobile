package ru.dejaview.app

import androidx.activity.compose.setContent
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.navigation.NavHostController
import androidx.navigation.compose.rememberNavController
import kotlinx.coroutines.runBlocking
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import ru.dejaview.core.ui.theme.DejaViewTheme
import ru.dejaview.model.MovieSummary
import ru.dejaview.model.SearchCompletion
import ru.dejaview.model.SearchMode
import ru.dejaview.navigation.ResultsRoute
import java.time.Instant

class MovieResultsRouteTest {
    @get:Rule val compose = createAndroidComposeRule<MainActivity>()
    private lateinit var nav: NavHostController

    @Before
    fun setup() {
        runBlocking {
            compose.activity.sessions.controller
                .logout()
        }
        compose.runOnUiThread {
            val activity = compose.activity
            activity.setContent {
                nav = rememberNavController()
                DejaViewTheme {
                    AppNavHost(
                        activity.searchModes,
                        activity.searchServices,
                        activity.sessions.controller,
                        nav,
                        library = activity.library,
                        movies = activity.movies,
                    )
                }
            }
        }
        await("Описание")
    }

    @Test
    fun opensTheSameCardFromEachSearchMode() {
        for (mode in SearchMode.entries) {
            showResults(mode, MovieSummary(2, "Выбранный результат"))
            compose.onNodeWithText("Выбранный результат").performClick()
            await("Последний ночной поезд")
            compose.runOnIdle { nav.popBackStack() }
            compose.onNodeWithText("Выбранный результат").assertIsDisplayed()
            compose.runOnIdle { nav.popBackStack() }
        }
    }

    @Test
    fun missingFilmOffersRetryAndBack() {
        showResults(SearchMode.TEXT, MovieSummary(Long.MAX_VALUE, "Фильм из выдачи"))
        compose.onNodeWithText("Фильм из выдачи").performClick()
        await("Фильм не найден.")
        compose.captureMovieDesign("error")
        compose.onNodeWithText("Повторить").performClick()
        await("Не удалось открыть фильм")
        compose.onNodeWithText("Назад к результатам").performClick()
        compose.onNodeWithText("Фильм из выдачи").assertIsDisplayed()
    }

    private fun showResults(
        mode: SearchMode,
        movie: MovieSummary,
    ) {
        val result = SearchCompletion("movie-route-${mode.name}-${movie.movieId}", mode, listOf(movie), "Демо", Instant.EPOCH)
        runBlocking {
            compose.activity.searchServices.history
                .record(result, null)
        }
        compose.runOnIdle { nav.navigate(ResultsRoute(result.requestId)) }
        await(movie.title)
    }

    private fun await(text: String) {
        compose.waitUntil(8000) { compose.onAllNodesWithText(text).fetchSemanticsNodes().isNotEmpty() }
    }
}
