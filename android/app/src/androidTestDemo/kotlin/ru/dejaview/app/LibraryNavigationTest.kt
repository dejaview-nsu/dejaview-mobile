package ru.dejaview.app

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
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
    fun resultBookmarkSurvivesLoginAndAppearsInTheProfileList() {
        click("Описание")
        compose.onNodeWithContentDescription("Описание фильма").performTextInput("поезд космос")
        click("Найти фильм")
        await(FILM)
        compose.onNodeWithContentDescription("Хочу посмотреть").performClick()
        compose.onNodeWithContentDescription("Почта или имя пользователя").performTextInput("viewer")
        compose.onNodeWithContentDescription("Пароль").performTextInput("x")
        click("Войти")
        await("Список обновлён")
        awaitDescription("В списке")
        compose.onNodeWithContentDescription("В списке").performClick()
        await("Отменить")
        click("Отменить")
        awaitDescription("В списке")
        repeat(2) { back() }
        click("Профиль")
        click("Мои фильмы")
        await(FILM)
        compose.onNodeWithText(FILM).assertIsDisplayed()
        click(FILM)
        await("The Last Night Train · 2023")
        back()
        await(FILM)
        compose.onNodeWithText(FILM).assertIsDisplayed()
    }

    private fun await(text: String) = compose.waitUntil(5000) { compose.onAllNodesWithText(text).fetchSemanticsNodes().isNotEmpty() }

    private fun awaitDescription(label: String) =
        compose.waitUntil(5000) { compose.onAllNodesWithContentDescription(label).fetchSemanticsNodes().isNotEmpty() }

    private fun click(text: String) = compose.onNodeWithText(text).performClick()

    private fun back() {
        compose.runOnUiThread { compose.activity.onBackPressedDispatcher.onBackPressed() }
        compose.waitForIdle()
    }

    private companion object {
        const val FILM = "Последний ночной поезд"
    }
}
