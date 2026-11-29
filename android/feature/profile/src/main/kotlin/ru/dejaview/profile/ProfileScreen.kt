package ru.dejaview.profile

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import coil3.compose.AsyncImage
import ru.dejaview.contracts.session.SessionState
import ru.dejaview.core.ui.components.ScreenHeader
import ru.dejaview.core.ui.components.ScreenLayout
import ru.dejaview.core.ui.components.SecondaryButton
import ru.dejaview.feature.profile.R

@Composable
fun ProfileScreen(
    session: SessionState,
    onBack: () -> Unit,
    onLogin: () -> Unit,
    onLibrary: () -> Unit,
    onHistory: () -> Unit,
    onLogout: () -> Unit,
) {
    ScreenLayout(header = { ScreenHeader(stringResource(R.string.profile_title), onBack) }) {
        when (session) {
            is SessionState.Authenticated -> {
                if (session.avatarUrl != null) AsyncImage(session.avatarUrl, contentDescription = null)
                Text(session.username)
                SecondaryButton(stringResource(R.string.profile_library), onLibrary, Modifier.fillMaxWidth())
                SecondaryButton(stringResource(R.string.profile_logout), onLogout, Modifier.fillMaxWidth())
            }
            SessionState.Initializing -> Text(stringResource(R.string.profile_loading))
            else -> SecondaryButton(stringResource(R.string.profile_login), onLogin, Modifier.fillMaxWidth())
        }
        if (session != SessionState.Initializing) {
            SecondaryButton(stringResource(R.string.profile_history), onHistory, Modifier.fillMaxWidth())
        }
    }
}
