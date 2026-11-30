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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import ru.dejaview.core.ui.components.DejaViewSheet
import ru.dejaview.core.ui.theme.DejaViewColors
import ru.dejaview.core.ui.theme.DejaViewShapes
import ru.dejaview.core.ui.theme.DejaViewType
import ru.dejaview.feature.library.R
import ru.dejaview.library.domain.ListedMovie
import ru.dejaview.model.MovieList

@Composable
internal fun LibraryRow(
    entry: ListedMovie,
    list: MovieList,
    enabled: Boolean,
    onFilm: () -> Unit,
    onRemove: () -> Unit,
    onRating: (Int?) -> Unit,
    onMarkWatched: (() -> Unit)?,
) {
    var expanded by rememberSaveable { mutableStateOf(false) }
    var ratingOpen by rememberSaveable { mutableStateOf(false) }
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
            val actions = stringResource(R.string.library_actions)
            IconButton(onClick = { expanded = true }, enabled = enabled, modifier = Modifier.semantics { contentDescription = actions }) {
                Text("⋮", color = DejaViewColors.mutedText, style = DejaViewType.title)
            }
        }
        HorizontalDivider(color = DejaViewColors.elevated)
    }
    if (expanded) {
        DejaViewSheet(onClose = { expanded = false }) {
            Text(entry.movie.title, Modifier.padding(bottom = 12.dp), style = DejaViewType.subheading)
            LibraryAction(stringResource(R.string.library_open)) {
                expanded = false
                onFilm()
            }
            if (onMarkWatched != null) {
                LibraryAction(stringResource(R.string.library_mark_watched)) {
                    expanded = false
                    onMarkWatched()
                }
            }
            LibraryAction(stringResource(R.string.rating_add)) {
                expanded = false
                ratingOpen = true
            }
            val remove = if (list == MovieList.WATCHLIST) R.string.library_remove_wanted else R.string.library_remove_watched
            LibraryAction(stringResource(remove), destructive = true) {
                expanded = false
                onRemove()
            }
        }
    }
    if (ratingOpen) RatingDialog(entry.userRating, enabled, { ratingOpen = false }, onRating)
}

@Composable
private fun LibraryAction(
    label: String,
    destructive: Boolean = false,
    onClick: () -> Unit,
) {
    HorizontalDivider(color = DejaViewColors.elevated)
    Box(
        Modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(vertical = 8.dp),
        contentAlignment = Alignment.CenterStart,
    ) {
        Text(label, color = if (destructive) DejaViewColors.error else DejaViewColors.text, style = DejaViewType.body)
    }
}
