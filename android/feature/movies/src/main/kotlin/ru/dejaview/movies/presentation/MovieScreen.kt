package ru.dejaview.movies.presentation

import android.content.Intent
import androidx.annotation.DrawableRes
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import ru.dejaview.core.ui.components.ContentFeedback
import ru.dejaview.core.ui.components.FeedbackKind
import ru.dejaview.core.ui.theme.DejaViewColors
import ru.dejaview.core.ui.theme.DejaViewShapes
import ru.dejaview.core.ui.theme.DejaViewSpacing
import ru.dejaview.core.ui.theme.DejaViewType
import ru.dejaview.feature.movies.R
import ru.dejaview.core.ui.R as UiR

@Composable
internal fun MovieScreen(
    state: MovieState,
    scroll: ScrollState,
    onBack: () -> Unit,
    onRetry: () -> Unit,
    watchlist: MovieWatchlist,
    onShowCast: () -> Unit,
    actions: @Composable () -> Unit,
    rating: @Composable () -> Unit,
    reviews: @Composable () -> Unit,
) {
    when (state) {
        MovieState.Loading ->
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                ContentFeedback(
                    kind = FeedbackKind.Loading,
                    title = stringResource(R.string.movie_detail_loading),
                    message = stringResource(R.string.movie_detail_loading_message),
                    modifier = Modifier.padding(DejaViewSpacing.screen),
                )
                MovieTopBar(onBack, modifier = Modifier.align(Alignment.TopCenter))
            }
        is MovieState.Failed -> MovieError(state.error, onRetry, onBack)
        is MovieState.Loaded -> {
            val compact = scroll.value >= with(LocalDensity.current) { 358.dp.roundToPx() }
            val context = LocalContext.current
            val share = {
                val intent = Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, state.movie.title)
                context.startActivity(Intent.createChooser(intent, null))
            }
            Box(Modifier.fillMaxSize()) {
                Column(Modifier.fillMaxSize().verticalScroll(scroll).navigationBarsPadding()) {
                    MovieHero(state, onRetry)
                    Column(
                        Modifier.fillMaxWidth().padding(horizontal = DejaViewSpacing.screen).padding(top = 18.dp, bottom = 32.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        MovieOverview(state.movie)
                        Box(Modifier.padding(top = 12.dp, bottom = 14.dp)) { actions() }
                        MovieSection(R.string.movie_detail_overview) {
                            MovieSupportingText(
                                state.movie.overview?.takeIf(String::isNotBlank) ?: stringResource(R.string.movie_detail_no_overview),
                            )
                        }
                    }
                    MovieCredits(state.movie)
                    rating()
                }
            }
        }
    }
}

@Composable
private fun MovieError(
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
    ContentFeedback(
        kind = if (error is AppError.Offline) FeedbackKind.Offline else FeedbackKind.Error,
        modifier = Modifier.padding(top = DejaViewSpacing.section),
        title = stringResource(R.string.movie_detail_error),
        message = stringResource(message),
        onAction = onRetry,
        secondaryAction = { SecondaryButton(stringResource(R.string.movie_detail_back), onBack, Modifier.fillMaxWidth()) },
    )
}
