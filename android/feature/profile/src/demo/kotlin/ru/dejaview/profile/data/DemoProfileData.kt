package ru.dejaview.profile.data

import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import ru.dejaview.contracts.AppResult
import ru.dejaview.profile.ProfileData
import ru.dejaview.profile.ProfileDetails
import java.time.Instant
import javax.inject.Inject

@Module
@InstallIn(SingletonComponent::class)
internal interface ProfileDataModule {
    @Binds fun data(source: DemoProfileData): ProfileData
}

internal class DemoProfileData @Inject constructor() : ProfileData {
    override suspend fun details() = AppResult.Success(ProfileDetails(2000, Instant.parse("2025-02-10T00:00:00Z"), 0, 0, 0.0, 0, null))
}
