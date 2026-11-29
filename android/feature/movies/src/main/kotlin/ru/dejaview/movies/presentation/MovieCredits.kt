package ru.dejaview.movies.presentation

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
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
import ru.dejaview.movies.domain.MovieActor
import ru.dejaview.movies.domain.MovieDetails

@Composable
internal fun MovieCredits(
    movie: MovieDetails,
    onShowCast: () -> Unit,
) {
    Column {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = DejaViewSpacing.screen),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            SectionHeading(stringResource(R.string.movie_detail_cast))
            if (movie.actors.isNotEmpty()) TextButton(onClick = onShowCast) { Text(stringResource(R.string.movie_detail_all_cast)) }
        }
        if (movie.actors.isEmpty()) {
            Text(
                stringResource(R.string.movie_detail_no_cast),
                Modifier.padding(horizontal = DejaViewSpacing.screen),
                color = DejaViewColors.secondaryText,
                style = DejaViewType.bodyMedium,
            )
        } else {
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                contentPadding = PaddingValues(horizontal = DejaViewSpacing.screen),
            ) {
                items(movie.actors) { actor -> ActorTile(actor) }
            }
        }
        Column(Modifier.padding(horizontal = DejaViewSpacing.screen).padding(top = 24.dp)) {
            MovieSection(R.string.movie_detail_crew) {
                if (movie.crew.isEmpty()) MovieSupportingText(stringResource(R.string.movie_detail_no_crew))
                movie.crew.groupBy { it.role }.forEach { (role, people) ->
                    CrewRow(crewRole(role), people.joinToString { it.name })
                }
            }
        }
    }
}

@Composable
internal fun MovieCastScreen(
    movie: MovieDetails,
    onBack: () -> Unit,
) {
    BackHandler(onBack = onBack)
    Column(Modifier.fillMaxSize().navigationBarsPadding()) {
        MovieTopBar(onBack, title = stringResource(R.string.movie_detail_cast))
        LazyColumn(
            contentPadding = PaddingValues(DejaViewSpacing.screen),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            items(movie.actors) { actor ->
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    MovieImage(actor.photoUrl, Modifier.size(48.dp), DejaViewShapes.pill, avatar = true)
                    Column {
                        Text(actor.name, style = DejaViewType.label)
                        actor.character?.let { MovieSupportingText(it) }
                    }
                }
            }
        }
    }
}

@Composable
private fun ActorTile(actor: MovieActor) {
    val width = if (LocalDensity.current.fontScale > 1.25f) 132.dp else 92.dp
    Column(
        Modifier.width(width),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        MovieImage(actor.photoUrl, Modifier.size(76.dp), DejaViewShapes.pill, avatar = true)
        Text(actor.name, Modifier.padding(top = 4.dp), style = DejaViewType.bodySmallMedium, textAlign = TextAlign.Center)
        actor.character?.let { Text(it, style = DejaViewType.caption, color = DejaViewColors.mutedText, textAlign = TextAlign.Center) }
    }
}

@Composable
private fun CrewRow(
    role: String,
    names: String,
) {
    val stacked = LocalDensity.current.fontScale > 1.35f
    if (stacked) {
        Column {
            MovieSupportingText(role)
            Text(names, style = DejaViewType.bodyMedium)
        }
    } else {
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            BoxWithCrewRole(role)
            Text(names, Modifier.weight(1f), style = DejaViewType.bodyMedium)
        }
    }
}

@Composable
private fun BoxWithCrewRole(role: String) {
    Text(role, Modifier.width(110.dp), color = DejaViewColors.mutedText, style = DejaViewType.bodyMedium)
}

@Composable
internal fun MovieSection(
    title: Int,
    content: @Composable () -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        SectionHeading(stringResource(title))
        content()
    }
}

@Composable
internal fun SectionHeading(title: String) {
    Text(title, Modifier.semantics { heading() }, style = DejaViewType.subheading)
}

@Composable
internal fun MovieSupportingText(text: String) {
    Text(text, style = DejaViewType.body, color = DejaViewColors.secondaryText)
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
