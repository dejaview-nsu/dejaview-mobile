package ru.dejaview.profile

import ru.dejaview.contracts.AppResult
import java.time.Instant

internal data class ProfileDetails(
    val birthYear: Int,
    val registeredAt: Instant,
    val watchedCount: Long,
    val ratingsCount: Long,
    val averageRating: Double,
    val reviewsCount: Long,
    val watchlistCount: Long?,
)

internal interface ProfileData {
    suspend fun details(): AppResult<ProfileDetails>

    suspend fun films(collection: ProfileCollection, sort: ProfileSort, page: Int): AppResult<ProfileFilmPage>
}
