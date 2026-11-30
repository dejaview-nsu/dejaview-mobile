package ru.dejaview.auth.presentation

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.AlertDialog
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
import ru.dejaview.auth.domain.validLogin
import ru.dejaview.core.ui.components.DejaViewTextField
import ru.dejaview.core.ui.components.PrimaryButton
import ru.dejaview.core.ui.theme.DejaViewColors
import ru.dejaview.core.ui.theme.DejaViewShapes
import ru.dejaview.core.ui.theme.DejaViewType
import ru.dejaview.feature.auth.R
import java.time.Year

@Composable
internal fun ProviderScreen(
    provider: AuthProvider,
    service: LoginService,
    onBack: () -> Unit,
    onReset: () -> Unit,
) {
    if (!DEMO_AUTH) {
        AlertDialog(
            onDismissRequest = onBack,
            title = { Text(stringResource(provider.label)) },
            text = { Text(stringResource(R.string.provider_unavailable), style = DejaViewType.body.authWrap()) },
            confirmButton = { TextButton(onClick = onBack) { Text(stringResource(R.string.auth_close)) } },
        )
        return
    }

    val model = viewModel<LoginViewModel>(key = "demo-provider-" + provider.name) { LoginViewModel(service) }
    val state by model.state.collectAsStateWithLifecycle()
    val cancel = {
        model.cancel()
        onBack()
    }
    BackHandler(onBack = cancel)
    val name = stringResource(provider.label)
    if (provider == AuthProvider.VK) {
        ProviderDetails(provider, name, state, cancel) { model.submit(it, "demo-provider", null) }
    } else {
        ProviderExisting(provider, name, state, cancel, onReset) { model.submit("demo_viewer", it, null) }
    }
}

@Composable
private fun ProviderDetails(
    provider: AuthProvider,
    name: String,
    state: LoginState,
    onBack: () -> Unit,
    onSubmit: (String) -> Unit,
) {
    var username by remember { mutableStateOf("demo_viewer") }
    var year by remember { mutableStateOf("") }
    AuthPage(onBack, stringResource(R.string.provider_almost), close = true) {
        ProviderProfileCard(provider, name)
        Spacer(Modifier.size(20.dp))
        AuthHeading(stringResource(R.string.provider_complete_title), stringResource(R.string.provider_complete_intro, name))
        Spacer(Modifier.size(24.dp))
        DejaViewTextField(username, { username = it }, stringResource(R.string.registration_username), enabled = !state.busy)
        AuthHint(stringResource(R.string.provider_username_hint))
        Spacer(Modifier.size(16.dp))
        DejaViewTextField(
            year,
            { year = it.filter(Char::isDigit).take(4) },
            stringResource(R.string.registration_year),
            placeholder = stringResource(R.string.provider_year_example),
            enabled = !state.busy,
        )
        AuthHint(stringResource(R.string.registration_year_hint))
        Spacer(Modifier.weight(1f))
        if (state.error != null) AuthHint(stringResource(R.string.auth_failure), error = true)
        AuthHint(stringResource(R.string.provider_demo_note))
        PrimaryButton(
            stringResource(R.string.provider_continue),
            { onSubmit(username.trim()) },
            Modifier.fillMaxWidth(),
            !state.busy && '@' !in username && validLogin(username.trim()) && (year.toIntOrNull() ?: 0) in 1900..Year.now().value,
        )
    }
}

@Composable
private fun ProviderExisting(
    provider: AuthProvider,
    name: String,
    state: LoginState,
    onBack: () -> Unit,
    onReset: () -> Unit,
    onSubmit: (String) -> Unit,
) {
    var password by remember { mutableStateOf("") }
    AuthPage(onBack, stringResource(R.string.auth_title), close = true) {
        Text(stringResource(R.string.provider_exists), style = DejaViewType.heading.authWrap())
        Spacer(Modifier.size(16.dp))
        ProviderCard(provider, stringResource(R.string.provider_link_intro, name))
        Spacer(Modifier.size(16.dp))
        DejaViewTextField("viewer@example.test", {}, stringResource(R.string.registration_email), enabled = false)
        Spacer(Modifier.size(12.dp))
        AuthPassword(password, { password = it }, stringResource(R.string.auth_password), !state.busy, state.error != null)
        TextButton(onClick = onReset, enabled = !state.busy, modifier = Modifier.align(Alignment.End)) {
            Text(stringResource(R.string.auth_forgot))
        }
        if (state.error != null) AuthHint(stringResource(R.string.auth_failure), error = true)
        PrimaryButton(
            stringResource(R.string.provider_link, name),
            { onSubmit(password) },
            Modifier.fillMaxWidth(),
            !state.busy && password == "demo",
        )
        Spacer(Modifier.weight(1f))
        AuthHint(stringResource(R.string.provider_link_help))
    }
}

@Composable
private fun ProviderProfileCard(
    provider: AuthProvider,
    name: String,
) {
    Surface(shape = DejaViewShapes.card, color = DejaViewColors.surface) {
        Row(
            Modifier.fillMaxWidth().padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Box(
                Modifier.size(48.dp).background(DejaViewColors.accentTint, CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                AuthIcon(R.drawable.auth_account)
            }
            Column(Modifier.weight(1f)) {
                Text(stringResource(R.string.provider_demo_account), style = DejaViewType.label.authWrap())
                AuthHint(stringResource(R.string.provider_demo_identity, name))
            }
            ProviderMark(provider)
        }
    }
}

@Composable
private fun ProviderCard(
    provider: AuthProvider,
    message: String,
) {
    Surface(shape = DejaViewShapes.field, color = DejaViewColors.surface) {
        Row(
            Modifier.fillMaxWidth().padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            ProviderMark(provider)
            Text(message, color = DejaViewColors.secondaryText, style = DejaViewType.body.authWrap())
        }
    }
}
