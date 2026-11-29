package ru.dejaview.auth.presentation

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import ru.dejaview.auth.domain.LoginService
import ru.dejaview.contracts.AppError
import ru.dejaview.core.ui.components.DejaViewMark
import ru.dejaview.core.ui.components.DejaViewTextField
import ru.dejaview.core.ui.components.PrimaryButton
import ru.dejaview.core.ui.theme.DejaViewColors
import ru.dejaview.core.ui.theme.DejaViewShapes
import ru.dejaview.core.ui.theme.DejaViewType
import ru.dejaview.feature.auth.R

@Composable
internal fun LoginScreen(
    service: LoginService,
    onCancel: () -> Unit,
    onRegister: () -> Unit,
    onReset: () -> Unit = {},
    onProvider: (AuthProvider) -> Unit = {},
) {
    val model = viewModel<LoginViewModel> { LoginViewModel(service) }
    val state by model.state.collectAsStateWithLifecycle()
    var login by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var challenge by remember { mutableStateOf(false) }
    val cancel = {
        model.cancel()
        onCancel()
    }
    BackHandler(onBack = cancel)
    AuthPage(cancel) {
        if (state.error == null) {
            DejaViewMark(Modifier.size(48.dp))
            Spacer(Modifier.size(24.dp))
        }
        AuthHeading(stringResource(R.string.auth_welcome), stringResource(R.string.auth_welcome_detail))
        Spacer(Modifier.size(24.dp))
        Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
            state.error?.let { LoginWarning(it, state.waitSeconds) }
            val validation = state.error as? AppError.Validation
            DejaViewTextField(
                login,
                {
                    login = it
                    model.changedIdentity()
                },
                stringResource(R.string.auth_login),
                enabled = !state.busy,
                isError = validation?.field == "login" && validation.code != "AUTH_INVALID_CREDENTIALS",
            )
            AuthPassword(
                password,
                { password = it },
                stringResource(R.string.auth_password),
                !state.busy,
                error = validation?.field == "password" || state.error?.code == "AUTH_INVALID_CREDENTIALS",
            )
            if (state.captcha) CaptchaPrompt(CHALLENGE_AVAILABLE && !state.busy) { challenge = true }
        }
        TextButton(onClick = onReset, enabled = !state.busy, modifier = Modifier.align(Alignment.End)) {
            Text(stringResource(R.string.auth_forgot), style = DejaViewType.bodySmallMedium.authWrap())
        }
        PrimaryButton(
            stringResource(if (state.busy) R.string.auth_busy else R.string.auth_submit),
            { if (state.captcha) challenge = true else model.submit(login, password, null) },
            Modifier.fillMaxWidth(),
            enabled = !state.busy && state.waitSeconds == 0L && (!state.captcha || CHALLENGE_AVAILABLE),
        )
        if (state.error == null) ProviderButtons(!state.busy, onProvider)
        Spacer(Modifier.weight(1f))
        AccountPrompt(R.string.auth_no_account, R.string.auth_sign_up, !state.busy, onRegister)
    }
    if (challenge) {
        CaptchaStep(onCancel = { challenge = false }, onToken = { token ->
            challenge = false
            model.submit(login, password, token)
        })
    }
}

@Composable
private fun LoginWarning(
    error: AppError,
    waitSeconds: Long,
) {
    Surface(
        shape = DejaViewShapes.field,
        color = DejaViewColors.error.copy(alpha = .08f),
        border = BorderStroke(1.dp, DejaViewColors.error.copy(alpha = .25f)),
    ) {
        Row(Modifier.fillMaxWidth().padding(14.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            AuthIcon(R.drawable.auth_warning, Modifier.size(20.dp), tint = DejaViewColors.error)
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(stringResource(loginMessage(error)), style = DejaViewType.label.authWrap())
                if (waitSeconds > 0) {
                    AuthHint(stringResource(R.string.auth_wait, waitSeconds))
                }
            }
        }
    }
}

private fun loginMessage(error: AppError): Int =
    when (error.code) {
        "AUTH_ACCOUNT_BLOCKED" -> R.string.auth_blocked
        "AUTH_EMAIL_NOT_CONFIRMED" -> R.string.auth_unconfirmed
        "AUTH_INVALID_CREDENTIALS" -> R.string.auth_invalid
        "AUTH_CAPTCHA_REQUIRED", "AUTH_CAPTCHA_INVALID" -> R.string.auth_challenge
        "API_NOT_CONFIGURED" -> R.string.auth_config
        else ->
            when (error) {
                is AppError.Validation -> if (error.field == "password") R.string.auth_password_required else R.string.auth_bad_login
                is AppError.RateLimit -> R.string.auth_limited
                is AppError.Offline, is AppError.Timeout -> R.string.auth_offline
                else -> R.string.auth_failure
            }
    }
