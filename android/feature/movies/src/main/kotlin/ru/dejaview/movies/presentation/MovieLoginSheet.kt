package ru.dejaview.movies.presentation

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ru.dejaview.core.ui.components.PrimaryButton
import ru.dejaview.core.ui.components.SecondaryButton
import ru.dejaview.core.ui.theme.DejaViewColors
import ru.dejaview.core.ui.theme.DejaViewShapes
import ru.dejaview.core.ui.theme.DejaViewType
import ru.dejaview.feature.movies.R

@Composable
internal fun MovieLoginSheet(
    onClose: () -> Unit,
    onLogin: () -> Unit,
    onRegister: (() -> Unit)?,
) {
    MovieSheet(onClose) {
        Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(14.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(
                    Modifier.size(52.dp).background(DejaViewColors.accentTint, RoundedCornerShape(16.dp)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        painterResource(ru.dejaview.core.ui.R.drawable.dv_bookmark),
                        null,
                        Modifier.size(26.dp),
                        tint = DejaViewColors.accent,
                    )
                }
                Text(
                    stringResource(R.string.movie_detail_login_title),
                    Modifier.weight(1f),
                    style = DejaViewType.heading.copy(fontSize = 19.sp, lineHeight = 24.sp),
                )
            }
            MovieSupportingText(stringResource(R.string.movie_detail_login_message))
            PrimaryButton(stringResource(R.string.movie_detail_login), onLogin, Modifier.fillMaxWidth())
            if (onRegister != null) SecondaryButton(stringResource(R.string.movie_detail_register), onRegister, Modifier.fillMaxWidth())
            TextButton(onClick = onClose, modifier = Modifier.fillMaxWidth()) {
                Text(stringResource(R.string.movie_detail_continue), style = DejaViewType.label)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun MovieSheet(
    onClose: () -> Unit,
    content: @Composable ColumnScope.() -> Unit,
) {
    ModalBottomSheet(
        onDismissRequest = onClose,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = DejaViewColors.surface,
        scrimColor = DejaViewColors.scrim,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        dragHandle = {
            Box(
                Modifier
                    .padding(top = 12.dp, bottom = 20.dp)
                    .size(36.dp, 4.dp)
                    .background(DejaViewColors.strongBorder, DejaViewShapes.pill),
            )
        },
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 20.dp),
            content = content,
        )
    }
}
