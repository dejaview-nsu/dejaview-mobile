package ru.dejaview.library.presentation

import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import ru.dejaview.core.ui.theme.DejaViewColors
import ru.dejaview.core.ui.theme.DejaViewShapes
import ru.dejaview.core.ui.theme.DejaViewType
import ru.dejaview.feature.library.R
import ru.dejaview.library.domain.ListedMovie

@Composable
internal fun LibraryRow(
    entry: ListedMovie,
    enabled: Boolean,
    onFilm: () -> Unit,
    onRemove: () -> Unit,
    onMarkWatched: (() -> Unit)?,
) {
    var expanded by remember { mutableStateOf(false) }
    val url =
        remember(entry.movie.posterUrl) {
            entry.movie.posterUrl?.takeIf { Uri.parse(it).let { uri -> uri.scheme == "https" && !uri.host.isNullOrBlank() } }
        }
    Column {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(
                Modifier.weight(1f).clickable(role = Role.Button, onClick = onFilm).padding(vertical = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(Modifier.size(56.dp, 84.dp).clip(DejaViewShapes.poster).background(DejaViewColors.accentTint)) {
                    if (url != null) AsyncImage(url, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
                }
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text(entry.movie.title, style = DejaViewType.label)
                    val metadata =
                        listOfNotNull(
                            entry.movie.year?.toString(),
                            entry.averageRating?.let { stringResource(R.string.library_average, it) },
                        ).joinToString(" · ")
                    if (metadata.isNotEmpty()) Text(metadata, color = DejaViewColors.secondaryText, style = DejaViewType.bodySmall)
                }
            }
            Box {
                TextButton(onClick = { expanded = true }, enabled = enabled) {
                    Text(stringResource(R.string.library_actions))
                }
                DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
                    DropdownMenuItem(text = { Text(stringResource(R.string.library_open)) }, onClick = {
                        expanded = false
                        onFilm()
                    })
                    DropdownMenuItem(text = { Text(stringResource(R.string.library_remove)) }, onClick = {
                        expanded = false
                        onRemove()
                    })
                    if (onMarkWatched != null) {
                        DropdownMenuItem(text = { Text(stringResource(R.string.library_mark_watched)) }, onClick = {
                            expanded = false
                            onMarkWatched()
                        })
                    }
                }
            }
        }
        HorizontalDivider(color = DejaViewColors.elevated)
    }
}
