package ru.dejaview.profile

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import ru.dejaview.contracts.session.SessionState
import ru.dejaview.core.ui.theme.DejaViewColors
import ru.dejaview.core.ui.theme.DejaViewType
import ru.dejaview.feature.profile.R

@Composable
internal fun ProfileIdentity(
    account: SessionState.Authenticated,
    onSettings: () -> Unit,
) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(14.dp), verticalAlignment = Alignment.CenterVertically) {
        Surface(Modifier.size(64.dp), shape = CircleShape, color = DejaViewColors.accent) {
            Box(contentAlignment = Alignment.Center) {
                Icon(painterResource(R.drawable.profile_person), null, Modifier.size(30.dp), tint = DejaViewColors.onAccent)
                if (account.avatarUrl != null) {
                    AsyncImage(account.avatarUrl, contentDescription = null, Modifier.matchParentSize(), contentScale = ContentScale.Crop)
                }
            }
        }
        Text(account.username, Modifier.weight(1f), style = DejaViewType.heading)
        IconButton(onClick = onSettings) {
            Icon(painterResource(R.drawable.profile_settings), stringResource(R.string.profile_settings))
        }
    }
}
