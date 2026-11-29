package ru.dejaview.movies.presentation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import ru.dejaview.core.ui.theme.DejaViewColors
import ru.dejaview.core.ui.theme.DejaViewShapes
import ru.dejaview.core.ui.theme.DejaViewSpacing
import ru.dejaview.core.ui.theme.DejaViewType
import ru.dejaview.feature.movies.R
import ru.dejaview.movies.domain.MovieDetails

@Composable
internal fun MovieCredits(movie: MovieDetails) {
    MovieSection(R.string.movie_detail_cast) {
        if (movie.actors.isEmpty()) {
            MovieSupportingText(stringResource(R.string.movie_detail_no_cast))
        } else {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(DejaViewSpacing.medium)) {
                items(movie.actors) { actor ->
                    Column(
                        Modifier.width(92.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(DejaViewSpacing.extraSmall),
                    ) {
                        MovieImage(actor.photoUrl, Modifier.size(72.dp), DejaViewShapes.pill)
                        Text(actor.name, style = DejaViewType.label, textAlign = TextAlign.Center)
                        actor.character?.let { MovieSupportingText(it, TextAlign.Center) }
                    }
                }
            }
        }
    }

    MovieSection(R.string.movie_detail_crew) {
        if (movie.crew.isEmpty()) MovieSupportingText(stringResource(R.string.movie_detail_no_crew))
        movie.crew.groupBy { it.role }.forEach { (role, people) ->
            MovieSupportingText(crewRole(role))
            Text(people.joinToString { it.name }, style = DejaViewType.bodyMedium)
        }
    }
}

@Composable
internal fun MovieSection(
    title: Int,
    content: @Composable () -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(DejaViewSpacing.small)) {
        Text(stringResource(title), Modifier.semantics { heading() }, style = DejaViewType.subheading)
        content()
    }
}

@Composable
internal fun MovieSupportingText(
    text: String,
    alignment: TextAlign = TextAlign.Start,
) {
    Text(text, style = DejaViewType.bodyMedium, color = DejaViewColors.secondaryText, textAlign = alignment)
}

@Composable
private fun crewRole(role: String): String =
    when (role) {
        "director" -> stringResource(R.string.movie_detail_director)
        "writer" -> stringResource(R.string.movie_detail_writer)
        "composer" -> stringResource(R.string.movie_detail_composer)
        "producer" -> stringResource(R.string.movie_detail_producer)
        else -> role
    }
