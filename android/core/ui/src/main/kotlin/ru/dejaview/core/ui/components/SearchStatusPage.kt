package ru.dejaview.core.ui.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import ru.dejaview.core.ui.R
import ru.dejaview.core.ui.theme.DejaViewColors
import ru.dejaview.core.ui.theme.DejaViewType

val LocalSearchHomeAction = staticCompositionLocalOf<(() -> Unit)?> { null }

@Composable
fun SearchStatusPage(
    kind: FeedbackKind,
    header: String,
    onPrimary: () -> Unit,
    onSecondary: () -> Unit,
    modifier: Modifier = Modifier,
    onBack: () -> Unit = onSecondary,
    primaryEnabled: Boolean = true,
    title: String = stringResource(kind.title),
    message: String = stringResource(kind.message),
    primary: String = stringResource(kind.action),
    secondary: String = stringResource(R.string.dv_search_home),
    intro: (@Composable () -> Unit)? = null,
    details: (@Composable () -> Unit)? = null,
    formats: String? = null,
    close: Boolean = kind != FeedbackKind.Empty,
    contentAlignment: Alignment = Alignment.Center,
) {
    val home = LocalSearchHomeAction.current.takeIf { kind == FeedbackKind.Error || kind == FeedbackKind.Offline }
    ScreenLayout(
        modifier,
        contentAlignment = contentAlignment,
        header = {
            Column {
                ScreenHeader(header, home ?: onBack, close = close)
                intro?.invoke()
            }
        },
        actions = {
            PrimaryButton(
                primary,
                onPrimary,
                Modifier.fillMaxWidth(),
                enabled = primaryEnabled,
                icon = if (primary == stringResource(R.string.dv_retry)) painterResource(R.drawable.dv_retry) else null,
            )
            SecondaryButton(secondary, home ?: onSecondary, Modifier.fillMaxWidth())
            formats?.let {
                Text(
                    it,
                    Modifier.fillMaxWidth(),
                    color = DejaViewColors.mutedText,
                    style = DejaViewType.caption,
                    textAlign = TextAlign.Center,
                )
            }
        },
    ) {
        ContentFeedback(kind, title = title, message = message)
        details?.invoke()
    }
}
