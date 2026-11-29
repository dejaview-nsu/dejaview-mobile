package ru.dejaview.image.presentation

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import coil3.request.CachePolicy
import coil3.request.ImageRequest
import ru.dejaview.feature.searchimage.R
import java.io.File

@Composable
internal fun ImagePreview(file: File) {
    val context = LocalContext.current
    val request =
        remember(context, file) {
            ImageRequest
                .Builder(context)
                .data(file)
                .diskCachePolicy(CachePolicy.DISABLED)
                .memoryCachePolicy(CachePolicy.DISABLED)
                .build()
        }
    AsyncImage(
        model = request,
        contentDescription = stringResource(R.string.image_preview),
        contentScale = ContentScale.Fit,
        modifier = Modifier.fillMaxWidth().height(230.dp),
    )
}
