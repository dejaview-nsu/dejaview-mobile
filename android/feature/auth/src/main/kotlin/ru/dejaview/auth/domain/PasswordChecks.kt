package ru.dejaview.auth.domain

internal data class PasswordChecks(
    val length: Boolean,
    val mixedCase: Boolean,
    val digit: Boolean,
    val special: Boolean,
) {
    val complete: Boolean get() = length && mixedCase && digit && special
}

internal fun passwordChecks(password: String): PasswordChecks =
    PasswordChecks(
        length = password.codePointCount(0, password.length) in 8..128,
        mixedCase = password.any { it in 'A'..'Z' } && password.any { it in 'a'..'z' },
        digit = password.any { it in '0'..'9' },
        special = password.any { it !in 'A'..'Z' && it !in 'a'..'z' && it !in '0'..'9' },
    )
