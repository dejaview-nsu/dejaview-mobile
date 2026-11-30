package ru.dejaview.audio.data

import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import kotlinx.serialization.json.JsonObject
import ru.dejaview.audio.domain.AudioSearch
import ru.dejaview.contracts.AppResult
import ru.dejaview.contracts.session.SessionCookieStore
import ru.dejaview.media.AudioDraftStore
import ru.dejaview.model.MovieSummary
import ru.dejaview.network.BackendClient
import ru.dejaview.network.parseMediaResults
import ru.dejaview.network.searchMedia

@Module
@InstallIn(SingletonComponent::class)
internal object AudioBackend {
    @Provides fun search(
        client: BackendClient,
        cookies: SessionCookieStore,
        store: AudioDraftStore,
    ): AudioSearch = audioSearch(client, cookies) { id -> store.file(id).inputStream() }
}

internal fun audioSearch(
    client: BackendClient,
    cookies: SessionCookieStore,
    open: (String) -> java.io.InputStream,
): AudioSearch =
    AudioSearch { media, progress ->
        client.searchMedia("search/audio", cookies, media, open, progress)
    }

internal fun parseResults(body: JsonObject?): AppResult<List<MovieSummary>> = parseMediaResults(body)
