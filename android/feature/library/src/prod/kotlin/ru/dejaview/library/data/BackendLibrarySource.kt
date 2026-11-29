package ru.dejaview.library.data

import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import kotlinx.serialization.json.JsonObject
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.RequestBody.Companion.toRequestBody
import ru.dejaview.contracts.AppError
import ru.dejaview.contracts.AppResult
import ru.dejaview.contracts.session.SessionCookieStore
import ru.dejaview.contracts.session.SessionReader
import ru.dejaview.contracts.session.SessionRequest
import ru.dejaview.library.domain.LibrarySort
import ru.dejaview.library.domain.accountScope
import ru.dejaview.model.MovieList
import ru.dejaview.network.BackendClient
import ru.dejaview.network.BackendResponse
import ru.dejaview.network.HttpMethod
import java.net.URI
import javax.inject.Inject

@Module
@InstallIn(SingletonComponent::class)
internal interface BackendLibraryModule {
    @Binds fun bind(source: BackendLibrarySource): LibrarySource
}

internal class BackendLibrarySource
    @Inject
    constructor(
        private val client: BackendClient,
        private val cookies: SessionCookieStore,
        private val sessions: SessionReader,
    ) : LibrarySource {
        override suspend fun page(
            scope: String,
            list: MovieList,
            sort: LibrarySort,
            page: Int,
        ) = client
            .sendProtected("users/me/lists/${list.apiName}?sort=${sort.apiName}&page=$page", null, cookiesFor(scope))
            .decode { libraryPage(it, page) }

        override suspend fun state(
            scope: String,
            movieId: Long,
        ) = client.sendProtected("users/me/movies/$movieId", null, cookiesFor(scope)).decode(::membership)

        override suspend fun setMembership(
            scope: String,
            movieId: Long,
            list: MovieList,
            present: Boolean,
        ): AppResult<Unit> {
            val method = if (present) HttpMethod.PUT else HttpMethod.DELETE
            return client.sendProtected("users/me/lists/${list.apiName}/$movieId", null, cookiesFor(scope), method).emptyMutation()
        }

        override suspend fun setRating(
            scope: String,
            movieId: Long,
            rating: Int?,
        ): AppResult<Unit> {
            val body = rating?.let { "{\"score\":$it}".toRequestBody("application/json".toMediaType()) }
            val method = if (body == null) HttpMethod.DELETE else HttpMethod.PUT
            return client.sendProtected("movies/$movieId/rating", body, cookiesFor(scope), method).emptyMutation()
        }

        private fun cookiesFor(scope: String): SessionCookieStore =
            object : SessionCookieStore by cookies {
                override fun request(uri: URI): SessionRequest {
                    val request = cookies.request(uri)
                    return if (sessions.state.value.accountScope == scope) request else SessionRequest(-1, null)
                }
            }
    }

private val malformed = AppResult.Failure(AppError.Unknown("INVALID_RESPONSE"))

private fun BackendResponse.emptyMutation(): AppResult<Unit> {
    error?.let { return AppResult.Failure(it) }
    return if (status == 204) AppResult.Success(Unit) else malformed
}

private fun <T : Any> BackendResponse.decode(map: (JsonObject) -> T?): AppResult<T> {
    error?.let { return AppResult.Failure(it) }
    if (status != 200) return malformed
    return body?.let(map)?.let { AppResult.Success(it) } ?: malformed
}

private val MovieList.apiName: String get() =
    when (this) {
        MovieList.WATCHLIST -> "want_to_watch"
        MovieList.WATCHED -> "watched"
    }

private val LibrarySort.apiName: String get() = name.lowercase()
