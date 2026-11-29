package ru.dejaview.auth.presentation

import androidx.annotation.StringRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import ru.dejaview.core.ui.theme.DejaViewColors
import ru.dejaview.core.ui.theme.DejaViewShapes
import ru.dejaview.core.ui.theme.DejaViewType
import ru.dejaview.feature.auth.R

internal enum class AuthProvider(
    @get:StringRes val label: Int,
    val mark: String,
) {
    VK(R.string.auth_vk, "VK"),
    Yandex(R.string.auth_yandex, "Я"),
    Google(R.string.auth_google, "G"),
}

@Composable
internal fun ProviderButtons(
    enabled: Boolean,
    onProvider: (AuthProvider) -> Unit,
) {
    Row(
        Modifier.fillMaxWidth().padding(top = 40.dp, bottom = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        HorizontalDivider(Modifier.weight(1f), color = DejaViewColors.border)
        AuthHint(stringResource(R.string.auth_or))
        HorizontalDivider(Modifier.weight(1f), color = DejaViewColors.border)
    }
    val labelScale = LocalDensity.current.fontScale
    FlowRow(
        Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
        maxItemsInEachRow = if (labelScale > 1.6f) 1 else 3,
    ) {
        AuthProvider.entries.forEach { provider ->
            Surface(
                onClick = { onProvider(provider) },
                modifier = Modifier.widthIn(min = (92 * labelScale.coerceIn(1f, 1.5f)).dp).weight(1f),
                enabled = enabled,
                shape = DejaViewShapes.field,
                color = DejaViewColors.surface,
                border = BorderStroke(1.dp, DejaViewColors.border),
            ) {
                Row(
                    Modifier.padding(horizontal = 13.dp, vertical = 13.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    ProviderMark(provider)
                    Text(stringResource(provider.label), style = DejaViewType.bodySmallMedium.authWrap())
                }
            }
        }
    }
}

@Composable
internal fun ProviderMark(provider: AuthProvider) {
    Surface(color = DejaViewColors.text, contentColor = DejaViewColors.paperText, shape = CircleShape) {
        Box(Modifier.padding(4.dp), contentAlignment = Alignment.Center) {
            Text(provider.mark, style = DejaViewType.caption)
        }
    }
}

@Composable
internal fun CaptchaPrompt(
    enabled: Boolean,
    onCheck: () -> Unit,
) {
    Surface(color = DejaViewColors.text, contentColor = DejaViewColors.paperText, shape = DejaViewShapes.field) {
        Row(
            Modifier.fillMaxWidth().padding(end = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Checkbox(
                checked = false,
                onCheckedChange = { onCheck() },
                enabled = enabled,
                colors = CheckboxDefaults.colors(uncheckedColor = DejaViewColors.paperSecondaryText),
            )
            Text(stringResource(R.string.auth_robot), Modifier.weight(1f), style = DejaViewType.label.authWrap())
            Text(
                stringResource(if (enabled) R.string.auth_security_check else R.string.auth_challenge_unavailable),
                Modifier.weight(1f),
                style = DejaViewType.caption.authWrap(),
                color = DejaViewColors.paperSecondaryText,
            )
        }
    }
}
