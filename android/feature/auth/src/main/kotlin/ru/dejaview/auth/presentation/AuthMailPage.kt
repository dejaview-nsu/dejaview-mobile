package ru.dejaview.auth.presentation

import android.content.ActivityNotFoundException
import android.content.Intent
import androidx.annotation.DrawableRes
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import ru.dejaview.core.ui.theme.DejaViewColors
import ru.dejaview.core.ui.theme.DejaViewShapes
import ru.dejaview.core.ui.theme.DejaViewType

@Composable
internal fun AuthMailPage(
    title: String,
    body: String,
    note: String?,
    @DrawableRes icon: Int,
    onBack: () -> Unit,
    expired: Boolean = false,
    content: @Composable ColumnScope.() -> Unit,
) {
    AuthPage(onBack, close = expired) {
        Spacer(Modifier.weight(1f))
        Column(
            Modifier.fillMaxWidth().padding(horizontal = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            MailArtwork(icon, expired)
            Spacer(Modifier.size(4.dp))
            Text(title, style = DejaViewType.heading.authWrap(), textAlign = TextAlign.Center)
            Text(body, color = DejaViewColors.secondaryText, style = DejaViewType.body.authWrap(), textAlign = TextAlign.Center)
            note?.let {
                Text(it, color = DejaViewColors.mutedText, style = DejaViewType.bodySmall.authWrap(), textAlign = TextAlign.Center)
            }
        }
        Spacer(Modifier.weight(1f))
        Column(Modifier.fillMaxWidth().padding(top = 24.dp), verticalArrangement = Arrangement.spacedBy(12.dp), content = content)
    }
}

@Composable
private fun MailArtwork(
    @DrawableRes icon: Int,
    expired: Boolean,
) {
    Box(Modifier.size(132.dp, 130.dp)) {
        Box(Modifier.align(Alignment.BottomStart).size(112.dp).border(2.dp, DejaViewColors.strongBorder, DejaViewShapes.sheet))
        Box(Modifier.align(Alignment.TopEnd).size(112.dp), contentAlignment = Alignment.Center) {
            if (expired) {
                Canvas(Modifier.matchParentSize()) {
                    drawRoundRect(
                        DejaViewColors.accent,
                        cornerRadius = CornerRadius(28.dp.toPx()),
                        style = Stroke(2.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(5.dp.toPx(), 5.dp.toPx()))),
                    )
                }
            } else {
                Box(Modifier.matchParentSize().background(DejaViewColors.paper, DejaViewShapes.sheet))
            }
            AuthIcon(icon, Modifier.size(44.dp), if (expired) DejaViewColors.accent else DejaViewColors.paperText)
        }
    }
}

@Composable
internal fun openMailAction(onUnavailable: () -> Unit): () -> Unit {
    val context = LocalContext.current
    return {
        try {
            context.startActivity(Intent.makeMainSelectorActivity(Intent.ACTION_MAIN, Intent.CATEGORY_APP_EMAIL))
        } catch (_: ActivityNotFoundException) {
            onUnavailable()
        }
    }
}
