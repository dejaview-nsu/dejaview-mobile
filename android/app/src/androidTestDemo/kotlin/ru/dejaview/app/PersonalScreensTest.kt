package ru.dejaview.app

import android.graphics.Bitmap
import android.view.inputmethod.InputMethodManager
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextReplacement
import androidx.test.platform.app.InstrumentationRegistry
import kotlinx.coroutines.runBlocking
import org.junit.Rule
import org.junit.Test
import ru.dejaview.auth.domain.LoginResult
import ru.dejaview.contracts.session.SessionState
import ru.dejaview.model.SearchCompletion
import ru.dejaview.model.SearchMode
import java.io.File
import java.time.Instant

class PersonalScreensTest {
    @get:Rule val compose = createAndroidComposeRule<MainActivity>()

    @Test
    fun switchesToWatchedAndShowsFigmaEmptyAction() {
        signIn()
        click("Мои фильмы")
        await("Просмотрено · 1")
        capture("library")
        click("Сортировка ⌄")
        await("По оценке: сначала лучшие")
        capture("sort")
        click("Сначала старые")
        click("Просмотрено · 1")
        compose.waitUntil(7000) { compose.onAllNodesWithContentDescription("Действия").fetchSemanticsNodes().size == 1 }
        compose.onNodeWithContentDescription("Действия").performClick()
        await("Убрать из «Просмотрено»")
        capture("actions")
        click("Убрать из «Просмотрено»")
        await("Пока ничего не просмотрено")
        compose.onNodeWithText("Пока ничего не просмотрено").assertIsDisplayed()
        capture("watched-empty")
        click("Открыть «Хочу посмотреть»")
        compose.onNode(hasText("Хочу посмотреть · 25") and hasClickAction()).assertIsSelected()
        click("Профиль")
        await(ACCOUNT)
    }

    @Test
    fun filtersHistoryAndClearsOnlyTheCurrentAccount() {
        val account = signIn()
        runBlocking {
            val history = compose.activity.searchServices.history
            history.record(
                SearchCompletion("synthetic-test-text", SearchMode.TEXT, emptyList(), "Синтетический запрос", Instant.now()),
                account.accountScope,
            )
            history.record(SearchCompletion("synthetic-test-film", SearchMode.VIDEO, emptyList(), "", Instant.now()), account.accountScope)
        }
        click("Профиль")
        click("История поиска")
        await("Поиск по видео")
        compose.onNode(hasScrollAction()).performScrollToNode(hasText("Синтетический запрос"))
        compose.onNodeWithText("Синтетический запрос").assertIsDisplayed()
        capture("history")
        click("Видео")
        compose.onNodeWithText("Синтетический запрос").assertDoesNotExist()
        compose.onNodeWithText("Поиск по видео").assertIsDisplayed()
        click("Очистить")
        await("История пока пуста.")
    }

    @Test
    fun opensCollectionsAndValidatesThePasswordForm() {
        signIn()
        click("Профиль")
        await("Отзывы")
        capture("profile")
        click("Отзывы")
        await("Мои отзывы · 0")
        capture("reviews")
        back()
        click("Средняя из 0 оценок")
        await("Мои оценки · 0")
        capture("ratings")
        back()
        compose.onNodeWithContentDescription("Настройки").performClick()
        capture("settings")
        click("Сменить пароль")
        await("Смена пароля")
        compose.onNodeWithContentDescription("Текущий пароль").performScrollTo().performTextReplacement("wrong")
        compose.onNodeWithContentDescription("Новый пароль").performScrollTo().performTextReplacement("Strong-123")
        compose.onNodeWithContentDescription("Повторите новый пароль").performScrollTo().performTextReplacement("Strong-123")
        compose.onNode(hasText("Сохранить пароль") and hasClickAction()).assertIsEnabled().performClick()
        await("Неверный текущий пароль")
        compose.runOnUiThread {
            val activity = compose.activity
            val keyboard = activity.getSystemService(InputMethodManager::class.java)
            keyboard.hideSoftInputFromWindow(activity.window.decorView.windowToken, 0)
        }
        capture("password")
    }

    private fun capture(name: String) {
        if (InstrumentationRegistry.getArguments().getString("capturePersonalScreens") != "true") return
        compose.waitForIdle()
        val automation = InstrumentationRegistry.getInstrumentation().uiAutomation
        automation.waitForIdle(300, 5_000)
        val image = automation.takeScreenshot()
        checkNotNull(image)
        File(compose.activity.filesDir, "personal-$name.png").outputStream().use {
            check(image.compress(Bitmap.CompressFormat.PNG, 100, it))
        }
        image.recycle()
    }

    private fun signIn() =
        runBlocking {
            val sessions = compose.activity.sessions
            sessions.controller.logout()
            check(sessions.login.login(ACCOUNT, "demo", null) == LoginResult.Success)
            sessions.reader.state.value as SessionState.Authenticated
        }

    private fun click(text: String) = compose.onNode(hasText(text) and hasClickAction()).performClick()

    private fun await(text: String) = compose.waitUntil(7000) { compose.onAllNodesWithText(text).fetchSemanticsNodes().isNotEmpty() }

    private fun back() = compose.onNodeWithContentDescription("Назад").performClick()

    private companion object {
        const val ACCOUNT = "synthetic_viewer"
    }
}
