package ru.dejaview.video

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import ru.dejaview.contracts.AppError
import ru.dejaview.core.ui.components.FeedbackKind
import ru.dejaview.core.ui.components.SearchStatusPage
import ru.dejaview.feature.searchvideo.R
import ru.dejaview.core.ui.R as CoreR

@Composable
internal fun VideoFailure(
    error: AppError,
    hasDraft: Boolean,
    retry: () -> Unit,
    pick: () -> Unit,
    close: () -> Unit,
    modifier: Modifier,
) {
    val fileError = error is AppError.InvalidFile || error is AppError.Validation
    val replace = fileError || !hasDraft
    val kind =
        when {
            fileError -> FeedbackKind.InvalidFile
            error is AppError.Offline -> FeedbackKind.Offline
            else -> FeedbackKind.Error
        }
    val message =
        when {
            error.code == "DURATION_TOO_LONG" -> stringResource(R.string.video_too_long)
            fileError -> stringResource(R.string.video_formats)
            kind == FeedbackKind.Offline && hasDraft -> stringResource(R.string.video_offline_draft)
            kind == FeedbackKind.Offline -> stringResource(CoreR.string.dv_offline_message)
            hasDraft -> stringResource(R.string.video_unavailable_draft)
            else -> stringResource(CoreR.string.dv_error_message)
        }
    SearchStatusPage(
        kind,
        if (kind == FeedbackKind.Error) String() else stringResource(R.string.video_title),
        onPrimary = if (replace) pick else retry,
        onSecondary = close,
        modifier = modifier,
        message = message,
        primary = stringResource(if (replace) CoreR.string.dv_choose_file else CoreR.string.dv_retry),
    )
}
