package ru.dejaview.image.presentation

import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import coil3.compose.AsyncImage
import coil3.request.CachePolicy
import coil3.request.ImageRequest
import ru.dejaview.core.ui.theme.DejaViewColors
import ru.dejaview.core.ui.theme.DejaViewShapes
import ru.dejaview.feature.searchimage.R

@Composable
internal fun ImagePreview(uri: Uri) {
    val context = LocalContext.current
    val request =
        remember(context, uri) {
            ImageRequest
                .Builder(context)
                .data(uri)
                .diskCachePolicy(CachePolicy.DISABLED)
                .memoryCachePolicy(CachePolicy.DISABLED)
                .build()
        }
    AsyncImage(
        model = request,
        contentDescription = stringResource(R.string.image_preview),
        contentScale = ContentScale.Fit,
        modifier =
            Modifier
                .fillMaxWidth()
                .aspectRatio(372f / 400f)
                .clip(DejaViewShapes.card)
                .background(DejaViewColors.surface),
    )
}
