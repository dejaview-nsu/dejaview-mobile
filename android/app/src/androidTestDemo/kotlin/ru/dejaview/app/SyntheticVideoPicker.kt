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
import androidx.core.app.ActivityOptionsCompat
import androidx.test.platform.app.InstrumentationRegistry
import ru.dejaview.core.ui.theme.DejaViewTheme

internal fun withSyntheticVideoPicker(
    activity: MainActivity,
    runTest: () -> Unit,
) {
    val instrumentation = InstrumentationRegistry.getInstrumentation()
    val resolver = activity.contentResolver
    val uri =
        requireNotNull(
            resolver.insert(
                MediaStore.Video.Media.EXTERNAL_CONTENT_URI,
                ContentValues().apply {
                    put(MediaStore.Video.Media.DISPLAY_NAME, "synthetic-empty-video-search.mp4")
                    put(MediaStore.Video.Media.MIME_TYPE, "video/mp4")
                    put(MediaStore.Video.Media.IS_PENDING, 1)
                },
            ),
        )
    try {
        // The demo backend returns an empty result for a clip shorter than one second.
        requireNotNull(resolver.openFileDescriptor(uri, "rw")).use {
            generateSyntheticVideo(it.fileDescriptor)
        }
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
                            check(contract is ActivityResultContracts.OpenDocument)
                            dispatchResult(requestCode, uri)
                        }
                    }
            }
        instrumentation.runOnMainSync {
            activity.setContent {
                CompositionLocalProvider(LocalActivityResultRegistryOwner provides picker) {
                    DejaViewTheme { AppNavHost(activity.searchModes, activity.searchServices, activity.sessions.controller) }
                }
            }
        }
        runTest()
    } finally {
        resolver.delete(uri, null, null)
    }
}
