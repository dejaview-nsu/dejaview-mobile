package ru.dejaview.app

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import ru.dejaview.auth.domain.LoginResult
import ru.dejaview.contracts.session.SessionState

class ImageSourceFlowTest {
    @get:Rule
    val compose = createAndroidComposeRule<MainActivity>()

    @Test
    fun authenticatedFrameSearchShowsTheThreeDesignedSourcesAndCanBeDismissed() {
        val sessions = compose.activity.sessions
        compose.waitUntil { sessions.reader.state.value != SessionState.Initializing }
        assertEquals(LoginResult.Success, runBlocking { sessions.login.login("viewer", "x", null) })
        try {
            compose.onNodeWithText("Кадр").performClick()
            compose.onNodeWithText("Откуда взять кадр?").assertIsDisplayed()
            compose.onNodeWithText("Галерея").assertIsDisplayed()
            compose.onNodeWithText("Камера").assertIsDisplayed()
            compose.onNodeWithText("Вставить из буфера").assertIsDisplayed()
            compose.onNodeWithText("Отмена").performClick()
            compose.onNodeWithText("Описание").assertIsDisplayed()
        } finally {
            runBlocking { sessions.controller.logout() }
        }
    }
}
