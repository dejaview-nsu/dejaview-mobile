package ru.dejaview.app

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import kotlinx.coroutines.runBlocking
import org.junit.Before
import org.junit.Rule
import org.junit.Test

class MovieDetailsFlowTest {
    @get:Rule val compose = createAndroidComposeRule<MainActivity>()

    @Before
    fun startAsGuest() {
        runBlocking {
            compose.activity.sessions.controller
                .logout()
        }
    }

    @Test
    fun guestCanOpenFromResultsAndReturnToTheSameResults() {
        search()
        click(TITLE)
        await("Signal from a Distant Orbit · 2024 · 12+ · 112 мин")
        compose.captureMovieDesign("card")
        compose.onNodeWithText("О фильме").performScrollTo().assertIsDisplayed()
        compose.onNodeWithText("В ролях").performScrollTo().assertIsDisplayed()
        compose.onNodeWithText("Создатели").performScrollTo().assertIsDisplayed()
        compose.captureMovieDesign("credits")
        back()
        compose.onNodeWithText(TITLE).assertIsDisplayed()
    }

    @Test
    fun opensTheFilmFromAccountHistoryAndReturnsToHistory() {
        click("Войти")
        login()
        await("Профиль")
        search()
        back()
        back()
        click("Профиль")
        click("История")
        await(TITLE)
        click(TITLE)
        await("Карточка фильма")
        back()
        compose.onNodeWithText(TITLE).assertIsDisplayed()
    }

    @Test
    fun cancelsThePendingMembershipThenSavesAndRemovesTheExactGuestScore() {
        search()
        click(TITLE)
        await("Оценить")
        click("Просмотрено")
        compose.captureMovieDesign("guest")
        click("Войти")
        click("Отмена")
        await("Оценить")
        click("Оценить")
        compose.onNodeWithContentDescription("9 из 10").performClick()
        compose.captureMovieDesign("rating")
        click("Сохранить оценку")
        click("Войти")
        login()
        await("Ваша оценка 9 из 10")
        compose.onNodeWithText("Просмотрено").assertIsNotSelected()
        compose.onNodeWithText("Ваша оценка 9 из 10").performScrollTo().assertIsDisplayed()
        compose.onNodeWithText("Изменить").performScrollTo().performClick()
        compose.onNodeWithText("Удалить оценку").performScrollTo().performClick()
        await("Вы ещё не оценили фильм")
        compose.onNodeWithText("Вы ещё не оценили фильм").assertIsDisplayed()
        back()
        compose.onNodeWithText(TITLE).assertIsDisplayed()
    }

    private fun login() {
        compose.onNodeWithContentDescription("Имя пользователя или email").performTextInput("viewer")
        compose.onNodeWithContentDescription("Пароль").performTextInput("x")
        click("Войти")
    }

    private fun search() {
        click("Описание")
        compose.onNodeWithContentDescription("Описание фильма").performTextInput("космос")
        click("Найти фильм")
        await(TITLE)
    }

    private fun await(text: String) = compose.waitUntil(8000) { compose.onAllNodesWithText(text).fetchSemanticsNodes().isNotEmpty() }

    private fun click(text: String) = compose.onNodeWithText(text).performClick()

    private fun back() {
        compose.runOnUiThread { compose.activity.onBackPressedDispatcher.onBackPressed() }
        compose.waitForIdle()
    }

    private companion object {
        const val TITLE = "Сигнал с далёкой орбиты"
    }
}
