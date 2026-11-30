package ru.dejaview.search.presentation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import ru.dejaview.core.ui.components.ContentFeedback
import ru.dejaview.core.ui.components.EmptyResultArtwork
import ru.dejaview.core.ui.components.FeedbackKind
import ru.dejaview.core.ui.components.ScreenHeader
import ru.dejaview.core.ui.components.ScreenLayout
import ru.dejaview.core.ui.theme.DejaViewColors
import ru.dejaview.core.ui.theme.DejaViewShapes
import ru.dejaview.core.ui.theme.DejaViewType
import ru.dejaview.feature.search.R
import ru.dejaview.model.SearchMode
import ru.dejaview.core.ui.R as CoreR

@Composable
internal fun EmptyMediaResult(
    onClose: () -> Unit,
    onRetry: () -> Unit,
    onSearchMode: (SearchMode) -> Unit,
) {
    ScreenLayout(
        header = { ScreenHeader("", onClose, close = true) },
        contentAlignment = Alignment.TopCenter,
    ) {
        ContentFeedback(
            FeedbackKind.Empty,
            title = stringResource(R.string.search_empty_media),
            message = stringResource(R.string.search_empty_catalog),
            artwork = {
                ru.dejaview.core.ui.components
                    .EmptyResultArtwork(question = true)
            },
        )
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            ModeSuggestion(CoreR.drawable.dv_search_text, R.string.search_try_text, R.string.search_try_text_note) {
                onSearchMode(SearchMode.TEXT)
            }
            ModeSuggestion(CoreR.drawable.dv_search_audio, R.string.search_try_audio, R.string.search_try_audio_note) {
                onSearchMode(SearchMode.AUDIO)
            }
            ModeSuggestion(CoreR.drawable.dv_search_image, R.string.search_try_image, R.string.search_try_image_note, onRetry)
        }
    }
}

@Composable
private fun ModeSuggestion(
    icon: Int,
    title: Int,
    message: Int,
    onClick: () -> Unit,
) {
    Surface(onClick = onClick, modifier = Modifier.fillMaxWidth(), shape = DejaViewShapes.field, color = DejaViewColors.surface) {
        Row(
            Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Surface(shape = DejaViewShapes.poster, color = DejaViewColors.elevated) {
                Icon(painterResource(icon), null, Modifier.padding(8.dp), tint = DejaViewColors.accent)
            }
            Column(Modifier.weight(1f)) {
                Text(stringResource(title), style = DejaViewType.bodySmallMedium)
                Text(stringResource(message), style = DejaViewType.caption, color = DejaViewColors.secondaryText)
            }
        }
    }
}
