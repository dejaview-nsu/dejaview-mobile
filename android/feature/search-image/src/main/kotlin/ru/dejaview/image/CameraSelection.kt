package ru.dejaview.image

import android.Manifest
import android.content.ActivityNotFoundException
import android.content.pm.PackageManager
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.LifecycleResumeEffect
import ru.dejaview.feature.searchimage.R
import ru.dejaview.image.presentation.ImageViewModel
import java.io.IOException

internal data class CameraSelection(
    val denied: Boolean,
    val open: () -> Unit,
    val clearDenial: () -> Unit,
)

@Composable
internal fun rememberCameraSelection(
    model: ImageViewModel,
    onCancelled: () -> Unit,
): CameraSelection {
    val context = LocalContext.current
    val capture = remember(context) { ImageCapture(context) }
    var denied by rememberSaveable { mutableStateOf(false) }
    var pending by rememberSaveable { mutableStateOf<String?>(null) }
    val takePicture =
        rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { captured ->
            val name = pending ?: return@rememberLauncherForActivityResult
            pending = null
            if (captured) {
                model.pick(capture.uri(name).toString()).invokeOnCompletion { capture.delete(name) }
            } else {
                capture.delete(name)
                onCancelled()
            }
        }
    val openCamera: () -> Unit = {
        if (pending == null) {
            val name =
                try {
                    capture.create()
                } catch (_: IOException) {
                    null
                }
            if (name != null) {
                pending = name
                try {
                    takePicture.launch(capture.uri(name))
                } catch (_: ActivityNotFoundException) {
                    capture.delete(name)
                    pending = null
                }
            }
            if (pending == null) {
                Toast.makeText(context, R.string.image_camera_unavailable, Toast.LENGTH_SHORT).show()
                onCancelled()
            }
        }
    }
    val permission =
        rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
            denied = !granted
            if (granted) openCamera()
        }
    val hasPermission = { context.checkSelfPermission(Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED }
    LifecycleResumeEffect(context) {
        if (denied && hasPermission()) {
            denied = false
            onCancelled()
        }
        onPauseOrDispose {}
    }
    return CameraSelection(
        denied,
        open = { if (hasPermission()) openCamera() else permission.launch(Manifest.permission.CAMERA) },
        clearDenial = { denied = false },
    )
}
