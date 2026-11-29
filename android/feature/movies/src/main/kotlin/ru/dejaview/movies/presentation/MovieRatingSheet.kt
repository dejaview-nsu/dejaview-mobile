package ru.dejaview.movies.presentation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import ru.dejaview.core.ui.components.PrimaryButton
import ru.dejaview.core.ui.theme.DejaViewColors
import ru.dejaview.core.ui.theme.DejaViewSpacing
import ru.dejaview.feature.movies.R
import ru.dejaview.movies.domain.MovieDetails

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
internal fun MovieRatingSheet(
    movie: MovieDetails,
    current: Int?,
    onClose: () -> Unit,
    onSave: (Int?) -> Unit,
) {
    var selected by rememberSaveable(current) { mutableStateOf(current) }
    ModalBottomSheet(
        onDismissRequest = onClose,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = DejaViewColors.surface,
    ) {
        Column(
            Modifier
                .verticalScroll(rememberScrollState())
                .padding(horizontal = DejaViewSpacing.screen)
                .padding(bottom = DejaViewSpacing.large),
            verticalArrangement = Arrangement.spacedBy(DejaViewSpacing.medium),
        ) {
            MovieSection(R.string.movie_detail_rating_title) { MovieSupportingText(movie.title) }
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(DejaViewSpacing.small),
                maxItemsInEachRow = if (LocalDensity.current.fontScale > 1.3f) 3 else 5,
            ) {
                for (rating in 1..10) {
                    val description = stringResource(R.string.movie_detail_rating_choice, rating)
                    FilterChip(
                        selected == rating,
                        onClick = { selected = rating },
                        label = { Text(rating.toString()) },
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp).semantics { contentDescription = description },
                    )
                }
            }
            val choice = selected
            if (choice != null) MovieSupportingText(stringResource(R.string.movie_detail_rating_choice, choice))
            PrimaryButton(
                stringResource(R.string.movie_detail_rating_save),
                onClick = { choice?.let(onSave) },
                modifier = Modifier.fillMaxWidth(),
                enabled = choice != null,
            )
            if (current != null) {
                TextButton(onClick = { onSave(null) }) { Text(stringResource(R.string.movie_detail_rating_remove)) }
            }
        }
    }
}
