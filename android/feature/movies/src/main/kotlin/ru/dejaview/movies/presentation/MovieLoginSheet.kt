package ru.dejaview.movies.presentation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import ru.dejaview.core.ui.components.PrimaryButton
import ru.dejaview.core.ui.components.SecondaryButton
import ru.dejaview.core.ui.theme.DejaViewColors
import ru.dejaview.core.ui.theme.DejaViewSpacing
import ru.dejaview.feature.movies.R

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun MovieLoginSheet(
    onClose: () -> Unit,
    onLogin: () -> Unit,
    onRegister: (() -> Unit)?,
) {
    ModalBottomSheet(
        onDismissRequest = onClose,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = DejaViewColors.surface,
    ) {
        Column(
            Modifier.verticalScroll(rememberScrollState()).padding(DejaViewSpacing.screen),
            verticalArrangement = Arrangement.spacedBy(DejaViewSpacing.large),
        ) {
            MovieSection(R.string.movie_detail_login_title) {
                MovieSupportingText(stringResource(R.string.movie_detail_login_message))
            }
            PrimaryButton(stringResource(R.string.movie_detail_login), onLogin, Modifier.fillMaxWidth())
            if (onRegister != null) {
                SecondaryButton(stringResource(R.string.movie_detail_register), onRegister, Modifier.fillMaxWidth())
            }
            TextButton(onClick = onClose, modifier = Modifier.fillMaxWidth()) {
                Text(stringResource(R.string.movie_detail_continue))
            }
        }
    }
}
