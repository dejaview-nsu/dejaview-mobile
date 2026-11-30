package ru.dejaview.movies.data

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import ru.dejaview.movies.domain.MovieActor
import ru.dejaview.movies.domain.MovieCrew
import ru.dejaview.movies.domain.MovieDetails
import ru.dejaview.movies.domain.RatingSummary

@Serializable
internal data class MovieCardDto(
    @SerialName("movie_id") val id: Long,
    val title: String,
    @SerialName("original_title") val originalTitle: String,
    val year: Int?,
    @SerialName("age_rating") val ageRating: String?,
    @SerialName("poster_url") val posterUrl: String?,
    @SerialName("runtime_min") val runtimeMinutes: Int?,
    val overview: String?,
    val genres: List<Genre>,
    val countries: List<Country>,
    val actors: List<Actor>,
    val crew: List<Crew>,
) {
    fun toDetails(rating: RatingSummary) =
        MovieDetails(
            id,
            title,
            originalTitle,
            year,
            ageRating,
            posterUrl,
            runtimeMinutes,
            overview,
            genres.map(Genre::name),
            countries.map(Country::name),
            actors.map { MovieActor(it.name, it.character, it.photoUrl) },
            crew.map { MovieCrew(it.name, it.role) },
            rating,
        )

    @Serializable
    data class Genre(
        val id: Int,
        val name: String,
    )

    @Serializable
    data class Country(
        val code: String,
        val name: String,
    )

    @Serializable
    data class Actor(
        @SerialName("person_id") val id: Long,
        val name: String,
        val character: String?,
        @SerialName("photo_url") val photoUrl: String?,
    )

    @Serializable
    data class Crew(
        @SerialName("person_id") val id: Long,
        val name: String,
        val role: String,
    )
}

@Serializable
internal data class RatingSummaryDto(
    @SerialName("average_rating") val average: Double?,
    @SerialName("ratings_count") val count: Long,
) {
    fun toSummary(): RatingSummary =
        when {
            count == 0L && average == null -> RatingSummary.Available(null, 0)
            count > 0 && average != null && average in 1.0..10.0 -> RatingSummary.Available(average, count)
            else -> RatingSummary.Unavailable
        }
}
