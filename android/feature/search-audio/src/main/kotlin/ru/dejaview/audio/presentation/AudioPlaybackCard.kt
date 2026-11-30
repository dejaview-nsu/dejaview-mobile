package ru.dejaview.audio.presentation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import ru.dejaview.core.ui.theme.DejaViewColors
import ru.dejaview.core.ui.theme.DejaViewShapes
import ru.dejaview.core.ui.theme.DejaViewSpacing
import ru.dejaview.core.ui.theme.DejaViewType
import ru.dejaview.feature.searchaudio.R

@Composable
internal fun AudioPlaybackCard(
    state: AudioState,
    durationMs: Long,
    onToggle: () -> Unit,
) {
    val playing = state.phase == AudioPhase.Playing
    val positionMs = state.elapsedMs.coerceIn(0, durationMs)
    Surface(Modifier.fillMaxWidth(), shape = DejaViewShapes.card, color = DejaViewColors.surface) {
        Column(
            Modifier.padding(DejaViewSpacing.screen),
            verticalArrangement = Arrangement.spacedBy(DejaViewSpacing.medium),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(DejaViewSpacing.large),
            ) {
                FilledIconButton(
                    onClick = onToggle,
                    modifier = Modifier.size(56.dp),
                    colors =
                        IconButtonDefaults.filledIconButtonColors(
                            containerColor = DejaViewColors.accent,
                            contentColor = DejaViewColors.onAccent,
                        ),
                ) {
                    Icon(
                        painterResource(if (playing) R.drawable.audio_stop else R.drawable.audio_play),
                        stringResource(if (playing) R.string.audio_stop_play else R.string.audio_play),
                    )
                }
                AudioWaveform(state.waveform, positionMs.toFloat() / durationMs.coerceAtLeast(1), Modifier.weight(1f))
            }
            Row(Modifier.fillMaxWidth()) {
                PlaybackTime(positionMs, Modifier.weight(1f), TextAlign.Start)
                PlaybackTime(durationMs, Modifier.weight(1f), TextAlign.End)
            }
        }
    }
}

@Composable
private fun PlaybackTime(
    ms: Long,
    modifier: Modifier,
    alignment: TextAlign,
) {
    val seconds = ms / 1000
    Text(
        stringResource(R.string.audio_playback_time, seconds / 60, seconds % 60),
        modifier,
        color = DejaViewColors.mutedText,
        style = DejaViewType.caption,
        textAlign = alignment,
    )
}
