package ru.dejaview.audio.data

import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import ru.dejaview.audio.domain.AudioSearch
import ru.dejaview.contracts.session.SessionCookieStore
import ru.dejaview.media.AudioDraftStore
import ru.dejaview.network.BackendClient
import ru.dejaview.network.searchMediaFile
import java.io.InputStream

@Module
@InstallIn(SingletonComponent::class)
internal object AudioBackend {
    @Provides
    fun search(
        client: BackendClient,
        cookies: SessionCookieStore,
        store: AudioDraftStore,
    ): AudioSearch = audioSearch(client, cookies) { id -> store.file(id).inputStream() }
}

internal fun audioSearch(
    client: BackendClient,
    cookies: SessionCookieStore,
    open: (String) -> InputStream,
): AudioSearch =
    AudioSearch { media, progress ->
        client.searchMediaFile("search/audio", media, cookies, { open(media.id) }, progress)
    }
