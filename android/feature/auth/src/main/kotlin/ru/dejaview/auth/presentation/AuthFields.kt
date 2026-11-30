package ru.dejaview.auth.presentation

import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import ru.dejaview.core.ui.components.DejaViewTextField
import ru.dejaview.core.ui.theme.DejaViewColors
import ru.dejaview.core.ui.theme.DejaViewType
import ru.dejaview.feature.auth.R

@Composable
internal fun AuthPassword(
    value: String,
    onChange: (String) -> Unit,
    label: String,
    enabled: Boolean,
    error: Boolean = false,
    allowReveal: Boolean = true,
) {
    var visible by remember { mutableStateOf(false) }
    DejaViewTextField(
        value,
        onChange,
        label,
        placeholder = label,
        enabled = enabled,
        isError = error,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
        visualTransformation = if (visible) VisualTransformation.None else PasswordVisualTransformation(),
        trailingIcon =
            if (allowReveal) {
                {
                    IconButton(onClick = { visible = !visible }) {
                        Icon(
                            painterResource(if (visible) R.drawable.auth_eye_off else R.drawable.auth_eye),
                            stringResource(if (visible) R.string.auth_hide else R.string.auth_show),
                            tint = if (visible) DejaViewColors.accent else DejaViewColors.mutedText,
                        )
                    }
                }
            } else {
                null
            },
    )
}

@Composable
internal fun AuthHint(
    text: String,
    error: Boolean = false,
) {
    Text(text, color = if (error) DejaViewColors.error else DejaViewColors.mutedText, style = DejaViewType.caption.authWrap())
}
