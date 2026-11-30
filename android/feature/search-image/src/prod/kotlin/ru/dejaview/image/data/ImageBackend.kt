package ru.dejaview.image.data

import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import ru.dejaview.contracts.session.SessionCookieStore
import ru.dejaview.image.domain.ImageSearch
import ru.dejaview.network.BackendClient
import ru.dejaview.network.searchMediaFile

@Module
@InstallIn(SingletonComponent::class)
internal object ImageBackend {
    @Provides
    fun search(
        client: BackendClient,
        cookies: SessionCookieStore,
        drafts: ImageDraftStore,
    ): ImageSearch = imageSearch(client, cookies, drafts::open)
}

internal fun imageSearch(
    client: BackendClient,
    cookies: SessionCookieStore,
    open: (String) -> java.io.InputStream,
): ImageSearch =
    ImageSearch { image, progress ->
        client.searchMediaFile("search/image", image, cookies, { open(image.id) }, progress)
    }
