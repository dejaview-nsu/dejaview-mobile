package ru.dejaview.movies.domain

import ru.dejaview.contracts.AppResult
import java.time.Instant

internal enum class ReviewVerdict { POSITIVE, NEUTRAL, NEGATIVE }

internal enum class ReviewSort { BEST, WORST, NEWEST, OLDEST }

internal data class MovieReview(
    val id: Long,
    val author: String?,
    val createdAt: Instant,
    val edited: Boolean,
    val verdict: ReviewVerdict,
    val title: String?,
    val body: String,
    val likes: Long,
    val dislikes: Long,
)

internal data class ReviewsPage(
    val reviews: List<MovieReview>,
    val hasMore: Boolean,
)

internal interface MovieReviewsRepository {
    val canPublishDemoDrafts: Boolean

    suspend fun load(
        movieId: Long,
        sort: ReviewSort,
        page: Int,
    ): AppResult<ReviewsPage>
}
