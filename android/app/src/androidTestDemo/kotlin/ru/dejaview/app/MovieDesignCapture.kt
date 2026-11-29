package ru.dejaview.app

import android.os.ParcelFileDescriptor
import androidx.test.platform.app.InstrumentationRegistry

internal fun captureMovieDesign(screen: String) {
    if (InstrumentationRegistry.getArguments().getString("captureMovieDesign") != "true") return
    val automation = InstrumentationRegistry.getInstrumentation().uiAutomation
    val screenshot = automation.executeShellCommand("screencap -p /data/local/tmp/dejaview-movie-$screen.png")
    ParcelFileDescriptor.AutoCloseInputStream(screenshot).use { it.readBytes() }
}
