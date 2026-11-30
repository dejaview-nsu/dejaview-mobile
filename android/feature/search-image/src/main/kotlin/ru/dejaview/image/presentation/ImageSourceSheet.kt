package ru.dejaview.image.presentation

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import ru.dejaview.core.ui.components.SecondaryButton
import ru.dejaview.core.ui.theme.DejaViewColors
import ru.dejaview.core.ui.theme.DejaViewShapes
import ru.dejaview.core.ui.theme.DejaViewSpacing
import ru.dejaview.core.ui.theme.DejaViewType
import ru.dejaview.feature.searchimage.R
import ru.dejaview.core.ui.R as CoreR

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun ImageSourceSheet(
    onGallery: () -> Unit,
    onCamera: () -> Unit,
    onClipboard: () -> Unit,
    onDismiss: () -> Unit,
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        shape = DejaViewShapes.sheet,
        containerColor = DejaViewColors.surface,
        scrimColor = DejaViewColors.scrim.copy(alpha = .92f),
        dragHandle = {
            Box(
                Modifier
                    .padding(top = 12.dp, bottom = 12.dp)
                    .size(36.dp, 4.dp)
                    .background(DejaViewColors.strongBorder, DejaViewShapes.pill),
            )
        },
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = DejaViewSpacing.screen)
                .padding(top = DejaViewSpacing.extraSmall, bottom = DejaViewSpacing.extraLarge),
            verticalArrangement = Arrangement.spacedBy(DejaViewSpacing.small),
        ) {
            Text(stringResource(R.string.image_source_title), style = DejaViewType.subheading)
            ImageSource(R.string.image_gallery, R.string.image_gallery_hint, CoreR.drawable.dv_search_image, onGallery)
            ImageSource(R.string.image_camera, R.string.image_camera_hint, R.drawable.image_camera, onCamera)
            ImageSource(R.string.image_clipboard, R.string.image_clipboard_hint, R.drawable.image_clipboard, onClipboard)
            SecondaryButton(stringResource(R.string.image_source_cancel), onDismiss, Modifier.fillMaxWidth())
        }
    }
}

@Composable
private fun ImageSource(
    title: Int,
    detail: Int,
    icon: Int,
    onClick: () -> Unit,
) {
    Surface(onClick = onClick, color = DejaViewColors.surface, modifier = Modifier.fillMaxWidth(), shape = DejaViewShapes.card) {
        Row(
            Modifier.padding(vertical = DejaViewSpacing.medium),
            horizontalArrangement = Arrangement.spacedBy(DejaViewSpacing.large),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Surface(shape = DejaViewShapes.poster, color = DejaViewColors.elevated) {
                Icon(
                    painterResource(icon),
                    contentDescription = null,
                    modifier = Modifier.padding(DejaViewSpacing.medium),
                    tint = DejaViewColors.accent,
                )
            }
            Column(Modifier.weight(1f)) {
                Text(stringResource(title), style = DejaViewType.label)
                Text(stringResource(detail), style = DejaViewType.bodySmall, color = DejaViewColors.secondaryText)
            }
        }
    }
}
