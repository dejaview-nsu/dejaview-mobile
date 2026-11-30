package ru.dejaview.library.data

import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import ru.dejaview.contracts.personal.PersonalMoviesRepository

@Module
@InstallIn(SingletonComponent::class)
internal interface LibraryRepositoryModule {
    @Binds fun bind(repository: LibraryRepository): PersonalMoviesRepository
}
