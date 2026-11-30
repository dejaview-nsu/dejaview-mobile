package ru.dejaview.profile

import ru.dejaview.model.MovieSummary
import java.time.Instant

internal enum class ProfileCollection { RATINGS, REVIEWS }

internal enum class ProfileSort { NEWEST, OLDEST, TITLE_ASC, TITLE_DESC, BEST, WORST }

internal data class ProfileReview(
    val title: String?,
    val body: String,
    val verdict: String,
    val createdAt: Instant,
    val edited: Boolean,
    val likes: Long,
)

internal data class ProfileFilm(
    val movie: MovieSummary,
    val rating: Int?,
    val review: ProfileReview?,
)

internal data class ProfileFilmPage(
    val films: List<ProfileFilm>,
    val total: Long,
) {
    fun hasNext(page: Int): Boolean = page.toLong() * PROFILE_PAGE_SIZE < total && page < Int.MAX_VALUE
}

internal const val PROFILE_PAGE_SIZE = 24
