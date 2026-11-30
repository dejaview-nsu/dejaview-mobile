package ru.dejaview.library.data

import ru.dejaview.contracts.AppError
import ru.dejaview.contracts.AppResult

internal val unauthenticated = AppResult.Failure(AppError.Unauthenticated())

internal fun AppResult<*>.toUnit(): AppResult<Unit> =
    when (this) {
        is AppResult.Success -> AppResult.Success(Unit)
        is AppResult.Failure -> this
    }
