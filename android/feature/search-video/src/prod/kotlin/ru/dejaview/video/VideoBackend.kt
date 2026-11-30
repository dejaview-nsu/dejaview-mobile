package ru.dejaview.video

import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import ru.dejaview.contracts.session.SessionCookieStore
import ru.dejaview.media.VisualDraftStore
import ru.dejaview.network.BackendClient
import ru.dejaview.network.searchMediaFile

@Module
@InstallIn(SingletonComponent::class)
internal object VideoBackend {
    @Provides fun search(
        client: BackendClient,
        cookies: SessionCookieStore,
        store: VisualDraftStore,
    ): VideoSearch =
        VideoSearch { media, progress ->
            client.searchMediaFile("search/video", media, cookies, { store.open(media.id) }, progress)
        }
}
