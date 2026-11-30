package ru.dejaview.library.presentation

import android.net.Uri
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import coil3.compose.AsyncImage
import ru.dejaview.core.ui.components.MovieCard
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
        MovieCard(
            entry.movie,
            onClick = onFilm,
            poster =
                url?.let { model ->
                    { AsyncImage(model, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop) }
                },
        )
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                entry.averageRating?.let { Text(stringResource(R.string.library_average, it), style = DejaViewType.caption) }
                entry.userRating?.let { Text(stringResource(R.string.library_user_rating, it), style = DejaViewType.caption) }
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
    }
}
