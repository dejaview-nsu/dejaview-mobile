package ru.dejaview.movies.data

import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.decodeFromJsonElement
import ru.dejaview.contracts.AppError
import ru.dejaview.contracts.AppResult
import ru.dejaview.movies.domain.MovieReview
import ru.dejaview.movies.domain.MovieReviewsRepository
import ru.dejaview.movies.domain.ReviewSort
import ru.dejaview.movies.domain.ReviewVerdict
import ru.dejaview.movies.domain.ReviewsPage
import ru.dejaview.network.BackendClient
import java.time.Instant
import java.time.format.DateTimeParseException
import javax.inject.Inject

@Module
@InstallIn(SingletonComponent::class)
internal interface MovieReviewsBinding {
    @Binds fun bind(repository: HttpMovieReviews): MovieReviewsRepository
}

internal class HttpMovieReviews
    @Inject
    constructor(
        private val client: BackendClient,
    ) : MovieReviewsRepository {
        override val canPublishDemoDrafts = false

        override suspend fun load(
            movieId: Long,
            sort: ReviewSort,
            page: Int,
        ): AppResult<ReviewsPage> {
            val reply = client.send("movies/$movieId/reviews?sort=${sort.name.lowercase()}&page=$page")
            reply.error?.let { return AppResult.Failure(it) }
            val body = reply.body ?: return invalidReviews
            if (reply.status != 200) return invalidReviews
            return try {
                val payload = reviewJson.decodeFromJsonElement<ReviewsPayload>(body)
                val reviews = payload.reviews.map { it.toReview() ?: return invalidReviews }
                AppResult.Success(ReviewsPage(reviews, payload.hasMore))
            } catch (_: SerializationException) {
                invalidReviews
            } catch (_: DateTimeParseException) {
                invalidReviews
            }
        }
    }

private val reviewJson = Json { ignoreUnknownKeys = true }
private val invalidReviews = AppResult.Failure(AppError.Unknown("INVALID_REVIEWS_RESPONSE"))

@Serializable
private data class ReviewsPayload(
    val reviews: List<ReviewPayload>,
    @SerialName("has_more") val hasMore: Boolean,
)

@Serializable
private data class ReviewPayload(
    @SerialName("review_id") val id: Long,
    val username: String?,
    @SerialName("created_at") val createdAt: String,
    @SerialName("is_edited") val edited: Boolean,
    val verdict: String,
    val title: String?,
    val body: String,
    val likes: Long,
    val dislikes: Long,
) {
    fun toReview(): MovieReview? {
        val value = ReviewVerdict.entries.firstOrNull { it.name.lowercase() == verdict } ?: return null
        return MovieReview(id, username, Instant.parse(createdAt), edited, value, title, body, likes, dislikes)
    }
}
