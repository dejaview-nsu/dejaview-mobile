package ru.dejaview.auth.presentation

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.style.Hyphens
import androidx.compose.ui.text.style.LineBreak
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import ru.dejaview.core.ui.theme.DejaViewColors
import ru.dejaview.core.ui.theme.DejaViewType
import ru.dejaview.feature.auth.R
import ru.dejaview.core.ui.R as UiR

internal fun TextStyle.authWrap() = copy(lineBreak = LineBreak.Paragraph, hyphens = Hyphens.None)

@Composable
internal fun AuthPage(
    onBack: () -> Unit,
    title: String? = null,
    close: Boolean = false,
    content: @Composable ColumnScope.() -> Unit,
) {
    BoxWithConstraints(Modifier.fillMaxSize().imePadding()) {
        Column(
            Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .heightIn(min = maxHeight)
                .padding(bottom = 32.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) {
                    Icon(
                        painterResource(if (close) UiR.drawable.dv_close else UiR.drawable.dv_back),
                        stringResource(if (close) R.string.auth_close else R.string.auth_back),
                        Modifier.size(24.dp),
                    )
                }
                title?.let { Text(it, style = DejaViewType.title.authWrap()) }
            }
            Spacer(Modifier.size(12.dp))
            content()
        }
    }
}

@Composable
internal fun AuthHeading(
    title: String,
    description: String,
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(title, Modifier.semantics { heading() }, style = DejaViewType.heading.authWrap())
        Text(description, color = DejaViewColors.secondaryText, style = DejaViewType.body.authWrap())
    }
}

@Composable
internal fun AuthIcon(
    @DrawableRes icon: Int,
    modifier: Modifier = Modifier,
    tint: Color = DejaViewColors.accent,
) {
    Icon(painterResource(icon), null, modifier, tint = tint)
}

@Composable
internal fun AccountPrompt(
    @StringRes prompt: Int,
    @StringRes action: Int,
    enabled: Boolean,
    onClick: () -> Unit,
) {
    val prefix = stringResource(prompt)
    val label = stringResource(action)
    TextButton(onClick = onClick, enabled = enabled, modifier = Modifier.fillMaxWidth().padding(top = 8.dp)) {
        Text(
            buildAnnotatedString {
                withStyle(SpanStyle(color = DejaViewColors.secondaryText)) { append(prefix) }
                append(" ")
                withStyle(SpanStyle(color = DejaViewColors.accent, fontWeight = DejaViewType.label.fontWeight)) { append(label) }
            },
            textAlign = TextAlign.Center,
            style = DejaViewType.body.authWrap(),
        )
    }
}
