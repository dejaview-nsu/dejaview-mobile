package ru.dejaview.network

import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import okhttp3.Call
import okhttp3.Callback
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.Response
import okio.BufferedSink
import ru.dejaview.contracts.AppError
import ru.dejaview.contracts.session.SessionCookieStore
import java.io.IOException
import java.io.InterruptedIOException
import java.net.URI
import java.util.concurrent.TimeUnit.MILLISECONDS
import kotlin.coroutines.resume

class BackendResponse internal constructor(
    val status: Int,
    val body: JsonObject?,
    val cookies: List<String>,
    val error: AppError?,
    val retryAfter: String? = null,
)

class BackendClient(
    private val origin: String,
    client: OkHttpClient = OkHttpClient(),
) {
    private val http =
        client
            .newBuilder()
            .followRedirects(false)
            .followSslRedirects(false)
            .retryOnConnectionFailure(false)
            .connectTimeout(0, MILLISECONDS)
            .writeTimeout(0, MILLISECONDS)
            .readTimeout(0, MILLISECONDS)
            .callTimeout(0, MILLISECONDS)
            .build()

    fun uri(path: String): URI = URI.create(origin + "/api/v1/" + path)

    suspend fun sendProtected(
        path: String,
        body: RequestBody?,
        sessions: SessionCookieStore,
        method: HttpMethod = if (body == null) HttpMethod.GET else HttpMethod.POST,
    ): BackendResponse {
        val uri = endpoint(path)?.toUri() ?: return failed(AppError.ServiceUnavailable("API_NOT_CONFIGURED"))
        val session = sessions.request(uri)
        val cookie = session.cookieHeader ?: return failed(AppError.Unauthenticated())
        val reply = send(path, body, cookie, method)
        if (reply.status == 401) {
            sessions.invalidate(session.generation)
            return reply
        }
        if (sessions.request(uri).generation != session.generation) return failed(AppError.Unauthenticated())
        return reply
    }

    suspend fun send(
        path: String,
        body: RequestBody? = null,
        cookie: String? = null,
        method: HttpMethod = if (body == null) HttpMethod.GET else HttpMethod.POST,
    ): BackendResponse {
        val url = endpoint(path) ?: return failed(AppError.ServiceUnavailable("API_NOT_CONFIGURED"))
        val timeouts = requestTimeouts(method, url.encodedPath)
        return timeouts.execute { uploaded ->
            val request =
                Request
                    .Builder()
                    .url(url)
                    .method(method.name, method.requestBody(body, uploaded.takeIf { timeouts.uploadMillis != null }))
                    .apply {
                        if (cookie != null) header("Cookie", cookie)
                    }.build()
            exchange(request)
        } ?: failed(AppError.Timeout())
    }

    private suspend fun exchange(request: Request): BackendResponse =
        suspendCancellableCoroutine { continuation ->
            val call = http.newCall(request)
            continuation.invokeOnCancellation { call.cancel() }
            call.enqueue(
                object : Callback {
                    override fun onFailure(
                        call: Call,
                        e: IOException,
                    ) {
                        continuation.resume(failed(e.transportError()))
                    }

                    override fun onResponse(
                        call: Call,
                        response: Response,
                    ) {
                        val result =
                            try {
                                response.use {
                                    val source = if (it.code == 204) null else it.body?.source()
                                    val json =
                                        if (source != null && !source.request(1024L * 1024)) {
                                            parseObject(source.readUtf8())
                                        } else {
                                            null
                                        }
                                    BackendResponse(
                                        it.code,
                                        json,
                                        it.headers.values("Set-Cookie"),
                                        mapError(it, json),
                                        it.header("Retry-After"),
                                    )
                                }
                            } catch (error: IOException) {
                                BackendResponse(response.code, null, emptyList(), error.transportError())
                            }
                        continuation.resume(result)
                    }
                },
            )
        }

    private fun failed(error: AppError) = BackendResponse(0, null, emptyList(), error)

    private fun endpoint(path: String) =
        (origin + "/api/v1/" + path).toHttpUrlOrNull()?.takeIf {
            it.isHttps && it.encodedPath.startsWith("/api/v1/")
        }

    private fun parseObject(text: String) =
        try {
            Json.parseToJsonElement(text) as? JsonObject
        } catch (_: IllegalArgumentException) {
            null
        }

    private fun mapError(
        response: Response,
        body: JsonObject?,
    ): AppError? {
        val code = (body?.get("code") as? JsonPrimitive)?.contentOrNull
        return when (response.code) {
            204 -> null
            in 200..299 -> if (body == null) AppError.Unknown("INVALID_RESPONSE") else null
            400, 422 -> AppError.Validation((body?.get("field") as? JsonPrimitive)?.contentOrNull, code)
            401 -> AppError.Unauthenticated(code)
            403 -> AppError.Forbidden(code)
            404 -> AppError.NotFound(code)
            413, 415 -> AppError.InvalidFile(code)
            429 -> AppError.RateLimit(response.header("Retry-After")?.toLongOrNull()?.coerceAtLeast(0), code)
            503 -> AppError.ServiceUnavailable(code)
            else -> AppError.Unknown(code)
        }
    }
}

enum class HttpMethod { GET, POST, PUT, DELETE }

private fun HttpMethod.requestBody(
    body: RequestBody?,
    onUploaded: (() -> Unit)?,
) = when (this) {
    HttpMethod.POST -> OneShotBody(requireNotNull(body), onUploaded)
    HttpMethod.PUT -> body ?: byteArrayOf().toRequestBody()
    else -> body
}

private fun IOException.transportError() = if (this is InterruptedIOException) AppError.Timeout() else AppError.Offline()

// OkHttp may follow a 503 with Retry-After: 0 even when connection retries are disabled.
private class OneShotBody(
    private val delegate: RequestBody,
    private val onUploaded: (() -> Unit)?,
) : RequestBody() {
    override fun isOneShot() = true

    override fun contentType() = delegate.contentType()

    override fun contentLength() = delegate.contentLength()

    override fun writeTo(sink: BufferedSink) {
        delegate.writeTo(sink)
        if (onUploaded != null) {
            sink.flush()
            onUploaded()
        }
    }
}
