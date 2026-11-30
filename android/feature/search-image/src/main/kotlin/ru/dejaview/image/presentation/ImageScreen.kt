package ru.dejaview.image.presentation

import android.net.Uri
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import ru.dejaview.core.ui.components.PrimaryButton
import ru.dejaview.core.ui.components.ScreenHeader
import ru.dejaview.core.ui.components.ScreenLayout
import ru.dejaview.core.ui.theme.DejaViewType
import ru.dejaview.feature.searchimage.R
import ru.dejaview.core.ui.R as CoreR

@Composable
internal fun ImageScreen(
    state: ImageState,
    preview: Uri?,
    onPick: () -> Unit,
    onSearch: () -> Unit,
    onCancel: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier,
    rejectedLabel: String?,
) {
    val title = stringResource(R.string.image_title)
    if (state.error != null) {
        ImageErrorPage(state, title, onPick, onSearch, onClose, modifier, rejectedLabel)
        return
    }
    if (state.searching) {
        ImageSearchProgress(state, onCancel, modifier)
        return
    }
    val importing = state.phase == ImagePhase.Importing
    ScreenLayout(
        modifier,
        header = { ScreenHeader(title, onClose, close = preview == null) },
        contentAlignment = if (preview == null) Alignment.Center else Alignment.TopCenter,
        actions = {
            if (preview == null) {
                PrimaryButton(stringResource(R.string.image_pick), onPick, Modifier.fillMaxWidth(), enabled = !importing)
            } else {
                PrimaryButton(
                    stringResource(R.string.image_submit),
                    onSearch,
                    Modifier.fillMaxWidth(),
                    enabled = !importing,
                    icon = painterResource(CoreR.drawable.dv_find),
                )
            }
        },
    ) {
        if (preview == null) {
            Image(painterResource(CoreR.drawable.dv_search_image), null, Modifier.fillMaxWidth().height(84.dp))
        } else {
            ImagePreview(preview)
            TextButton(onClick = onPick, enabled = !importing) {
                Text(stringResource(R.string.image_replace), style = DejaViewType.button)
            }
        }
        if (importing || preview == null) {
            Text(
                stringResource(if (importing) R.string.image_importing else R.string.image_guide),
                modifier = Modifier.fillMaxWidth(),
                style = DejaViewType.body,
                textAlign = TextAlign.Center,
            )
        }
    }
}
