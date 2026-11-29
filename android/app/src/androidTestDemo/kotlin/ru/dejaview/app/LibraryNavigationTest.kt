package ru.dejaview.app

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import kotlinx.coroutines.runBlocking
import org.junit.Before
import org.junit.Rule
import org.junit.Test

class LibraryNavigationTest {
    @get:Rule val compose = createAndroidComposeRule<MainActivity>()

    @Before
    fun guest() {
        runBlocking {
            compose.activity.sessions.controller
                .logout()
        }
    }

    @Test
    fun resultMembershipSurvivesLoginAndAppearsInTheProfileList() {
        click("Описание")
        compose.onNodeWithContentDescription("Описание фильма").performTextInput("космос")
        click("Найти фильм")
        await("Сигнал с далёкой орбиты")
        click("Просмотрено")
        compose.onNodeWithContentDescription("Почта или имя пользователя").performTextInput("viewer")
        compose.onNodeWithContentDescription("Пароль").performTextInput("x")
        click("Войти")
        await("Список обновлён")
        repeat(2) { back() }
        click("Профиль")
        click("Мои фильмы")
        click("Просмотрено")
        await("Мои фильмы")
        compose.onNodeWithText("Сигнал с далёкой орбиты").assertIsDisplayed()
        click("Сигнал с далёкой орбиты")
        await("Signal from a Distant Orbit · 2024 · 12+ · 1 ч 52 мин")
        back()
        compose.onNodeWithText("Сигнал с далёкой орбиты").assertIsDisplayed()
        click("Отменить")
        compose.waitUntil(5000) { compose.onAllNodesWithText("Сигнал с далёкой орбиты").fetchSemanticsNodes().isEmpty() }
    }

    private fun await(text: String) = compose.waitUntil(5000) { compose.onAllNodesWithText(text).fetchSemanticsNodes().isNotEmpty() }

    private fun click(text: String) = compose.onNodeWithText(text).performClick()

    private fun back() {
        compose.runOnUiThread { compose.activity.onBackPressedDispatcher.onBackPressed() }
        compose.waitForIdle()
    }
}
