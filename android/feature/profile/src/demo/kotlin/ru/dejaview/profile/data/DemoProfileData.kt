package ru.dejaview.profile.data

import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import ru.dejaview.contracts.AppResult
import ru.dejaview.profile.ProfileCollection
import ru.dejaview.profile.ProfileData
import ru.dejaview.profile.ProfileDetails
import ru.dejaview.profile.ProfileFilmPage
import ru.dejaview.profile.ProfileSort
import java.time.Instant
import javax.inject.Inject

@Module
@InstallIn(SingletonComponent::class)
internal interface ProfileDataModule {
    @Binds fun data(source: DemoProfileData): ProfileData
}

internal class DemoProfileData
    @Inject
    constructor() : ProfileData {
        override suspend fun details(scope: String) =
            AppResult.Success(ProfileDetails(2000, Instant.parse("2025-02-10T00:00:00Z"), 0, 0, 0.0, 0, null))

        override suspend fun films(
            scope: String,
            collection: ProfileCollection,
            sort: ProfileSort,
            page: Int,
        ) = AppResult.Success(ProfileFilmPage(emptyList(), 0))
    }
