package ru.dejaview.movies.presentation

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.unit.dp

internal val MoviePosterColor = Color(0xFF2B3A40)

@Composable
internal fun MovieBackdrop() {
    Canvas(Modifier.fillMaxWidth().height(300.dp)) {
        clipRect {
            drawRect(Color(0xFF1D282C))
            drawRoundRect(
                color = Color(0xFF243338),
                topLeft = Offset(-40.dp.toPx(), 150.dp.toPx()),
                size = Size(size.width + 88.dp.toPx(), 260.dp.toPx()),
                cornerRadius = CornerRadius(50.dp.toPx()),
            )
            drawCircle(
                color = Color(0xFFCCA85F),
                radius = 33.5.dp.toPx(),
                center = Offset(size.width - 95.dp.toPx(), 95.dp.toPx()),
                style = Stroke(3.dp.toPx()),
            )
        }
    }
}
