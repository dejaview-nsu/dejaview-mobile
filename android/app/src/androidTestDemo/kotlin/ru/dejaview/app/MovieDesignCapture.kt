package ru.dejaview.app

import android.os.ParcelFileDescriptor
import androidx.compose.ui.test.junit4.ComposeTestRule
import androidx.test.platform.app.InstrumentationRegistry

internal fun ComposeTestRule.captureMovieDesign(screen: String) {
    if (InstrumentationRegistry.getArguments().getString("captureMovieDesign") != "true") return
    waitForIdle()
    val automation = InstrumentationRegistry.getInstrumentation().uiAutomation
    val screenshot = automation.executeShellCommand("screencap -p /data/local/tmp/dejaview-movie-$screen.png")
    ParcelFileDescriptor.AutoCloseInputStream(screenshot).use { it.readBytes() }
}
