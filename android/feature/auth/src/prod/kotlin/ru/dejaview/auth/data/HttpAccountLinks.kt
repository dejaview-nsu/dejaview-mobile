package ru.dejaview.auth.data

import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.put
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.RequestBody.Companion.toRequestBody
import ru.dejaview.auth.domain.AccountLinks
import ru.dejaview.auth.domain.LoginResult
import ru.dejaview.contracts.AppError
import ru.dejaview.contracts.AppResult
import ru.dejaview.network.BackendClient
import ru.dejaview.network.BackendResponse

internal class HttpAccountLinks(
    private val client: BackendClient,
    private val sessions: SessionRepository,
) : AccountLinks {
    override suspend fun requestReset(login: String) = send("password-reset/request", "login" to login).expect(202)

    override suspend fun checkReset(token: String) = send("password-reset/check", "token" to token).expect(204)

    override suspend fun reset(
        token: String,
        password: String,
    ) = sessions.acceptLink { send("password-reset/complete", "token" to token, "new_password" to password).session() }

    override suspend fun confirm(token: String) = sessions.acceptLink { send("confirm-email", "token" to token).session() }

    override suspend fun resendExpired(token: String): AppResult<Int> {
        val reply = send("resend-confirmation", "token" to token)
        val seconds = (reply.body?.get("resend_after") as? JsonPrimitive)?.takeUnless { it.isString }?.intOrNull
        return if (reply.status == 202 && seconds != null && seconds in 0..60) {
            AppResult.Success(seconds)
        } else {
            AppResult.Failure(reply.linkError())
        }
    }

    private suspend fun send(
        path: String,
        vararg fields: Pair<String, String>,
    ): BackendResponse {
        val body = buildJsonObject { fields.forEach { (name, value) -> put(name, value) } }
        return client.send("auth/$path", body.toString().toRequestBody("application/json".toMediaType()))
    }

    private fun BackendResponse.expect(expected: Int): AppResult<Unit> =
        if (status == expected) AppResult.Success(Unit) else AppResult.Failure(linkError())

    private fun BackendResponse.session(): LoginReply {
        val identity = HttpSessionGateway.identity(body)
        return if (status == 200 && identity != null) {
            LoginReply.Accepted(identity, cookies)
        } else {
            LoginReply.Failure(LoginResult.Rejected(linkError()))
        }
    }

    private fun BackendResponse.linkError(): AppError =
        if (status == 410) AppError.Unknown("AUTH_LINK_EXPIRED") else error ?: AppError.Unknown("INVALID_RESPONSE")
}
