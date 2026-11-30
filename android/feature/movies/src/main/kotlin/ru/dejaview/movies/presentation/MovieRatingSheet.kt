package ru.dejaview.movies.presentation

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ru.dejaview.core.ui.components.DejaViewSheet
import ru.dejaview.core.ui.components.PrimaryButton
import ru.dejaview.core.ui.theme.DejaViewColors
import ru.dejaview.core.ui.theme.DejaViewShapes
import ru.dejaview.core.ui.theme.DejaViewType
import ru.dejaview.feature.movies.R
import ru.dejaview.movies.domain.MovieDetails

@Composable
internal fun MovieRatingSheet(
    movie: MovieDetails,
    current: Int?,
    watched: Boolean,
    onClose: () -> Unit,
    onWriteReview: (() -> Unit)?,
    onSave: (Int?, Boolean) -> Unit,
) {
    var selected by rememberSaveable(current) { mutableStateOf(current) }
    var markWatched by rememberSaveable(watched) { mutableStateOf(false) }
    DejaViewSheet(onClose) {
        Column(verticalArrangement = Arrangement.spacedBy(20.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(14.dp), verticalAlignment = Alignment.CenterVertically) {
                MovieImage(movie.posterUrl, Modifier.size(48.dp, 72.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        stringResource(R.string.movie_detail_rating_title),
                        style = DejaViewType.heading.copy(fontSize = 19.sp, lineHeight = 24.sp),
                    )
                    MovieSupportingText(listOfNotNull(movie.title, movie.year?.toString()).joinToString(" · "))
                }
            }
            ScoreGrid(selected) { selected = it }
            val score = selected
            if (score != null) {
                Text(
                    stringResource(R.string.movie_detail_rating_selection, score, stringResource(scoreDescription(score))),
                    Modifier.align(Alignment.CenterHorizontally),
                    color = DejaViewColors.accent,
                    style = DejaViewType.bodySmallMedium,
                    textAlign = TextAlign.Center,
                )
            }
            Row(
                Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .background(DejaViewColors.navigation, DejaViewShapes.field)
                    .toggleable(watched || markWatched, enabled = !watched, role = Role.Checkbox, onValueChange = { markWatched = it })
                    .padding(horizontal = 14.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Checkbox(
                    checked = watched || markWatched,
                    onCheckedChange = null,
                    colors = CheckboxDefaults.colors(checkedColor = DejaViewColors.accent, checkmarkColor = DejaViewColors.onAccent),
                )
                Text(stringResource(R.string.movie_detail_mark_watched), Modifier.weight(1f), style = DejaViewType.bodyMedium)
            }
            PrimaryButton(
                stringResource(R.string.movie_detail_rating_save),
                { score?.let { onSave(it, markWatched) } },
                Modifier.fillMaxWidth(),
                enabled = score != null,
            )
        }
        if (current != null || onWriteReview != null) {
            Row(Modifier.fillMaxWidth().padding(top = 8.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                if (onWriteReview != null) {
                    TextButton(onClick = onWriteReview, modifier = Modifier.weight(1f, fill = false)) {
                        Text(stringResource(R.string.movie_review_write_from_rating))
                    }
                }
                if (current != null) {
                    TextButton(onClick = { onSave(null, false) }, modifier = Modifier.weight(1f, fill = false)) {
                        Text(stringResource(R.string.movie_detail_rating_remove), color = DejaViewColors.error)
                    }
                }
            }
        }
    }
}

private fun scoreDescription(score: Int): Int =
    when (score) {
        in 9..10 -> R.string.movie_detail_rating_excellent
        in 7..8 -> R.string.movie_detail_rating_good
        in 5..6 -> R.string.movie_detail_rating_average_quality
        else -> R.string.movie_detail_rating_poor
    }

@Composable
private fun ScoreGrid(
    selected: Int?,
    onSelect: (Int) -> Unit,
) {
    BoxWithConstraints(Modifier.fillMaxWidth().selectableGroup()) {
        val columns = if (maxWidth < 300.dp || LocalDensity.current.fontScale > 1.35f) 3 else 5
        val cellWidth = (maxWidth - 8.dp * (columns - 1)) / columns
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            (1..10).chunked(columns).forEach { scores ->
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    for (score in scores) ScoreCell(score, selected == score, Modifier.size(cellWidth, 56.dp)) { onSelect(score) }
                }
            }
        }
    }
}

@Composable
private fun ScoreCell(
    score: Int,
    selected: Boolean,
    modifier: Modifier,
    onSelect: () -> Unit,
) {
    val label = stringResource(R.string.movie_detail_rating_choice, score)
    Surface(
        modifier = modifier.selectable(selected, role = Role.RadioButton, onClick = onSelect).semantics { contentDescription = label },
        shape = RoundedCornerShape(16.dp),
        color = if (selected) DejaViewColors.accent else DejaViewColors.navigation,
        border = if (selected) null else BorderStroke(1.dp, DejaViewColors.strongBorder),
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(score.toString(), style = DejaViewType.subheading, color = if (selected) DejaViewColors.onAccent else DejaViewColors.text)
        }
    }
}
