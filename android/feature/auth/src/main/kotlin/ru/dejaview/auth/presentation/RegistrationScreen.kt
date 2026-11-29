package ru.dejaview.auth.presentation

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import ru.dejaview.auth.domain.RegistrationService
import ru.dejaview.contracts.AppError
import ru.dejaview.core.ui.components.PrimaryButton
import ru.dejaview.core.ui.components.SecondaryButton
import ru.dejaview.feature.auth.R

@Composable
internal fun RegistrationScreen(
    service: RegistrationService,
    onReturnToLogin: () -> Unit,
    onDemoMail: (() -> Unit)? = null,
) {
    val model = viewModel { RegistrationViewModel(service) }
    val state by model.state.collectAsStateWithLifecycle()
    BackHandler(onBack = onReturnToLogin)
    val address = state.confirmedAddress
    if (address == null) {
        AuthPage(onReturnToLogin, stringResource(R.string.registration_title)) {
            AuthHeading(stringResource(R.string.registration_submit), stringResource(R.string.registration_intro))
            Spacer(Modifier.size(24.dp))
            RegistrationFields(state, model::register, onReturnToLogin)
            Spacer(Modifier.weight(1f))
            AccountPrompt(R.string.registration_has_account, R.string.auth_submit, !state.busy, onReturnToLogin)
        }
    } else {
        RegistrationMail(address, state, model::resend, onReturnToLogin, onDemoMail)
    }
}

@Composable
private fun RegistrationMail(
    address: String,
    state: RegistrationState,
    onResend: () -> Unit,
    onBack: () -> Unit,
    onDemoMail: (() -> Unit)?,
) {
    var noMail by remember { mutableStateOf(false) }
    val openMail = onDemoMail ?: openMailAction { noMail = true }
    AuthMailPage(
        stringResource(R.string.registration_check_mail),
        stringResource(R.string.registration_email_sent, address),
        stringResource(R.string.registration_mail_hint),
        R.drawable.auth_mail,
        onBack,
    ) {
        if (noMail) AuthHint(stringResource(R.string.auth_mail_unavailable), error = true)
        RegistrationFeedback(state)
        PrimaryButton(stringResource(R.string.auth_open_mail), openMail, Modifier.fillMaxWidth())
        val seconds = state.waitSeconds
        SecondaryButton(
            if (seconds > 0) {
                stringResource(R.string.registration_wait, seconds / 60, seconds % 60)
            } else {
                stringResource(R.string.registration_resend)
            },
            onResend,
            Modifier.fillMaxWidth(),
            !state.busy && seconds == 0L,
        )
    }
}

@Composable
internal fun RegistrationFeedback(state: RegistrationState) {
    state.error?.let {
        val message =
            when {
                it is AppError.Offline || it is AppError.Timeout -> R.string.auth_offline
                it is AppError.RateLimit -> R.string.auth_limited
                it.code == "AUTH_EMAIL_TAKEN" || it.code == "AUTH_USERNAME_TAKEN" -> null
                it is AppError.Validation -> R.string.registration_invalid
                else -> R.string.registration_failure
            }
        message?.let { resource -> AuthHint(stringResource(resource), error = true) }
    }
}
