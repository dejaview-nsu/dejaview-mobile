package ru.dejaview.profile

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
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
                ProfileAvatar(session)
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

@Composable
private fun ProfileAvatar(account: SessionState.Authenticated) {
    Surface(Modifier.size(64.dp), shape = CircleShape, color = MaterialTheme.colorScheme.surfaceVariant) {
        Box(contentAlignment = Alignment.Center) {
            Text(account.username.take(1).uppercase(), style = MaterialTheme.typography.headlineSmall)
            if (account.avatarUrl != null) {
                AsyncImage(account.avatarUrl, contentDescription = null, Modifier.matchParentSize(), contentScale = ContentScale.Crop)
            }
        }
    }
}
