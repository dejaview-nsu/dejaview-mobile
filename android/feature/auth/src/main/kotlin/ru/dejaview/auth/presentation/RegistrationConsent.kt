package ru.dejaview.auth.presentation

import android.content.ActivityNotFoundException
import android.content.Intent
import androidx.compose.foundation.layout.Row
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.core.net.toUri
import ru.dejaview.core.ui.theme.DejaViewColors
import ru.dejaview.core.ui.theme.DejaViewType
import ru.dejaview.feature.auth.BuildConfig
import ru.dejaview.feature.auth.R

@Composable
internal fun RegistrationConsent(
    accepted: Boolean,
    enabled: Boolean,
    onChange: (Boolean) -> Unit,
) {
    val context = LocalContext.current
    var unavailable by remember { mutableStateOf(false) }
    Row(verticalAlignment = Alignment.CenterVertically) {
        Checkbox(accepted, onChange, enabled = enabled && (DEMO_AUTH || BuildConfig.TERMS_URL.isNotEmpty()))
        TextButton(onClick = {
            if (BuildConfig.TERMS_URL.isNotEmpty()) {
                try {
                    context.startActivity(Intent(Intent.ACTION_VIEW, BuildConfig.TERMS_URL.toUri()))
                } catch (_: ActivityNotFoundException) {
                    unavailable = true
                }
            } else {
                unavailable = true
            }
        }) {
            Text(
                stringResource(R.string.registration_consent),
                color = DejaViewColors.secondaryText,
                style = DejaViewType.bodySmall.authWrap(),
            )
        }
    }
    if (unavailable) AuthHint(stringResource(R.string.registration_terms_unavailable), error = true)
}
