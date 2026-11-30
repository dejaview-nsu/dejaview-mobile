package ru.dejaview.history

import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import ru.dejaview.core.ui.components.label
import ru.dejaview.core.ui.theme.DejaViewColors
import ru.dejaview.core.ui.theme.DejaViewShapes
import ru.dejaview.core.ui.theme.DejaViewType
import ru.dejaview.feature.history.R
import ru.dejaview.model.SearchCompletion
import ru.dejaview.model.SearchMode
import ru.dejaview.core.ui.R as CoreR

@Composable
internal fun HistoryEntry(
    entry: SearchCompletion,
    onMovie: (Long) -> Unit,
    onResults: () -> Unit,
    onRepeat: () -> Unit,
) {
    val first = entry.results.firstOrNull()
    val open = {
        when {
            first == null -> onRepeat()
            entry.results.size > 1 -> onResults()
            else -> onMovie(first.movieId)
        }
    }
    Row(
        Modifier.fillMaxWidth().padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(
            Modifier.weight(1f).clickable(onClick = open),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(Modifier.size(44.dp).background(DejaViewColors.surface, DejaViewShapes.field), contentAlignment = Alignment.Center) {
                Icon(painterResource(entry.mode.historyIcon), null, Modifier.size(18.dp), tint = DejaViewColors.accent)
            }
            Column(Modifier.weight(1f)) {
                val title = if (entry.mode == SearchMode.TEXT) entry.inputSummary else stringResource(entry.mode.historyLabel)
                Text(title, maxLines = 2, overflow = TextOverflow.Ellipsis, style = DejaViewType.label)
                val summary =
                    when {
                        first == null -> stringResource(R.string.history_no_matches)
                        entry.results.size > 1 -> stringResource(R.string.history_matches, entry.results.size, first.title)
                        else -> stringResource(R.string.history_found, listOfNotNull(first.title, first.year).joinToString(", "))
                    }
                Text(
                    summary,
                    color = DejaViewColors.mutedText,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    style = DejaViewType.bodySmall,
                )
            }
        }
        if (first == null) {
            TextButton(onClick = onRepeat) {
                Text(stringResource(R.string.history_repeat), style = DejaViewType.bodySmallMedium)
            }
        } else {
            Box(
                Modifier
                    .padding(start = 8.dp)
                    .size(32.dp, 48.dp)
                    .clip(DejaViewShapes.poster)
                    .background(DejaViewColors.accentTint),
            ) {
                val url = first.posterUrl?.takeIf { Uri.parse(it).let { uri -> uri.scheme == "https" && !uri.host.isNullOrBlank() } }
                if (url != null) AsyncImage(url, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
            }
        }
    }
}

internal val SearchMode.historyLabel: Int get() =
    when (this) {
        SearchMode.TEXT -> label
        SearchMode.IMAGE -> R.string.history_image_title
        SearchMode.VIDEO -> R.string.history_video_title
        SearchMode.AUDIO -> R.string.history_audio_title
    }

private val SearchMode.historyIcon: Int get() =
    when (this) {
        SearchMode.TEXT -> CoreR.drawable.dv_search_text
        SearchMode.IMAGE -> CoreR.drawable.dv_search_image
        SearchMode.VIDEO -> CoreR.drawable.dv_search_video
        SearchMode.AUDIO -> CoreR.drawable.dv_search_audio
    }
