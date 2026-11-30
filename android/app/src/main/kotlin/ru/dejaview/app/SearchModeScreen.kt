package ru.dejaview.app

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ru.dejaview.core.ui.components.DejaViewMark
import ru.dejaview.core.ui.components.PrimaryButton
import ru.dejaview.core.ui.components.SearchModeSelector
import ru.dejaview.core.ui.theme.DejaViewColors
import ru.dejaview.core.ui.theme.DejaViewShapes
import ru.dejaview.core.ui.theme.DejaViewSpacing
import ru.dejaview.core.ui.theme.DejaViewType
import ru.dejaview.model.SearchCompletion
import ru.dejaview.model.SearchMode
import ru.dejaview.navigation.SearchRoute
import ru.dejaview.search.api.SearchModalityUi
import ru.dejaview.search.api.TextDraftUi

@Composable
internal fun SearchHome(
    guest: Boolean,
    onLogin: () -> Unit,
    onRegister: (() -> Unit)?,
    onHistory: () -> Unit,
    recent: @Composable () -> Unit,
    onMode: (SearchMode) -> Unit,
) {
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(vertical = DejaViewSpacing.large),
        verticalArrangement = Arrangement.spacedBy(DejaViewSpacing.large),
    ) {
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(
                Modifier.weight(1f),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(DejaViewSpacing.small),
            ) {
                DejaViewMark(Modifier.size(32.dp))
                val name = stringResource(R.string.app_name)
                Text(
                    buildAnnotatedString {
                        append(name.substringBefore("View"))
                        if (name.endsWith("View")) withStyle(SpanStyle(color = DejaViewColors.accent)) { append("View") }
                    },
                    style = DejaViewType.display.copy(fontSize = 18.sp, lineHeight = 24.sp),
                )
            }
            if (guest) {
                TextButton(onClick = onLogin) { Text(stringResource(R.string.search_login)) }
            } else {
                IconButton(onClick = onHistory) {
                    Icon(painterResource(R.drawable.search_history), stringResource(R.string.search_history))
                }
            }
        }
        Text(
            stringResource(R.string.search_home_heading),
            modifier = Modifier.semantics { heading() },
            style = DejaViewType.display.copy(fontSize = 28.sp, lineHeight = 34.sp),
        )
        SearchModeSelector(
            selectedMode = SearchMode.TEXT,
            onModeSelected = onMode,
            accessLabel = if (guest) stringResource(R.string.search_mode_sign_in_badge) else null,
            subtitles =
                mapOf(
                    SearchMode.TEXT to stringResource(R.string.search_text_guest),
                    SearchMode.IMAGE to stringResource(R.string.search_image_hint),
                    SearchMode.VIDEO to stringResource(R.string.search_video_hint),
                    SearchMode.AUDIO to stringResource(R.string.search_audio_hint),
                ),
        )
        if (guest && onRegister != null) {
            Surface(
                onClick = onRegister,
                modifier = Modifier.fillMaxWidth(),
                shape = DejaViewShapes.card,
                color = DejaViewColors.surface,
            ) {
                Column(Modifier.padding(DejaViewSpacing.large), verticalArrangement = Arrangement.spacedBy(DejaViewSpacing.small)) {
                    Text(stringResource(R.string.search_guest_register), style = DejaViewType.title)
                    Text(
                        stringResource(R.string.search_guest_register_detail),
                        color = DejaViewColors.secondaryText,
                        style = DejaViewType.bodySmall,
                    )
                }
            }
        }
        if (!guest) recent()
    }
}

@Composable
internal fun SearchModeScreen(
    route: SearchRoute,
    entrypoint: SearchModalityUi?,
    initialText: String = "",
    canOpen: Boolean,
    initializing: Boolean,
    onLogin: () -> Unit,
    onCompleted: (SearchCompletion) -> Unit,
) {
    when {
        canOpen && entrypoint == null -> SearchFallback(route, onCompleted, Modifier.fillMaxSize())
        canOpen && entrypoint is TextDraftUi -> entrypoint.DraftContent(initialText, onCompleted, Modifier.fillMaxSize())
        canOpen -> entrypoint?.Content(route.draftId, onCompleted, Modifier.fillMaxSize())
        initializing -> Text(stringResource(R.string.search_session_loading))
        else -> PrimaryButton(stringResource(R.string.search_login_required), onLogin)
    }
}
