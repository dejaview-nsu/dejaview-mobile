package ru.dejaview.core.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.dp
import ru.dejaview.core.ui.theme.DejaViewColors
import ru.dejaview.core.ui.theme.DejaViewType

@Composable
fun EmptyResultArtwork(question: Boolean) {
    Box(contentAlignment = Alignment.TopEnd) {
        FilmStatusArtwork(empty = true, question = question)
        if (question) {
            val density = LocalDensity.current
            Text(
                "?",
                modifier = Modifier.width(100.dp).clearAndSetSemantics {},
                style = with(density) { DejaViewType.display.copy(fontSize = 46.dp.toSp(), lineHeight = 72.dp.toSp()) },
                color = DejaViewColors.accent,
                textAlign = androidx.compose.ui.text.style.TextAlign.Center,
            )
        }
    }
}

@Composable
internal fun FilmStatusArtwork(
    empty: Boolean,
    question: Boolean = false,
) {
    Canvas(Modifier.width(if (empty) 140.dp else 224.dp).height(if (empty) 124.dp else 96.dp)) {
        val radius = CornerRadius((if (empty) 26.dp else 9.dp).toPx())
        if (empty) {
            val card = Size(size.width * 5f / 7, size.height * 25f / 31)
            val front = Offset(size.width - card.width, 0f)
            drawRoundRect(DejaViewColors.strongBorder, Offset(0f, size.height - card.height), card, radius, style = Stroke(2.dp.toPx()))
            drawRoundRect(DejaViewColors.surface, front, card, radius)
            drawRoundRect(
                DejaViewColors.accent,
                front,
                card,
                radius,
                style = Stroke(2.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(6.dp.toPx(), 4.dp.toPx()))),
            )
            repeat(if (question) 0 else 3) { line ->
                val start = Offset(front.x + card.width * .26f, card.height * (.32f + line * .12f))
                drawLine(
                    DejaViewColors.accent,
                    start,
                    start.copy(x = start.x + card.width * (.48f - line * .12f)),
                    strokeWidth = 2.dp.toPx(),
                )
            }
        } else {
            val width = size.width / 6
            repeat(5) { index ->
                val left = index * (size.width - width) / 4
                val topLeft = Offset(left, 0f)
                val frame = Size(width, size.height)
                drawRoundRect(if (index == 2) DejaViewColors.accentTint else DejaViewColors.surface, topLeft, frame, radius)
                if (index == 2) drawRoundRect(DejaViewColors.accent, topLeft, frame, radius, style = Stroke(1.25.dp.toPx()))
            }
        }
    }
}
