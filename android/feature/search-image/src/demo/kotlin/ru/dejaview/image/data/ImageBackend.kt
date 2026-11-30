package ru.dejaview.image.data

import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import kotlinx.coroutines.delay
import ru.dejaview.contracts.AppResult
import ru.dejaview.image.domain.ImageSearch
import ru.dejaview.model.MovieSummary

@Module
@InstallIn(SingletonComponent::class)
internal object ImageBackend {
    @Provides
    fun search(): ImageSearch = demoImageSearch()
}

internal fun demoImageSearch(): ImageSearch =
    ImageSearch { image, progress ->
        progress(image.byteCount / 2)
        delay(250)
        progress(image.byteCount)
        delay(250)
        val movies = if (image.mimeType == "image/webp") emptyList() else listOf(MovieSummary(2, "Последний ночной поезд"))
        AppResult.Success(movies)
    }
