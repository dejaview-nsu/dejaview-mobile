package ru.dejaview.profile

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import ru.dejaview.contracts.session.SessionState
import ru.dejaview.core.ui.components.ScreenHeader
import ru.dejaview.core.ui.components.ScreenLayout
import ru.dejaview.core.ui.theme.DejaViewColors
import ru.dejaview.core.ui.theme.DejaViewShapes
import ru.dejaview.core.ui.theme.DejaViewType
import ru.dejaview.feature.profile.R
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle

@Composable
internal fun ProfileSettings(
    session: SessionState.Authenticated,
    details: ProfileDetails?,
    onPassword: () -> Unit,
    onLogout: () -> Unit,
    onBack: () -> Unit,
) {
    ScreenLayout(header = { ScreenHeader(stringResource(R.string.profile_settings), onBack) }, contentAlignment = Alignment.TopCenter) {
        Text(stringResource(R.string.profile_account_group), color = DejaViewColors.mutedText, style = DejaViewType.overline)
        Column(Modifier.fillMaxWidth().background(DejaViewColors.surface, DejaViewShapes.card)) {
            SettingsRow(stringResource(R.string.profile_username), session.username)
            if (details != null) {
                SettingsRow(stringResource(R.string.profile_birth_year), details.birthYear.toString())
                val date = DateTimeFormatter.ofLocalizedDate(FormatStyle.LONG).withZone(ZoneId.systemDefault()).format(details.registeredAt)
                SettingsRow(stringResource(R.string.profile_registration_date), date)
            }
            SettingsRow(stringResource(R.string.profile_change_password), onClick = onPassword)
        }
        Text(stringResource(R.string.profile_app_group), color = DejaViewColors.mutedText, style = DejaViewType.overline)
        Column(Modifier.fillMaxWidth().background(DejaViewColors.surface, DejaViewShapes.card)) {
            SettingsRow(stringResource(R.string.profile_movie_data), "TMDB")
        }
        Column(Modifier.fillMaxWidth().background(DejaViewColors.surface, DejaViewShapes.card)) {
            SettingsRow(stringResource(R.string.profile_logout), onClick = onLogout)
        }
    }
}

@Composable
private fun SettingsRow(
    label: String,
    value: String? = null,
    onClick: (() -> Unit)? = null,
) {
    val action = if (onClick == null) Modifier else Modifier.clickable(onClick = onClick)
    Row(
        Modifier
            .fillMaxWidth()
            .heightIn(min = 52.dp)
            .then(action)
            .padding(horizontal = 16.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(label, Modifier.weight(1f), style = DejaViewType.bodyMedium)
        if (value != null) Text(value, Modifier.weight(1f, fill = false), color = DejaViewColors.mutedText, style = DejaViewType.bodySmall)
        if (onClick != null) Text("›", color = DejaViewColors.mutedText, style = DejaViewType.title)
    }
    HorizontalDivider(color = DejaViewColors.elevated)
}
