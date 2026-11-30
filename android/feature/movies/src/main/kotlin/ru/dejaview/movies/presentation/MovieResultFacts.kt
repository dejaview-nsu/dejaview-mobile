package ru.dejaview.movies.presentation

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import ru.dejaview.core.ui.theme.DejaViewColors
import ru.dejaview.core.ui.theme.DejaViewShapes
import ru.dejaview.core.ui.theme.DejaViewType
import ru.dejaview.model.MovieSummary
import ru.dejaview.movies.domain.MovieDetails

@Composable
internal fun MovieResultFacts(
    summary: MovieSummary,
    details: MovieDetails?,
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        val year = details?.year ?: summary.year
        val originalTitle = details?.originalTitle?.takeUnless { it == summary.title || it.isBlank() }
        val identity = listOfNotNull(originalTitle, year?.toString()).joinToString(" · ")
        if (identity.isNotEmpty()) {
            Text(identity, style = DejaViewType.bodySmall, color = DejaViewColors.paperSecondaryText)
        }
        if (details != null) {
            val badges = listOfNotNull(details.ageRating, movieDuration(details.runtimeMinutes))
            if (badges.isNotEmpty()) {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    for (badge in badges) {
                        Surface(
                            shape = DejaViewShapes.pill,
                            color = DejaViewColors.paper,
                            border = BorderStroke(1.dp, DejaViewColors.paperSecondaryText.copy(alpha = .24f)),
                        ) {
                            Text(
                                badge,
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                                style = DejaViewType.caption,
                                color = DejaViewColors.paperText,
                            )
                        }
                    }
                }
            }
            if (details.genres.isNotEmpty()) {
                Text(details.genres.joinToString(), style = DejaViewType.bodySmall, color = DejaViewColors.paperSecondaryText)
            }
        }
    }
}
