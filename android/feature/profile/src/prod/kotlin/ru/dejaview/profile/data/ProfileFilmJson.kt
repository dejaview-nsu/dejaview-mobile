package ru.dejaview.profile.data

import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.intOrNull
import ru.dejaview.model.MovieSummary
import ru.dejaview.profile.PROFILE_PAGE_SIZE
import ru.dejaview.profile.ProfileCollection
import ru.dejaview.profile.ProfileFilm
import ru.dejaview.profile.ProfileFilmPage
import ru.dejaview.profile.ProfileReview
import java.time.Instant
import java.time.format.DateTimeParseException

internal fun profileFilmPage(
    body: JsonObject,
    collection: ProfileCollection,
    page: Int,
): ProfileFilmPage? {
    val total = body.count("total") ?: return null
    val reviews = collection == ProfileCollection.REVIEWS
    val items = body[if (reviews) "items" else "movies"] as? JsonArray ?: return null
    val offset = (page - 1L) * PROFILE_PAGE_SIZE
    if (items.size.toLong() != (total - offset).coerceIn(0, PROFILE_PAGE_SIZE.toLong())) return null
    val films =
        items.map { node ->
            val item = node as? JsonObject ?: return null
            val movie = if (reviews) item["movie"] as? JsonObject ?: return null else item
            val id = movie.count("movie_id")?.takeIf { it > 0 } ?: return null
            val title = movie.text("title") ?: return null
            val poster = movie["poster_url"] as? JsonPrimitive ?: return null
            if (poster != JsonNull && !poster.isString) return null
            val rating = movie["user_rating"] as? JsonPrimitive ?: return null
            val score = rating.takeUnless { it.isString }?.intOrNull?.takeIf { it in 1..10 }
            if (score == null && (!reviews || rating != JsonNull)) return null
            val review = if (reviews) (item["review"] as? JsonObject)?.let(::profileReview) ?: return null else null
            ProfileFilm(MovieSummary(id, title, posterUrl = poster.contentOrNull), score, review)
        }
    if (films.distinctBy { it.movie.movieId }.size != films.size) return null
    return ProfileFilmPage(films, total)
}

private fun profileReview(body: JsonObject): ProfileReview? {
    val title = body["title"] as? JsonPrimitive ?: return null
    if (title != JsonNull && !title.isString) return null
    val verdict = body.text("verdict")?.takeIf { it in setOf("positive", "neutral", "negative") } ?: return null
    val posted = body.text("created_at") ?: return null
    val created =
        try {
            Instant.parse(posted)
        } catch (_: DateTimeParseException) {
            return null
        }
    return ProfileReview(
        title.contentOrNull,
        body.text("body") ?: return null,
        verdict,
        created,
        body.number("is_edited")?.booleanOrNull ?: return null,
        body.count("likes") ?: return null,
    )
}

private fun JsonObject.text(key: String): String? = (get(key) as? JsonPrimitive)?.takeIf { it.isString }?.content
