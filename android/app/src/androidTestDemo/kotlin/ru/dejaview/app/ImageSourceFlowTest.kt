package ru.dejaview.app

import android.content.ContentValues
import android.provider.MediaStore
import androidx.activity.compose.LocalActivityResultRegistryOwner
import androidx.activity.compose.setContent
import androidx.activity.result.ActivityResultRegistry
import androidx.activity.result.ActivityResultRegistryOwner
import androidx.activity.result.contract.ActivityResultContract
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.core.app.ActivityOptionsCompat
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import ru.dejaview.auth.domain.LoginResult
import ru.dejaview.contracts.session.SessionState
import ru.dejaview.core.ui.theme.DejaViewTheme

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

    @Test
    fun rejectedImageShowsItsMetadataAndAllowsReplacement() {
        val activity = compose.activity
        val sessions = activity.sessions
        compose.waitUntil { sessions.reader.state.value != SessionState.Initializing }
        assertEquals(LoginResult.Success, runBlocking { sessions.login.login("viewer", "x", null) })
        val resolver = activity.contentResolver
        val uri =
            requireNotNull(
                resolver.insert(
                    MediaStore.Images.Media.EXTERNAL_CONTENT_URI,
                    ContentValues().apply {
                        put(MediaStore.Images.Media.DISPLAY_NAME, "synthetic-invalid-image.png")
                        put(MediaStore.Images.Media.MIME_TYPE, "image/png")
                        put(MediaStore.Images.Media.IS_PENDING, 1)
                    },
                ),
            )
        try {
            requireNotNull(resolver.openOutputStream(uri)).use { it.write("invalid image".encodeToByteArray()) }
            val picker =
                object : ActivityResultRegistryOwner {
                    override val activityResultRegistry =
                        object : ActivityResultRegistry() {
                            override fun <I, O> onLaunch(
                                requestCode: Int,
                                contract: ActivityResultContract<I, O>,
                                input: I,
                                options: ActivityOptionsCompat?,
                            ) {
                                check(contract is ActivityResultContracts.PickVisualMedia)
                                dispatchResult(requestCode, uri)
                            }
                        }
                }
            compose.runOnUiThread {
                activity.setContent {
                    CompositionLocalProvider(LocalActivityResultRegistryOwner provides picker) {
                        DejaViewTheme { AppNavHost(activity.searchModes, activity.searchServices, sessions.controller) }
                    }
                }
            }
            compose.waitUntil(8000) { compose.onAllNodesWithText("Кадр").fetchSemanticsNodes().isNotEmpty() }
            compose.onNodeWithText("Кадр").performClick()
            compose.onNodeWithText("Галерея").performClick()
            compose.waitUntil(8000) {
                compose.onAllNodesWithText("synthetic-invalid-image.png", substring = true).fetchSemanticsNodes().isNotEmpty()
            }
            compose.captureMovieDesign("invalid-image")
            compose.onNodeWithText("Найти фильм").assertIsNotEnabled()
            compose.onNodeWithText("Выбрать другой файл").performClick()
            compose.onNodeWithText("Галерея").assertIsDisplayed()
            compose.onNodeWithText("Отмена").performClick()
            compose.onNodeWithContentDescription("Назад").performClick()
            compose.onNodeWithText("Описание").assertIsDisplayed()
        } finally {
            resolver.delete(uri, null, null)
            runBlocking { sessions.controller.logout() }
        }
    }
}
