package ru.dejaview.auth

import ru.dejaview.auth.data.SessionRepository
import ru.dejaview.auth.domain.AccountLinks
import ru.dejaview.auth.domain.RegistrationService
import ru.dejaview.auth.domain.passwordChecks
import ru.dejaview.contracts.AppError
import ru.dejaview.contracts.AppResult
import java.util.concurrent.atomic.AtomicReference

internal class DemoAccountLinks(
    private val gateway: DemoGateway,
    private val sessions: SessionRepository,
) : AccountLinks,
    RegistrationService {
    private val resetLogin = AtomicReference<String?>()
    private val registeredName = AtomicReference<String?>()

    override suspend fun requestReset(login: String): AppResult<Unit> {
        resetLogin.set(login.takeUnless { it == "expired" })
        return AppResult.Success(Unit)
    }

    override suspend fun register(
        username: String,
        email: String,
        birthYear: Int,
        password: String,
    ): AppResult<Int> =
        when {
            email == "taken@example.test" -> AppResult.Failure(AppError.Unknown("AUTH_EMAIL_TAKEN"))
            username == "taken" -> AppResult.Failure(AppError.Unknown("AUTH_USERNAME_TAKEN"))
            else -> {
                registeredName.set(username.takeUnless { email == "expired@example.test" })
                AppResult.Success(60)
            }
        }

    override suspend fun resend(email: String) = AppResult.Success(60)

    override suspend fun checkReset(token: String) =
        if (token == DemoMail.Reset.token && resetLogin.get() != null) AppResult.Success(Unit) else expired()

    override suspend fun reset(
        token: String,
        password: String,
    ) = consume(token, DemoMail.Reset, resetLogin)

    override suspend fun changePassword(
        scope: String,
        current: String,
        replacement: String,
    ): AppResult<Unit> =
        when {
            current == "wrong" -> AppResult.Failure(AppError.Validation("current_password", "AUTH_CURRENT_PASSWORD_INVALID"))
            !passwordChecks(replacement).complete -> AppResult.Failure(AppError.Validation("new_password"))
            else -> AppResult.Success(Unit)
        }

    override suspend fun confirm(token: String) = consume(token, DemoMail.Confirmation, registeredName)

    override suspend fun resendExpired(token: String) = AppResult.Success(60)

    private suspend fun consume(
        token: String,
        mail: DemoMail,
        identity: AtomicReference<String?>,
    ): AppResult<Unit> {
        if (token != mail.token) return expired()
        val name = identity.getAndSet(null) ?: return expired()
        return sessions.acceptLink { gateway.issue(name.substringBefore('@')) }
    }

    private fun expired() = AppResult.Failure(AppError.Unknown("AUTH_LINK_EXPIRED"))
}
