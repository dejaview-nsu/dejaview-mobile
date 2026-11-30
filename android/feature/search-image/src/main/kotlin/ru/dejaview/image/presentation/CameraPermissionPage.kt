package ru.dejaview.image.presentation

import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import ru.dejaview.core.ui.components.FeedbackKind
import ru.dejaview.core.ui.components.SearchStatusPage
import ru.dejaview.feature.searchimage.R

@Composable
internal fun CameraPermissionPage(
    onPick: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier,
) {
    val context = LocalContext.current
    SearchStatusPage(
        FeedbackKind.Camera,
        stringResource(R.string.image_title),
        onPrimary = {
            val uri = Uri.fromParts("package", context.packageName, null)
            context.startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, uri))
        },
        onSecondary = onPick,
        modifier = modifier,
        onBack = onClose,
        secondary = stringResource(R.string.image_pick_gallery),
        formats = stringResource(R.string.image_formats),
    )
}
