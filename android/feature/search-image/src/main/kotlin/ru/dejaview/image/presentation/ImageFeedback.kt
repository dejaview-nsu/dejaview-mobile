package ru.dejaview.image.presentation

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import ru.dejaview.contracts.AppError
import ru.dejaview.core.ui.components.FeedbackKind
import ru.dejaview.core.ui.components.SearchLoadingScreen
import ru.dejaview.core.ui.components.SearchStatusPage
import ru.dejaview.feature.searchimage.R

@Composable
internal fun ImageErrorPage(
    state: ImageState,
    header: String,
    onPick: () -> Unit,
    onSearch: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier,
    rejectedLabel: String?,
) {
    val error = checkNotNull(state.error)
    val badFile = error is AppError.InvalidFile || error is AppError.Validation
    if (badFile) {
        ImageFileError(stringResource(imageError(error)), rejectedLabel, onPick, onClose, modifier)
        return
    }
    val kind =
        when {
            error is AppError.Offline -> FeedbackKind.Offline
            else -> FeedbackKind.Error
        }
    val choose = state.draft == null
    SearchStatusPage(
        kind,
        if (kind == FeedbackKind.Error) "" else header,
        onPrimary = if (choose) onPick else onSearch,
        onSecondary = onClose,
        modifier = modifier,
        primaryEnabled = state.retryAfter == 0L,
        message = stringResource(if (state.retryAfter > 0) R.string.image_rate_limit else imageError(error)),
        primary = stringResource(if (choose) R.string.image_pick else R.string.image_retry),
    )
}

private fun imageError(error: AppError): Int =
    when (error.code) {
        "FILE_TOO_LARGE" -> R.string.image_large
        "UNSUPPORTED_FORMAT" -> R.string.image_format
        "FILE_ACCESS" -> R.string.image_access
        else ->
            when (error) {
                is AppError.InvalidFile, is AppError.Validation -> R.string.image_corrupted
                is AppError.Offline -> R.string.image_offline
                is AppError.Timeout -> R.string.image_timeout
                else -> R.string.image_unavailable
            }
    }

@Composable
internal fun ImageSearchProgress(
    state: ImageState,
    onCancel: () -> Unit,
    modifier: Modifier,
) {
    val total = state.draft?.byteCount ?: 1
    val uploading = state.phase == ImagePhase.Uploading
    SearchLoadingScreen(
        onCancel = onCancel,
        modifier = modifier,
        title = stringResource(if (uploading) R.string.image_sending else R.string.image_processing),
        uploadLabel = stringResource(R.string.image_uploading),
        detail = if (uploading) stringResource(R.string.image_progress, state.sent, total) else null,
        progress = if (uploading) (state.sent.toFloat() / total).coerceIn(0f, 1f) else null,
    )
}
