package ru.dejaview.network

import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withTimeoutOrNull

internal class RequestTimeouts(
    val responseMillis: Long,
    val uploadMillis: Long? = null,
) {
    suspend fun <T : Any> execute(request: suspend (() -> Unit) -> T): T? {
        val uploadLimit = uploadMillis ?: return withTimeoutOrNull(responseMillis) { request {} }
        return coroutineScope {
            val uploaded = CompletableDeferred<Unit>()
            val result =
                async {
                    try {
                        request { uploaded.complete(Unit) }
                    } finally {
                        uploaded.complete(Unit)
                    }
                }
            try {
                withTimeoutOrNull(uploadLimit) { uploaded.await() } ?: return@coroutineScope null
                withTimeoutOrNull(responseMillis) { result.await() }
            } finally {
                result.cancel()
            }
        }
    }
}

// Mirrors the web client's JSON and file-search timeouts.
private val jsonTimeouts = RequestTimeouts(responseMillis = 10_000)
private val fileSearchTimeouts =
    mapOf(
        "/api/v1/search/image" to RequestTimeouts(responseMillis = 20_000, uploadMillis = 15_000),
        "/api/v1/search/audio" to RequestTimeouts(responseMillis = 20_000, uploadMillis = 30_000),
        "/api/v1/search/video" to RequestTimeouts(responseMillis = 30_000, uploadMillis = 90_000),
    )

internal fun requestTimeouts(
    method: HttpMethod,
    path: String,
): RequestTimeouts = if (method == HttpMethod.POST) fileSearchTimeouts[path] ?: jsonTimeouts else jsonTimeouts
