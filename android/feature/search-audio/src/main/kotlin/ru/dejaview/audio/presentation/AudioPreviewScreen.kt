package ru.dejaview.audio.presentation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import ru.dejaview.core.ui.components.PrimaryButton
import ru.dejaview.core.ui.components.ScreenHeader
import ru.dejaview.core.ui.components.ScreenLayout
import ru.dejaview.core.ui.components.SecondaryButton
import ru.dejaview.core.ui.theme.DejaViewColors
import ru.dejaview.core.ui.theme.DejaViewSpacing
import ru.dejaview.core.ui.theme.DejaViewType
import ru.dejaview.feature.searchaudio.R
import ru.dejaview.core.ui.R as CoreR

@Composable
internal fun AudioPreviewScreen(
    state: AudioState,
    model: AudioViewModel,
    onRecord: () -> Unit,
    onPick: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier,
) {
    val draft = state.draft ?: return
    val playing = state.phase == AudioPhase.Playing
    val duration = draft.durationMs ?: 0
    ScreenLayout(
        modifier,
        header = { ScreenHeader(stringResource(R.string.audio_title), onBack, close = true) },
        contentAlignment = Alignment.TopCenter,
        actions = {
            PrimaryButton(
                stringResource(R.string.audio_submit),
                model::submit,
                Modifier.fillMaxWidth(),
                enabled = !playing,
                icon = painterResource(CoreR.drawable.dv_find),
            )
            SecondaryButton(stringResource(R.string.audio_again), onRecord, Modifier.fillMaxWidth(), enabled = !playing)
        },
    ) {
        Column(
            Modifier.fillMaxWidth().padding(top = DejaViewSpacing.doubleLarge),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(DejaViewSpacing.large),
        ) {
            Text(stringResource(R.string.audio_preview_ready), color = DejaViewColors.accent, style = DejaViewType.overline)
            Text(stringResource(R.string.audio_preview_title), style = DejaViewType.heading, textAlign = TextAlign.Center)
            Text(stringResource(R.string.audio_preview_tip), color = DejaViewColors.secondaryText, textAlign = TextAlign.Center)
            AudioPlaybackCard(state, duration) { if (playing) model.interrupt() else model.play() }
            Text(
                stringResource(R.string.audio_draft, draft.displayName, duration / 1000.0, draft.byteCount / 1024.0),
                style = DejaViewType.caption,
                color = DejaViewColors.mutedText,
                textAlign = TextAlign.Center,
            )
            TextButton(onClick = onPick, enabled = !playing) { Text(stringResource(R.string.audio_pick)) }
            TextButton(onClick = model::remove) { Text(stringResource(R.string.audio_delete)) }
        }
    }
}
