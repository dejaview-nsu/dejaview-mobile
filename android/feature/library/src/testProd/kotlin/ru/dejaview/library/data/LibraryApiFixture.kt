package ru.dejaview.library.data

import ru.dejaview.contracts.session.SessionCookieStore
import ru.dejaview.contracts.session.SessionRequest
import ru.dejaview.contracts.session.SessionState
import ru.dejaview.network.BackendClient
import ru.dejaview.testing.FakeSession
import ru.dejaview.testing.HttpsBackendFixture
import java.io.Closeable
import java.net.URI
import java.time.Instant

internal const val ACCOUNT = "synthetic-scope"
internal const val PERSONAL = """{"want_to_watch":true,"watched":false,"user_rating":null}"""

internal class LibraryApiFixture : Closeable {
    private val https = HttpsBackendFixture()
    val server = https.server
    val session = FakeSession(SessionState.Authenticated("viewer", Instant.MAX, ACCOUNT))
    var onCookie: () -> Unit = {}
    private val cookies =
        object : SessionCookieStore {
            override fun request(uri: URI): SessionRequest {
                onCookie()
                return SessionRequest(1, "dv_session=sample")
            }

            override fun invalidate(generation: Long) = session.expire()
        }
    val source = BackendLibrarySource(BackendClient(https.origin, https.http), cookies, session)

    override fun close() = https.close()
}

internal fun responsePage(
    total: Int,
    ids: Iterable<Int>,
): String {
    val movies =
        ids.joinToString(",") { id ->
            """{"movie_id":$id,"title":"Synthetic title $id","poster_url":null,"average_rating":null,"user_rating":null}"""
        }
    return """{"total":$total,"movies":[$movies]}"""
}
