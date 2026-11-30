package ru.dejaview.search.presentation

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import ru.dejaview.core.ui.theme.DejaViewColors
import ru.dejaview.core.ui.theme.DejaViewShapes
import ru.dejaview.core.ui.theme.DejaViewType
import ru.dejaview.feature.search.R
import ru.dejaview.model.MovieSummary

@Composable
internal fun ResultTicket(
    movie: MovieSummary,
    source: String,
    facts: (@Composable (MovieSummary) -> Unit)?,
    onOpen: () -> Unit,
) {
    Surface(
        onClick = onOpen,
        modifier = Modifier.fillMaxWidth(),
        shape = DejaViewShapes.sheet,
        color = DejaViewColors.paper,
        contentColor = DejaViewColors.paperText,
    ) {
        Column {
            BoxWithConstraints(Modifier.fillMaxWidth()) {
                val fontScale = LocalDensity.current.fontScale
                val stacked = fontScale > 1.7f || (maxWidth < 300.dp && fontScale > 1.25f)
                val posterWidth = ((maxWidth - 36.dp) * .36f).coerceIn(56.dp, 120.dp)
                val titleStyle =
                    when {
                        stacked && maxWidth < 275.dp -> DejaViewType.subheading
                        stacked -> DejaViewType.heading
                        else -> DejaViewType.headline
                    }
                val poster: @Composable () -> Unit = {
                    Box(
                        Modifier
                            .width(posterWidth)
                            .testTag("media-result-poster")
                            .aspectRatio(2f / 3)
                            .clip(DejaViewShapes.field)
                            .background(DejaViewColors.elevated),
                    ) {
                        ResultPoster(movie.posterUrl)
                        if (movie.posterUrl.httpsPoster() == null) {
                            Text(
                                movie.title,
                                Modifier.align(Alignment.BottomStart).padding(10.dp).clearAndSetSemantics {},
                                style = DejaViewType.bodySmallMedium,
                                color = DejaViewColors.text,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
                val labels: @Composable (Modifier) -> Unit = { modifier ->
                    Column(modifier.testTag("media-result-labels"), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            stringResource(R.string.search_ticket_match),
                            style = DejaViewType.overline,
                            color = DejaViewColors.paperSecondaryText,
                        )
                        Text(movie.title, style = titleStyle)
                        if (facts != null) {
                            facts(movie)
                        } else {
                            movie.year?.let {
                                Text(it.toString(), style = DejaViewType.bodySmall, color = DejaViewColors.paperSecondaryText)
                            }
                        }
                    }
                }
                val padding = Modifier.fillMaxWidth().padding(18.dp)
                if (stacked) {
                    Column(padding, verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        labels(Modifier.fillMaxWidth())
                        poster()
                    }
                } else {
                    Row(padding, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                        poster()
                        labels(Modifier.weight(1f))
                    }
                }
            }
            Canvas(Modifier.fillMaxWidth().height(2.dp)) {
                val y = size.height / 2
                drawLine(
                    DejaViewColors.paperSecondaryText.copy(alpha = .5f),
                    Offset(18.dp.toPx(), y),
                    Offset(size.width - 18.dp.toPx(), y),
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(5.dp.toPx(), 4.dp.toPx())),
                )
                drawCircle(DejaViewColors.background, 12.dp.toPx(), Offset(0f, y))
                drawCircle(DejaViewColors.background, 12.dp.toPx(), Offset(size.width, y))
            }
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(source, Modifier.weight(1f), style = DejaViewType.caption, color = DejaViewColors.paperSecondaryText)
                Text(stringResource(R.string.search_ticket_card), style = DejaViewType.bodySmallMedium, color = DejaViewColors.paperLink)
            }
        }
    }
}
