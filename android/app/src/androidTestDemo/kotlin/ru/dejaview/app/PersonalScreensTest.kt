package ru.dejaview.app

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextReplacement
import kotlinx.coroutines.runBlocking
import org.junit.Rule
import org.junit.Test
import ru.dejaview.auth.domain.LoginResult
import ru.dejaview.contracts.session.SessionState
import ru.dejaview.model.RequestId
import ru.dejaview.model.SearchCompletion
import ru.dejaview.model.SearchMode
import java.time.Instant

class PersonalScreensTest {
    @get:Rule val compose = createAndroidComposeRule<MainActivity>()

    @Test
    fun switchesToWatchedAndShowsFigmaEmptyAction() {
        signIn()
        click("Мои фильмы")
        await("Просмотрено · 0")
        click("Просмотрено · 0")
        await("Пока ничего не просмотрено")
        compose.onNodeWithText("Пока ничего не просмотрено").assertIsDisplayed()
        click("Открыть «Хочу посмотреть»")
        await("Список пока пуст")
        click("Профиль")
        await(ACCOUNT)
    }

    @Test
    fun filtersHistoryAndClearsOnlyTheCurrentAccount() {
        val account = signIn()
        runBlocking {
            val history = compose.activity.searchServices.history
            history.record(SearchCompletion(RequestId("synthetic-test-text"), SearchMode.TEXT, emptyList(), "Синтетический запрос", Instant.now()), account.accountScope)
            history.record(SearchCompletion(RequestId("synthetic-test-film"), SearchMode.VIDEO, emptyList(), "", Instant.now()), account.accountScope)
        }
        click("Профиль")
        click("История поиска")
        await("Синтетический запрос")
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
        click("Отзывы")
        await("Мои отзывы · 0")
        back()
        click("Средняя из 0 оценок")
        await("Мои оценки · 0")
        back()
        compose.onNodeWithContentDescription("Настройки").performClick()
        click("Сменить пароль")
        await("Смена пароля")
        compose.onNodeWithContentDescription("Текущий пароль").performScrollTo().performTextReplacement("wrong")
        compose.onNodeWithContentDescription("Новый пароль").performScrollTo().performTextReplacement("Strong-123")
        compose.onNodeWithContentDescription("Повторите новый пароль").performScrollTo().performTextReplacement("Strong-123")
        compose.onNode(hasText("Сохранить пароль") and hasClickAction()).assertIsEnabled().performClick()
        await("Неверный текущий пароль")
    }

    private fun signIn() = runBlocking {
        val sessions = compose.activity.sessions
        sessions.controller.logout()
        check(sessions.login.login(ACCOUNT, "demo", null) == LoginResult.Success)
        sessions.reader.state.value as SessionState.Authenticated
    }

    private fun click(text: String) = compose.onNode(hasText(text) and hasClickAction()).performScrollTo().performClick()
    private fun await(text: String) = compose.waitUntil(7000) { compose.onAllNodesWithText(text).fetchSemanticsNodes().isNotEmpty() }
    private fun back() = compose.onNodeWithContentDescription("Назад").performClick()

    private companion object {
        const val ACCOUNT = "synthetic_viewer"
    }
}
