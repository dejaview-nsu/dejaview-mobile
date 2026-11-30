package ru.dejaview.library.presentation

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import ru.dejaview.core.ui.components.PrimaryButton
import ru.dejaview.core.ui.theme.DejaViewColors
import ru.dejaview.core.ui.theme.DejaViewType
import ru.dejaview.feature.library.R
import ru.dejaview.model.MovieList
import ru.dejaview.core.ui.R as CoreR

@Composable
internal fun LibraryEmpty(
    list: MovieList,
    onSelect: (MovieList) -> Unit,
    modifier: Modifier = Modifier,
) {
    val watched = list == MovieList.WATCHED
    Column(
        modifier.fillMaxWidth().padding(vertical = 20.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp, Alignment.CenterVertically),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        EmptyPosters()
        Text(
            stringResource(if (watched) R.string.library_empty_watched else R.string.library_empty),
            style = DejaViewType.heading,
            textAlign = TextAlign.Center,
        )
        Text(
            stringResource(if (watched) R.string.library_empty_watched_message else R.string.library_empty_message),
            color = DejaViewColors.secondaryText,
            style = DejaViewType.body,
            textAlign = TextAlign.Center,
        )
        if (watched) PrimaryButton(stringResource(R.string.library_open_wanted), { onSelect(MovieList.WATCHLIST) })
    }
}

@Composable
private fun EmptyPosters() {
    Box(Modifier.size(180.dp, 116.dp), contentAlignment = Alignment.TopCenter) {
        Canvas(Modifier.matchParentSize()) {
            val dashes = Stroke(2.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(6.dp.toPx(), 4.dp.toPx())))
            for ((x, tilt) in listOf(12 to -8f, 106 to 8f, 59 to 0f)) {
                val offset = Offset(x.dp.toPx(), if (tilt == 0f) 2.dp.toPx() else 18.dp.toPx())
                rotate(tilt, offset + Offset(31.dp.toPx(), 47.dp.toPx())) {
                    drawRoundRect(
                        DejaViewColors.strongBorder,
                        offset,
                        Size(62.dp.toPx(), 94.dp.toPx()),
                        CornerRadius(10.dp.toPx()),
                        style = dashes,
                    )
                }
            }
        }
        Icon(painterResource(CoreR.drawable.dv_mark), null, Modifier.padding(top = 40.dp), tint = DejaViewColors.accent)
    }
}
