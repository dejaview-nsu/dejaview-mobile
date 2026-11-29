package ru.dejaview.network

import kotlinx.coroutines.runBlocking
import okhttp3.mockwebserver.MockResponse
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Test
import ru.dejaview.contracts.AppError
import ru.dejaview.contracts.AppResult
import ru.dejaview.contracts.media.PreparedMedia
import ru.dejaview.contracts.session.SessionCookieStore
import ru.dejaview.contracts.session.SessionRequest
import ru.dejaview.model.MovieSummary
import ru.dejaview.testing.HttpsBackendFixture
import java.net.URI

class MediaUploadTest {
    private val fixture = HttpsBackendFixture()
    private val client = BackendClient(fixture.origin, fixture.http)
    private val media = PreparedMedia("synthetic", "image/png", 25_000, null, "frame.png")
    private val sessions =
        object : SessionCookieStore {
            override fun request(uri: URI) = SessionRequest(0, "dv_session=sample")

            override fun invalidate(generation: Long) = Unit
        }

    @After
    fun stop() = fixture.close()

    @Test
    fun streamsBytesAndDistinguishesUnexpectedSuccessStatus() =
        runBlocking {
            val progress = mutableListOf<Long>()
            fixture.server.enqueue(MockResponse().setBody("""{"results":[]}"""))
            val open = { ByteArray(25_000).inputStream() }
            assertEquals(
                AppResult.Success(emptyList<MovieSummary>()),
                client.searchMediaFile("search/image", media, sessions, open, progress::add),
            )
            assertEquals(listOf(16_384L, 25_000L), progress)
            fixture.server.enqueue(MockResponse().setResponseCode(204))
            assertEquals(
                AppResult.Failure(AppError.Unknown("INVALID_RESPONSE")),
                client.searchMediaFile("search/image", media, sessions, open) {},
            )
            fixture.server.enqueue(MockResponse().setResponseCode(503))
            assertEquals(
                AppResult.Failure(AppError.ServiceUnavailable()),
                client.searchMediaFile("search/image", media, sessions, open) {},
            )
        }
}
