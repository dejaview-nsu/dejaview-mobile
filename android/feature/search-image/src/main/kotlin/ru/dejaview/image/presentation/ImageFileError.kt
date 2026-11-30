package ru.dejaview.image.presentation

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import ru.dejaview.core.ui.components.PrimaryButton
import ru.dejaview.core.ui.components.ScreenHeader
import ru.dejaview.core.ui.components.ScreenLayout
import ru.dejaview.core.ui.theme.DejaViewColors
import ru.dejaview.core.ui.theme.DejaViewShapes
import ru.dejaview.core.ui.theme.DejaViewType
import ru.dejaview.feature.searchimage.R
import ru.dejaview.core.ui.R as CoreR

@Composable
internal fun ImageFileError(
    message: String,
    onPick: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier,
) {
    ScreenLayout(
        modifier,
        header = { ScreenHeader(stringResource(R.string.image_title), onBack) },
        contentAlignment = Alignment.TopCenter,
        actions = {
            PrimaryButton(stringResource(CoreR.string.dv_choose_file), onPick, Modifier.fillMaxWidth())
            PrimaryButton(stringResource(R.string.image_submit), {}, Modifier.fillMaxWidth(), enabled = false)
        },
    ) {
        Box(Modifier.fillMaxWidth().heightIn(min = 360.dp), contentAlignment = Alignment.Center) {
            Canvas(Modifier.matchParentSize()) {
                drawRoundRect(
                    color = DejaViewColors.error.copy(alpha = .35f),
                    cornerRadius = CornerRadius(22.dp.toPx()),
                    style = Stroke(1.5.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(5.dp.toPx(), 4.dp.toPx()))),
                )
            }
            Column(
                Modifier.padding(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Surface(shape = DejaViewShapes.card, color = DejaViewColors.error.copy(alpha = .14f)) {
                    Icon(
                        painterResource(CoreR.drawable.dv_state_error),
                        null,
                        Modifier.size(64.dp).padding(17.dp),
                        tint = DejaViewColors.error,
                    )
                }
                Text(message, style = DejaViewType.bodySmall, color = DejaViewColors.error, textAlign = TextAlign.Center)
            }
        }
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = DejaViewShapes.field,
            color = DejaViewColors.surface,
        ) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(stringResource(R.string.image_formats_error), style = DejaViewType.bodySmallMedium)
                Text(stringResource(R.string.image_screenshot_hint), style = DejaViewType.bodySmall, color = DejaViewColors.secondaryText)
            }
        }
    }
}
