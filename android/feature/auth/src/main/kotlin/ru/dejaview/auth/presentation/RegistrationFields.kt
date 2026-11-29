package ru.dejaview.auth.presentation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import ru.dejaview.auth.domain.PasswordChecks
import ru.dejaview.auth.domain.passwordChecks
import ru.dejaview.auth.domain.validLogin
import ru.dejaview.core.ui.components.DejaViewTextField
import ru.dejaview.core.ui.components.PrimaryButton
import ru.dejaview.core.ui.theme.DejaViewColors
import ru.dejaview.core.ui.theme.DejaViewType
import ru.dejaview.feature.auth.R
import java.time.Year

@Composable
internal fun RegistrationFields(
    state: RegistrationState,
    onSubmit: (String, String, Int, String) -> Unit,
    onLogin: () -> Unit,
) {
    var username by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var birthYear by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var consent by remember { mutableStateOf(false) }
    val enabled = !state.busy && state.waitSeconds == 0L
    val year = birthYear.toIntOrNull()
    val yearValid = year != null && year in 1900..Year.now().value
    val checks = passwordChecks(password)
    val nameValid = '@' !in username && validLogin(username.trim())
    val emailValid = '@' in email && validLogin(email.trim())
    val takenEmail = state.error?.code == "AUTH_EMAIL_TAKEN"
    val takenUsername = state.error?.code == "AUTH_USERNAME_TAKEN"
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            DejaViewTextField(
                username,
                { username = it },
                stringResource(R.string.registration_username),
                enabled = enabled,
                isError = takenUsername,
            )
            AuthHint(
                stringResource(if (takenUsername) R.string.registration_name_taken else R.string.registration_username_hint),
                takenUsername,
            )
        }
        Column {
            DejaViewTextField(
                email,
                { email = it },
                stringResource(R.string.registration_email),
                enabled = enabled,
                isError = takenEmail,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
            )
            if (takenEmail) {
                TextButton(onClick = onLogin) {
                    Text(stringResource(R.string.registration_email_login), style = DejaViewType.caption.authWrap())
                }
            }
        }
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            DejaViewTextField(
                birthYear,
                { birthYear = it.filter { c -> c in '0'..'9' }.take(4) },
                stringResource(R.string.registration_year),
                enabled = enabled,
                isError = birthYear.length == 4 && !yearValid,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            )
            AuthHint(stringResource(R.string.registration_year_hint))
        }
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            AuthPassword(password, { password = it }, stringResource(R.string.auth_password), enabled, allowReveal = false)
            PasswordChecklist(checks)
        }
        RegistrationConsent(consent, enabled, onChange = { consent = it })
        RegistrationFeedback(state)
        if (state.waitSeconds > 0) AuthHint(stringResource(R.string.auth_wait, state.waitSeconds))
        PrimaryButton(
            stringResource(R.string.registration_submit),
            { if (year != null) onSubmit(username, email, year, password) },
            Modifier.fillMaxWidth(),
            enabled && nameValid && emailValid && yearValid && checks.complete && consent,
        )
    }
}

@Composable
private fun PasswordChecklist(checks: PasswordChecks) {
    val labels = listOf(R.string.password_length_short, R.string.password_case_short, R.string.password_digit, R.string.password_special)
    FlowRow(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        labels.zip(listOf(checks.length, checks.mixedCase, checks.digit, checks.special)).forEach { (label, passed) ->
            Text(
                stringResource(if (passed) R.string.password_check else R.string.password_pending, stringResource(label)),
                color = if (passed) DejaViewColors.success else DejaViewColors.mutedText,
                style = DejaViewType.caption.authWrap(),
            )
        }
    }
}
