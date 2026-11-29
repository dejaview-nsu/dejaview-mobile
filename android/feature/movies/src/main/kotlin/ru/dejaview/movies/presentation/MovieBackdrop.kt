package ru.dejaview.movies.presentation

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import ru.dejaview.core.ui.theme.DejaViewColors
import ru.dejaview.core.ui.theme.DejaViewShapes

@Composable
internal fun MovieBackdrop(url: String?) {
    Box(
        Modifier
            .fillMaxWidth()
            .height(232.dp)
            .clip(DejaViewShapes.card)
            .background(DejaViewColors.elevated),
    ) {
        url.httpsArtwork()?.let { poster ->
            AsyncImage(poster, null, Modifier.matchParentSize(), contentScale = ContentScale.Crop)
        }
        Box(
            Modifier.matchParentSize().background(
                Brush.verticalGradient(listOf(DejaViewColors.scrim.copy(alpha = 0.2f), DejaViewColors.background)),
            ),
        )
    }
}
