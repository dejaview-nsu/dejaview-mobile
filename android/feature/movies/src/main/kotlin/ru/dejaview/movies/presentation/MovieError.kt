package ru.dejaview.movies.presentation

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import ru.dejaview.contracts.AppError
import ru.dejaview.core.ui.components.SecondaryButton
import ru.dejaview.core.ui.theme.DejaViewColors
import ru.dejaview.core.ui.theme.DejaViewSpacing
import ru.dejaview.core.ui.theme.DejaViewType
import ru.dejaview.feature.movies.R

@Composable
internal fun MovieError(
    error: AppError,
    onRetry: () -> Unit,
    onBack: () -> Unit,
) {
    val message =
        when (error) {
            is AppError.NotFound -> R.string.movie_detail_missing
            is AppError.Offline -> R.string.movie_detail_offline
            else -> R.string.movie_detail_unavailable
        }
    Column(Modifier.fillMaxSize().navigationBarsPadding()) {
        MovieTopBar(onBack)
        Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
            Column(
                Modifier.verticalScroll(rememberScrollState()).padding(horizontal = 28.dp, vertical = 12.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                Box(Modifier.size(120.dp, 180.dp), contentAlignment = Alignment.Center) {
                    Canvas(Modifier.matchParentSize()) {
                        drawRoundRect(
                            DejaViewColors.strongBorder,
                            cornerRadius = CornerRadius(14.dp.toPx()),
                            style = Stroke(2.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(5.dp.toPx(), 4.dp.toPx()))),
                        )
                    }
                    Icon(painterResource(R.drawable.movie_play), null, Modifier.size(40.dp), tint = DejaViewColors.mutedText)
                }
                Text(
                    stringResource(R.string.movie_detail_error),
                    Modifier.padding(top = 8.dp).semantics { heading() },
                    style = DejaViewType.heading,
                    textAlign = TextAlign.Center,
                )
                Text(stringResource(message), color = DejaViewColors.secondaryText, style = DejaViewType.body, textAlign = TextAlign.Center)
            }
        }
        Column(
            Modifier.padding(horizontal = DejaViewSpacing.screen).padding(top = 12.dp, bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            MoviePill(
                stringResource(R.string.movie_detail_retry),
                ru.dejaview.core.ui.R.drawable.dv_retry,
                onRetry,
                Modifier.fillMaxWidth(),
                primary = true,
            )
            SecondaryButton(stringResource(R.string.movie_detail_back), onBack, Modifier.fillMaxWidth())
        }
    }
}
