package ru.dejaview.movies.presentation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import ru.dejaview.contracts.AppError
import ru.dejaview.core.ui.components.ContentFeedback
import ru.dejaview.core.ui.components.FeedbackKind
import ru.dejaview.core.ui.components.ScreenHeader
import ru.dejaview.core.ui.components.SecondaryButton
import ru.dejaview.core.ui.theme.DejaViewSpacing
import ru.dejaview.feature.movies.R

@Composable
internal fun MovieScreen(
    state: MovieState,
    onBack: () -> Unit,
    onRetry: () -> Unit,
    actions: @Composable () -> Unit,
    rating: @Composable () -> Unit,
) {
    Column {
        ScreenHeader(stringResource(R.string.movie_detail_title), onBack)
        Column(
            Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(bottom = DejaViewSpacing.extraLarge),
            verticalArrangement = Arrangement.spacedBy(DejaViewSpacing.extraLarge),
        ) {
            when (state) {
                MovieState.Loading ->
                    ContentFeedback(
                        kind = FeedbackKind.Loading,
                        title = stringResource(R.string.movie_detail_loading),
                        message = stringResource(R.string.movie_detail_loading_message),
                    )
                is MovieState.Failed -> MovieError(state.error, onRetry, onBack)
                is MovieState.Loaded -> {
                    MovieOverview(state, onRetry)
                    actions()
                    MovieSection(R.string.movie_detail_overview) {
                        MovieSupportingText(state.movie.overview ?: stringResource(R.string.movie_detail_no_overview))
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
