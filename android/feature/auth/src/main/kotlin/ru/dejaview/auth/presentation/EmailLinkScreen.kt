package ru.dejaview.auth.presentation

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import ru.dejaview.auth.domain.AccountLinks
import ru.dejaview.auth.domain.passwordChecks
import ru.dejaview.contracts.AppError
import ru.dejaview.core.ui.components.PrimaryButton
import ru.dejaview.core.ui.components.SecondaryButton
import ru.dejaview.core.ui.theme.DejaViewColors
import ru.dejaview.core.ui.theme.DejaViewType
import ru.dejaview.feature.auth.R

@Composable
internal fun EmailLinkScreen(
    service: AccountLinks,
    token: String,
    reset: Boolean,
    requestId: String = "demo-mail",
    onClose: () -> Unit,
    onHome: () -> Unit,
) {
    val model = viewModel<EmailLinkModel>(key = requestId) { EmailLinkModel(service) }
    DisposableEffect(model) { onDispose(model::cancel) }
    val state by model.state.collectAsStateWithLifecycle()
    val close = {
        model.cancel()
        onClose()
    }
    LaunchedEffect(model) { if (reset) model.verify(token, reset = true) }
    LaunchedEffect(state.stage) { if (state.stage == LinkStage.Complete) close() }
    BackHandler(onBack = close)
    when {
        state.stage == LinkStage.Expired || state.stage == LinkStage.Sent ->
            ExpiredLink(state, reset, { model.resend(token) }, close) {
                model.cancel()
                onHome()
            }
        state.stage == LinkStage.Password ->
            NewPassword(state, close) { model.reset(token, it) }
        else ->
            AuthPage(close, close = true) {
                if (state.busy) CircularProgressIndicator()
                if (!reset && !state.busy && state.error == null) {
                    AuthHeading(stringResource(R.string.link_confirm_title), stringResource(R.string.link_confirm_message))
                    Spacer(Modifier.size(24.dp))
                    PrimaryButton(stringResource(R.string.auth_confirm), { model.verify(token, reset = false) }, Modifier.fillMaxWidth())
                }
                LinkFeedback(state)
                if (state.error != null) {
                    PrimaryButton(
                        stringResource(R.string.auth_retry),
                        { model.verify(token, reset) },
                        Modifier.fillMaxWidth(),
                        state.retrySeconds == 0L,
                    )
                }
            }
    }
}

@Composable
private fun ExpiredLink(
    state: LinkState,
    reset: Boolean,
    onResend: () -> Unit,
    onClose: () -> Unit,
    onHome: () -> Unit,
) {
    val sent = state.stage == LinkStage.Sent
    AuthMailPage(
        stringResource(if (sent) R.string.registration_check_mail else R.string.link_expired),
        stringResource(
            when {
                sent -> R.string.link_resent
                reset -> R.string.reset_expired
                else -> R.string.confirm_expired
            },
        ),
        null,
        if (sent) R.drawable.auth_mail else R.drawable.auth_clock,
        onClose,
        expired = !sent,
    ) {
        LinkFeedback(state)
        if (!reset) {
            PrimaryButton(stringResource(R.string.link_resend), onResend, Modifier.fillMaxWidth(), !state.busy && state.retrySeconds == 0L)
        }
        SecondaryButton(stringResource(R.string.auth_home), onHome, Modifier.fillMaxWidth())
    }
}

@Composable
private fun NewPassword(
    state: LinkState,
    onClose: () -> Unit,
    onSubmit: (String) -> Unit,
) {
    var password by remember { mutableStateOf("") }
    var repeat by remember { mutableStateOf("") }
    val checks = passwordChecks(password)
    val mismatch = repeat.isNotEmpty() && repeat != password
    AuthPage(onClose, stringResource(R.string.reset_new_password), close = true) {
        AuthHeading(stringResource(R.string.reset_choose_password), stringResource(R.string.reset_new_intro))
        Spacer(Modifier.size(20.dp))
        AuthPassword(password, { password = it }, stringResource(R.string.reset_new_password), !state.busy, state.error != null)
        Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            Spacer(Modifier.size(4.dp))
            val criteria =
                listOf(
                    R.string.password_length to checks.length,
                    R.string.password_case to checks.mixedCase,
                    R.string.password_symbols to (checks.digit && checks.special),
                    R.string.password_different to false,
                )
            criteria.forEach { (label, passed) ->
                Text(
                    stringResource(if (passed) R.string.password_check else R.string.password_pending, stringResource(label)),
                    color = if (passed) DejaViewColors.success else DejaViewColors.mutedText,
                    style = DejaViewType.bodySmall.authWrap(),
                )
            }
        }
        Spacer(Modifier.size(16.dp))
        AuthPassword(repeat, { repeat = it }, stringResource(R.string.registration_repeat), !state.busy, mismatch, allowReveal = false)
        if (mismatch) AuthHint(stringResource(R.string.registration_mismatch), error = true)
        LinkFeedback(state)
        Spacer(Modifier.weight(1f))
        Spacer(Modifier.size(24.dp))
        PrimaryButton(
            stringResource(R.string.reset_save),
            { onSubmit(password) },
            Modifier.fillMaxWidth(),
            !state.busy && state.retrySeconds == 0L && checks.complete && password == repeat,
        )
    }
}

@Composable
internal fun LinkFeedback(state: LinkState) {
    val error = state.error
    if (error != null && error.code != "AUTH_LINK_EXPIRED") {
        val message =
            when {
                error.code == "AUTH_PASSWORD_SAME_AS_CURRENT" -> R.string.password_different
                error is AppError.Offline || error is AppError.Timeout -> R.string.auth_offline
                error is AppError.RateLimit -> R.string.auth_limited
                error is AppError.Validation -> R.string.registration_invalid
                else -> R.string.registration_failure
            }
        AuthHint(stringResource(message), error = true)
    }
    if (state.retrySeconds > 0) AuthHint(stringResource(R.string.auth_wait, state.retrySeconds))
}
