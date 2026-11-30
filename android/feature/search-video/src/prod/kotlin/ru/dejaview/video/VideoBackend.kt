package ru.dejaview.video

import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import ru.dejaview.contracts.session.SessionCookieStore
import ru.dejaview.media.VisualDraftStore
import ru.dejaview.network.BackendClient
import ru.dejaview.network.searchMedia

@Module
@InstallIn(SingletonComponent::class)
internal object VideoBackend {
    @Provides fun search(
        client: BackendClient,
        cookies: SessionCookieStore,
        store: VisualDraftStore,
    ): VideoSearch = VideoSearch { media, progress -> client.searchMedia("search/video", cookies, media, store::open, progress) }
}
