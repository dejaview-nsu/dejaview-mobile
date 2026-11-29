package ru.dejaview.app

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import kotlinx.coroutines.runBlocking
import org.junit.Before
import org.junit.Rule
import org.junit.Test

class AccountRecoveryTest {
    @get:Rule val compose = createAndroidComposeRule<MainActivity>()

    @Before fun login() {
        runBlocking {
            compose.activity.sessions.controller
                .logout()
        }
        compose.waitUntil(10_000) {
            compose.onAllNodes(hasText("Войти или создать аккаунт") or hasText("Войти")).fetchSemanticsNodes().isNotEmpty()
        }
        if (compose.onAllNodes(hasText("Войти или создать аккаунт")).fetchSemanticsNodes().isNotEmpty()) {
            click("Войти или создать аккаунт")
        } else {
            await("Войти")
            click("Войти")
        }
        await("С возвращением")
    }

    @Test fun resetOpensNewPasswordAndSignsInAfterMatchingEntries() {
        requestReset("demo_viewer")
        await("Придумайте новый пароль")
        type("Новый пароль", "Cinema!2000")
        type("Повторите пароль", "Cinema!2000")
        click("Сохранить и войти")
        await("Описание")
        compose.onNodeWithText("Описание").assertIsDisplayed()
    }

    @Test fun expiredResetLinkShowsRecoveryInstructions() {
        requestReset("expired")
        await("Срок действия ссылки истёк")
        compose.onNodeWithText("Срок действия ссылки истёк").assertIsDisplayed()
        click("На главную")
        await("Описание")
        compose.onNodeWithText("Описание").assertIsDisplayed()
    }

    @Test fun providerDetailsAndExistingAccountCanReturnToLogin() {
        click("VK ID")
        await("Заполните пару полей")
        compose.onNodeWithContentDescription("Закрыть").performScrollTo().performClick()
        click("Яндекс")
        await("Аккаунт уже есть")
        compose.onNodeWithContentDescription("Закрыть").performScrollTo().performClick()
        await("С возвращением")
    }

    private fun requestReset(login: String) {
        click("Забыли пароль?")
        type("Имя пользователя или email", login)
        click("Отправить ссылку")
        await("Проверьте почту")
        click("Открыть почту")
    }

    private fun type(
        label: String,
        value: String,
    ) {
        compose.onNodeWithContentDescription(label).performScrollTo().performTextInput(value)
    }

    private fun click(text: String) {
        compose.onNodeWithText(text).performScrollTo().performClick()
    }

    private fun await(text: String) {
        compose.waitUntil(10_000) { compose.onAllNodes(hasText(text)).fetchSemanticsNodes().isNotEmpty() }
    }
}
