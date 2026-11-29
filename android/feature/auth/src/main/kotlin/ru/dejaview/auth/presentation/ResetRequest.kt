package ru.dejaview.auth.presentation

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Surface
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
import ru.dejaview.auth.domain.AccountLinks
import ru.dejaview.auth.domain.validLogin
import ru.dejaview.core.ui.components.DejaViewTextField
import ru.dejaview.core.ui.components.PrimaryButton
import ru.dejaview.core.ui.components.SecondaryButton
import ru.dejaview.core.ui.theme.DejaViewColors
import ru.dejaview.core.ui.theme.DejaViewShapes
import ru.dejaview.feature.auth.R

@Composable
internal fun ResetRequest(
    service: AccountLinks,
    onDemoMail: (() -> Unit)?,
    onBack: () -> Unit,
) {
    val model = viewModel<ResetRequestModel> { ResetRequestModel(service) }
    val state by model.state.collectAsStateWithLifecycle()
    val cancel = {
        model.cancel()
        onBack()
    }
    BackHandler(onBack = cancel)
    if (state.stage == LinkStage.Sent) {
        ResetMail(cancel, onDemoMail)
        return
    }
    var login by remember { mutableStateOf("") }
    AuthPage(cancel) {
        Box(Modifier.size(56.dp).background(DejaViewColors.surface, DejaViewShapes.field), contentAlignment = Alignment.Center) {
            AuthIcon(R.drawable.auth_lock)
        }
        Spacer(Modifier.size(24.dp))
        AuthHeading(stringResource(R.string.reset_title), stringResource(R.string.reset_intro))
        Spacer(Modifier.size(24.dp))
        DejaViewTextField(
            login,
            { login = it },
            stringResource(R.string.reset_login),
            enabled = !state.busy,
            isError = state.error != null,
        )
        LinkFeedback(state)
        Spacer(Modifier.size(20.dp))
        PrimaryButton(
            stringResource(R.string.reset_send),
            { model.send(login.trim()) },
            Modifier.fillMaxWidth(),
            !state.busy && state.retrySeconds == 0L && validLogin(login.trim()),
        )
        Spacer(Modifier.size(36.dp))
        Surface(shape = DejaViewShapes.field, color = DejaViewColors.surface) {
            Row(Modifier.padding(16.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                AuthIcon(R.drawable.auth_clock, Modifier.size(18.dp), DejaViewColors.mutedText)
                AuthHint(stringResource(R.string.reset_info))
            }
        }
    }
}

@Composable
private fun ResetMail(
    onBack: () -> Unit,
    onDemoMail: (() -> Unit)?,
) {
    var noMail by remember { mutableStateOf(false) }
    val openMail = onDemoMail ?: openMailAction { noMail = true }
    AuthMailPage(
        stringResource(R.string.registration_check_mail),
        stringResource(R.string.reset_sent),
        stringResource(R.string.reset_mail_hint),
        R.drawable.auth_lock,
        onBack,
    ) {
        if (noMail) AuthHint(stringResource(R.string.auth_mail_unavailable), error = true)
        PrimaryButton(stringResource(R.string.auth_open_mail), openMail, Modifier.fillMaxWidth())
        SecondaryButton(stringResource(R.string.reset_back), onBack, Modifier.fillMaxWidth())
    }
}
