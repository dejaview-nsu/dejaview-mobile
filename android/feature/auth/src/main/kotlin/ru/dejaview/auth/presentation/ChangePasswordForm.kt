package ru.dejaview.auth.presentation

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.material3.HorizontalDivider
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
import ru.dejaview.auth.domain.passwordChecks
import ru.dejaview.contracts.AppError
import ru.dejaview.core.ui.components.PrimaryButton
import ru.dejaview.core.ui.components.ScreenHeader
import ru.dejaview.core.ui.components.ScreenLayout
import ru.dejaview.core.ui.theme.DejaViewColors
import ru.dejaview.feature.auth.R

@Composable
internal fun ChangePasswordForm(
    hasPassword: Boolean,
    busy: Boolean,
    error: AppError?,
    onSave: (String, String) -> Unit,
    onReset: () -> Unit,
    onBack: () -> Unit,
) {
    var current by remember { mutableStateOf("") }
    var replacement by remember { mutableStateOf("") }
    var confirmation by remember { mutableStateOf("") }
    val currentInvalid = (error as? AppError.Validation)?.field == "current_password"
    val mismatch = confirmation.isNotEmpty() && confirmation != replacement
    val same = hasPassword && replacement.isNotEmpty() && replacement == current
    val enabled =
        !busy && (!hasPassword || current.isNotEmpty()) && !same &&
            passwordChecks(replacement).complete && replacement == confirmation
    ScreenLayout(
        modifier = Modifier.imePadding(),
        header = { ScreenHeader(stringResource(R.string.change_password_title), onBack) },
        actions = {
            val submit = if (busy) R.string.change_password_saving else R.string.change_password_submit
            PrimaryButton(stringResource(submit), { onSave(current, replacement) }, Modifier.fillMaxWidth(), enabled = enabled)
        },
        contentAlignment = Alignment.TopCenter,
    ) {
        if (hasPassword) {
            AuthPassword(current, { current = it }, stringResource(R.string.change_password_current), !busy, currentInvalid, false)
            if (currentInvalid) AuthHint(stringResource(R.string.change_password_current_error), error = true)
            TextButton(onClick = onReset, enabled = !busy) { Text(stringResource(R.string.change_password_forgot)) }
            HorizontalDivider(color = DejaViewColors.elevated)
        }
        AuthPassword(replacement, { replacement = it }, stringResource(R.string.change_password_new), !busy, same, false)
        AuthHint(stringResource(if (same) R.string.change_password_same else R.string.change_password_rules), error = same)
        AuthPassword(confirmation, { confirmation = it }, stringResource(R.string.change_password_confirmation), !busy, mismatch, false)
        if (mismatch) AuthHint(stringResource(R.string.change_password_mismatch), error = true)
        AuthHint(stringResource(R.string.change_password_mail))
        if (error != null && !currentInvalid) AuthHint(stringResource(R.string.change_password_failed), error = true)
    }
}
