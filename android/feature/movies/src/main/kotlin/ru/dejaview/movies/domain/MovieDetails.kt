package ru.dejaview.movies.domain

import ru.dejaview.contracts.AppResult
import ru.dejaview.model.MovieId

internal data class MovieDetails(
    val id: MovieId,
    val title: String,
    val originalTitle: String,
    val year: Int? = null,
    val ageRating: String? = null,
    val posterUrl: String? = null,
    val runtimeMinutes: Int? = null,
    val overview: String? = null,
    val genres: List<String> = emptyList(),
    val countries: List<String> = emptyList(),
    val actors: List<MovieActor> = emptyList(),
    val crew: List<MovieCrew> = emptyList(),
    val rating: RatingSummary = RatingSummary.Unavailable,
)

internal data class MovieActor(
    val name: String,
    val character: String?,
    val photoUrl: String?,
)

internal data class MovieCrew(
    val name: String,
    val role: String,
)

internal sealed interface RatingSummary {
    data object Unavailable : RatingSummary

    data class Available(
        val average: Double?,
        val count: Long,
    ) : RatingSummary
}

internal fun interface MovieDetailsRepository {
    suspend fun load(movieId: MovieId): AppResult<MovieDetails>
}
