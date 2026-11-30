package ru.dejaview.library.data

import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.longOrNull
import ru.dejaview.contracts.personal.PersonalMovieState
import ru.dejaview.library.domain.LibraryPage
import ru.dejaview.library.domain.ListedMovie
import ru.dejaview.library.domain.PAGE_SIZE
import ru.dejaview.model.MovieSummary

internal fun libraryPage(
    body: JsonObject,
    page: Int,
): LibraryPage? {
    val total = body.number("total")?.longOrNull?.takeIf { it >= 0 } ?: return null
    val movies = body["movies"] as? JsonArray ?: return null
    val offset = (page - 1L) * PAGE_SIZE
    if (movies.size.toLong() != (total - offset).coerceIn(0, PAGE_SIZE.toLong())) return null
    val entries = movies.map { movieJson(it as? JsonObject ?: return null) ?: return null }
    if (entries.distinctBy { it.movie.movieId }.size != entries.size) return null
    return LibraryPage(entries, total)
}

internal fun membership(body: JsonObject): PersonalMovieState.Ready? {
    val wanted = body.number("want_to_watch")?.booleanOrNull ?: return null
    val watched = body.number("watched")?.booleanOrNull ?: return null
    val rating = body["user_rating"] as? JsonPrimitive ?: return null
    val score = if (rating == JsonNull) null else rating.score() ?: return null
    return PersonalMovieState.Ready(wanted, watched, score)
}

private fun movieJson(body: JsonObject): ListedMovie? {
    val id = body.number("movie_id")?.longOrNull?.takeIf { it > 0 } ?: return null
    val title = (body["title"] as? JsonPrimitive)?.takeIf { it.isString }?.content ?: return null
    val poster = body["poster_url"] as? JsonPrimitive ?: return null
    if (poster != JsonNull && !poster.isString) return null
    val rating = body["user_rating"] as? JsonPrimitive ?: return null
    val score = if (rating == JsonNull) null else rating.score() ?: return null
    val average = body["average_rating"] as? JsonPrimitive ?: return null
    val averageValue = average.takeUnless { it.isString }?.doubleOrNull
    if (average != JsonNull && (averageValue == null || averageValue !in 1.0..10.0)) return null
    return ListedMovie(MovieSummary(id, title, posterUrl = poster.contentOrNull), averageValue, score)
}

private fun JsonObject.number(key: String): JsonPrimitive? = (get(key) as? JsonPrimitive)?.takeUnless { it.isString }

private fun JsonPrimitive.score(): Int? = takeUnless { it.isString }?.intOrNull?.takeIf { it in 1..10 }
