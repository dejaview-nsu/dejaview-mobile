package ru.dejaview.video

import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import kotlinx.coroutines.delay
import ru.dejaview.contracts.AppResult
import ru.dejaview.model.MovieSummary

@Module
@InstallIn(SingletonComponent::class)
internal object DemoVideoBackend {
    @Provides fun search(): VideoSearch =
        VideoSearch { media, progress ->
            progress(media.byteCount)
            delay(250)
            AppResult.Success(if ((media.durationMs ?: 0) < 1000) emptyList() else listOf(MovieSummary(603, "Demo")))
        }
}
