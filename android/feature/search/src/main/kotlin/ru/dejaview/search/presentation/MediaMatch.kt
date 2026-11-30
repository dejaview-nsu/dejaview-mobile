package ru.dejaview.search.presentation

import android.content.Intent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import ru.dejaview.core.ui.components.ScreenHeader
import ru.dejaview.core.ui.components.ScreenLayout
import ru.dejaview.core.ui.components.SecondaryButton
import ru.dejaview.core.ui.theme.DejaViewColors
import ru.dejaview.core.ui.theme.DejaViewType
import ru.dejaview.feature.search.R
import ru.dejaview.model.MovieSummary
import ru.dejaview.model.SearchCompletion
import ru.dejaview.model.SearchMode
import ru.dejaview.core.ui.R as CoreR

@Composable
internal fun MediaMatch(
    completion: SearchCompletion,
    onClose: () -> Unit,
    onReject: () -> Unit,
    onAudioSearch: () -> Unit,
    onMovie: (Long) -> Unit,
    matchFacts: (@Composable (MovieSummary) -> Unit)?,
    watchlist: (@Composable (Long, Boolean) -> Unit)?,
) {
    val match = completion.results.first()
    val context = LocalContext.current
    ScreenLayout(
        header = {
            ScreenHeader(stringResource(R.string.search_results_header), onClose, close = true) {
                IconButton(onClick = {
                    val intent = Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, match.title)
                    context.startActivity(Intent.createChooser(intent, null))
                }) {
                    Icon(painterResource(CoreR.drawable.dv_share), stringResource(R.string.search_share))
                }
            }
        },
        contentAlignment = androidx.compose.ui.Alignment.TopCenter,
        actions = {
            watchlist?.invoke(match.movieId, true)
            SecondaryButton(stringResource(R.string.search_open_card), { onMovie(match.movieId) }, Modifier.fillMaxWidth())
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                TextButton(onClick = onReject, modifier = Modifier.weight(1f)) {
                    Text(stringResource(R.string.search_wrong_movie), style = DejaViewType.bodySmallMedium, textAlign = TextAlign.Center)
                }
                TextButton(onClick = onAudioSearch, modifier = Modifier.weight(1f)) {
                    Text(
                        stringResource(R.string.search_try_audio_short),
                        style = DejaViewType.bodySmallMedium,
                        color = DejaViewColors.secondaryText,
                        textAlign = TextAlign.Center,
                    )
                }
            }
        },
    ) {
        val modeLabel =
            stringResource(
                when (completion.mode) {
                    SearchMode.IMAGE -> R.string.search_source_image
                    SearchMode.VIDEO -> R.string.search_source_video
                    SearchMode.AUDIO -> R.string.search_source_audio
                    SearchMode.TEXT -> R.string.search_text_header
                },
            )
        val source = listOfNotNull(modeLabel, completion.inputSummary.takeIf(String::isNotBlank)).joinToString(" · ")
        ResultTicket(match, source, matchFacts, onOpen = { onMovie(match.movieId) })
        match.overview?.takeIf(String::isNotBlank)?.let {
            Text(it, style = DejaViewType.body, color = DejaViewColors.secondaryText)
        }
        completion.results.drop(1).forEachIndexed { index, movie ->
            TextResultRow(index + 2, movie, onClick = { onMovie(movie.movieId) })
        }
    }
}
