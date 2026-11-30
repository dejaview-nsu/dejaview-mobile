package ru.dejaview.movies.data

import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import ru.dejaview.contracts.AppResult
import ru.dejaview.movies.domain.MovieReview
import ru.dejaview.movies.domain.MovieReviewsRepository
import ru.dejaview.movies.domain.ReviewSort
import ru.dejaview.movies.domain.ReviewVerdict
import ru.dejaview.movies.domain.ReviewsPage
import java.time.Instant
import javax.inject.Inject

@Module
@InstallIn(SingletonComponent::class)
internal interface MovieReviewsBinding {
    @Binds fun bind(repository: DemoMovieReviews): MovieReviewsRepository
}

internal class DemoMovieReviews
    @Inject
    constructor() : MovieReviewsRepository {
        override val canPublishDemoDrafts = true

        override suspend fun load(
            movieId: Long,
            sort: ReviewSort,
            page: Int,
        ): AppResult<ReviewsPage> {
            val reviews = if (movieId == 1L && page == 1) samples else emptyList()
            val sorted =
                when (sort) {
                    ReviewSort.BEST -> reviews.sortedByDescending { it.likes }
                    ReviewSort.WORST -> reviews.sortedByDescending { it.dislikes }
                    ReviewSort.NEWEST -> reviews.sortedByDescending { it.createdAt }
                    ReviewSort.OLDEST -> reviews.sortedBy { it.createdAt }
                }
            return AppResult.Success(ReviewsPage(sorted, hasMore = false))
        }
    }

private val samples =
    listOf(
        MovieReview(
            1,
            "kinoklub_demo",
            Instant.parse("2026-11-24T09:00:00Z"),
            false,
            ReviewVerdict.POSITIVE,
            "Тихая фантастика про первый контакт",
            "Понравилось, как шум корабля и паузы в диалогах создают напряжение. Финальная сцена на орбите хорошо работает.",
            12,
            0,
        ),
        MovieReview(
            2,
            null,
            Instant.parse("2026-09-28T15:00:00Z"),
            false,
            ReviewVerdict.NEGATIVE,
            "Темп показался слишком медленным",
            "Ожидал больше событий на станции. Визуально фильм запоминается, но в конце осталось несколько вопросов.",
            0,
            3,
        ),
    )
