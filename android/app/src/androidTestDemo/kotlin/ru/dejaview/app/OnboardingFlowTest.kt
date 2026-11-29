package ru.dejaview.app

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isToggleable
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.test.core.app.ActivityScenario
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class OnboardingFlowTest {
    @get:Rule val compose = createEmptyComposeRule()

    @Test
    fun firstLaunchOpensOnboardingAndAuthThenLaterLaunchOpensHomeAfterSplash() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val preferences = context.getSharedPreferences(STARTUP_PREFERENCES, Context.MODE_PRIVATE)
        preferences.edit().remove(INTRODUCTION_STARTED).commit()
        try {
            ActivityScenario.launch(MainActivity::class.java).use { scenario ->
                scenario.onActivity { activity -> kotlinx.coroutines.runBlocking { activity.sessions.controller.logout() } }
                awaitText("Видели кусочек фильма? Найдём целиком")
                compose.onNodeWithText("Войти или создать аккаунт").performScrollTo().performClick()
                awaitText("С возвращением")
                compose.onNodeWithText("Зарегистрироваться", substring = true).performScrollTo().performClick()
                compose.onNodeWithText("Регистрация").assertIsDisplayed()
                for ((label, value) in listOf(
                    "Имя пользователя" to "viewer_demo",
                    "Почта" to "viewer@example.test",
                    "Год рождения" to "1998",
                    "Пароль" to "Cinema!2000",
                )) {
                    compose.onNodeWithContentDescription(label).performScrollTo().performTextInput(value)
                }
                compose.onNode(isToggleable()).performScrollTo().performClick()
                compose.onNode(hasText("Создать аккаунт") and hasClickAction()).performScrollTo().performClick()
                awaitText("Проверьте почту")
                compose.onNodeWithText("Открыть почту").performScrollTo().performClick()
                compose.onNodeWithText("Подтвердить").performScrollTo().performClick()
                awaitText("Описание")
                assertTrue(preferences.getBoolean(INTRODUCTION_STARTED, false))
            }
            compose.mainClock.autoAdvance = false
            ActivityScenario.launch(MainActivity::class.java).use {
                compose.onNodeWithText(context.getString(R.string.splash_credit)).assertIsDisplayed()
                compose.onNodeWithText("Описание").assertDoesNotExist()
                compose.mainClock.autoAdvance = true
                awaitText("Описание")
                compose.onNodeWithText("Описание").assertIsDisplayed()
                compose.onNodeWithText("Видели кусочек фильма? Найдём целиком").assertDoesNotExist()
            }
        } finally {
            compose.mainClock.autoAdvance = true
            preferences.edit().putBoolean(INTRODUCTION_STARTED, true).commit()
        }
    }

    private fun awaitText(text: String) {
        compose.waitUntil(10_000) { compose.onAllNodes(hasText(text)).fetchSemanticsNodes().isNotEmpty() }
    }
}
