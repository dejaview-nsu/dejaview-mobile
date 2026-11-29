package ru.dejaview.movies.data

import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.decodeFromJsonElement
import ru.dejaview.contracts.AppError
import ru.dejaview.contracts.AppResult
import ru.dejaview.movies.domain.MovieDetails
import ru.dejaview.movies.domain.MovieDetailsRepository
import ru.dejaview.movies.domain.RatingSummary
import ru.dejaview.network.BackendClient
import javax.inject.Inject

@Module
@InstallIn(SingletonComponent::class)
internal interface MovieDetailsBinding {
    @Binds fun bind(repository: HttpMovieDetails): MovieDetailsRepository
}

internal class HttpMovieDetails
    @Inject
    constructor(
        private val client: BackendClient,
    ) : MovieDetailsRepository {
        override suspend fun load(movieId: Long): AppResult<MovieDetails> {
            val reply = client.send("movies/$movieId")
            reply.error?.let { return AppResult.Failure(it) }
            val body = reply.body ?: return invalidResponse
            if (reply.status != 200) return invalidResponse
            val card = decode<MovieCardDto>(body) ?: return invalidResponse
            if (card.id != movieId || card.title.isBlank()) return invalidResponse
            val summary = decode<RatingSummaryDto>(body)?.toSummary() ?: RatingSummary.Unavailable
            return AppResult.Success(card.toDetails(summary))
        }
    }

private val invalidResponse = AppResult.Failure(AppError.Unknown("INVALID_MOVIE_RESPONSE"))
private val json = Json { ignoreUnknownKeys = true }

private inline fun <reified T> decode(body: JsonObject): T? =
    try {
        json.decodeFromJsonElement<T>(body)
    } catch (_: SerializationException) {
        null
    }
