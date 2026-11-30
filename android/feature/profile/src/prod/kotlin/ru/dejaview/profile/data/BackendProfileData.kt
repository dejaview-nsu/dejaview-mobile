package ru.dejaview.profile.data

import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.longOrNull
import ru.dejaview.contracts.AppError
import ru.dejaview.contracts.AppResult
import ru.dejaview.contracts.session.SessionCookieStore
import ru.dejaview.contracts.session.SessionReader
import ru.dejaview.contracts.session.SessionRequest
import ru.dejaview.contracts.session.SessionState
import ru.dejaview.network.BackendClient
import ru.dejaview.profile.ProfileCollection
import ru.dejaview.profile.ProfileData
import ru.dejaview.profile.ProfileDetails
import ru.dejaview.profile.ProfileFilmPage
import ru.dejaview.profile.ProfileSort
import java.net.URI
import java.time.Instant
import java.time.format.DateTimeParseException
import javax.inject.Inject

@Module
@InstallIn(SingletonComponent::class)
internal interface ProfileDataModule {
    @Binds fun data(source: BackendProfileData): ProfileData
}

internal class BackendProfileData
    @Inject
    constructor(
        private val client: BackendClient,
        private val cookies: SessionCookieStore,
        private val sessions: SessionReader,
    ) : ProfileData {
        override suspend fun details(scope: String): AppResult<ProfileDetails> =
            coroutineScope {
                val scoped = cookiesFor(scope)
                val watchlist = async { client.sendProtected("users/me/lists/want_to_watch", null, scoped) }
                val response = client.sendProtected("users/me", null, scoped)
                val count =
                    watchlist
                        .await()
                        .takeIf { it.status == 200 }
                        ?.body
                        ?.count("total")
                val error = response.error
                if (error != null) return@coroutineScope AppResult.Failure(error)
                val details = response.body?.let { profileDetails(it, count) }
                if (response.status == 200 && details != null) {
                    AppResult.Success(details)
                } else {
                    AppResult.Failure(AppError.Unknown("INVALID_RESPONSE"))
                }
            }

        override suspend fun films(
            scope: String,
            collection: ProfileCollection,
            sort: ProfileSort,
            page: Int,
        ): AppResult<ProfileFilmPage> {
            val path = "users/me/${collection.name.lowercase()}?sort=${sort.name.lowercase()}&page=$page"
            val response = client.sendProtected(path, null, cookiesFor(scope))
            val error = response.error
            if (error != null) return AppResult.Failure(error)
            val result = response.body?.let { profileFilmPage(it, collection, page) }
            return if (response.status == 200 && result != null) {
                AppResult.Success(result)
            } else {
                AppResult.Failure(AppError.Unknown("INVALID_RESPONSE"))
            }
        }

        private fun cookiesFor(scope: String): SessionCookieStore =
            object : SessionCookieStore by cookies {
                override fun request(uri: URI): SessionRequest {
                    val request = cookies.request(uri)
                    val session = sessions.state.value as? SessionState.Authenticated
                    return if (session?.accountScope == scope) request else SessionRequest(-1, null)
                }
            }
    }

internal fun profileDetails(
    body: JsonObject,
    watchlistCount: Long?,
): ProfileDetails? {
    val birthYear = body.number("birth_year")?.intOrNull ?: return null
    val registeredText = (body["registered_at"] as? JsonPrimitive)?.takeIf { it.isString }?.content ?: return null
    val registeredAt =
        try {
            Instant.parse(registeredText)
        } catch (_: DateTimeParseException) {
            return null
        }
    val stats = body["stats"] as? JsonObject ?: return null
    val watched = stats.count("watched_count") ?: return null
    val ratings = stats.count("ratings_count") ?: return null
    val average = stats.number("average_rating")?.doubleOrNull?.takeIf { it in 0.0..10.0 } ?: return null
    if ((ratings == 0L && average != 0.0) || (ratings > 0L && average < 1.0)) return null
    val reviews = stats.count("reviews_count") ?: return null
    return ProfileDetails(birthYear, registeredAt, watched, ratings, average, reviews, watchlistCount)
}

internal fun JsonObject.count(key: String): Long? = number(key)?.longOrNull?.takeIf { it >= 0 }

internal fun JsonObject.number(key: String): JsonPrimitive? = (get(key) as? JsonPrimitive)?.takeUnless { it.isString }
