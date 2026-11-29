package ru.dejaview.core.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.painterResource
import ru.dejaview.core.ui.R
import ru.dejaview.core.ui.theme.DejaViewColors

@Composable
fun DejaViewMark(
    modifier: Modifier = Modifier,
    outlineReveal: Float = 1f,
    frameReveal: Float = 1f,
    playReveal: Float = 1f,
) {
    if (outlineReveal == 1f && frameReveal == 1f && playReveal == 1f) {
        Image(painterResource(R.drawable.dv_mark), contentDescription = null, modifier = modifier)
        return
    }
    Canvas(modifier) {
        val unit = size.minDimension
        drawRoundRect(
            color = DejaViewColors.text,
            topLeft = Offset(unit * .0625f, unit * .25f),
            size = Size(unit * .625f * outlineReveal, unit * .625f),
            cornerRadius = CornerRadius(unit * .1875f),
            style = Stroke(unit * .0546875f),
            alpha = outlineReveal,
        )
        drawRoundRect(
            color = DejaViewColors.accent,
            topLeft = Offset(unit * (.3125f - .18f * (1f - frameReveal)), unit * .0625f),
            size = Size(unit * .625f, unit * .625f),
            cornerRadius = CornerRadius(unit * .15625f),
            alpha = frameReveal,
        )
        drawPath(
            Path().apply {
                moveTo(unit * .546875f, unit * .25f)
                lineTo(unit * .546875f, unit * .50f)
                lineTo(unit * .734375f, unit * .375f)
                close()
            },
            color = DejaViewColors.onAccent,
            alpha = playReveal,
        )
    }
}
