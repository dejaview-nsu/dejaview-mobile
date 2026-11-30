package ru.dejaview.auth.domain

import ru.dejaview.contracts.AppResult

internal interface AccountLinks {
    suspend fun requestReset(login: String): AppResult<Unit>

    suspend fun checkReset(token: String): AppResult<Unit>

    suspend fun reset(
        token: String,
        password: String,
    ): AppResult<Unit>

    suspend fun changePassword(
        scope: String,
        current: String,
        replacement: String,
    ): AppResult<Unit>

    suspend fun confirm(token: String): AppResult<Unit>

    suspend fun resendExpired(token: String): AppResult<Int>
}
