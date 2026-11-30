package ru.dejaview.app

import androidx.compose.runtime.mutableStateOf
import androidx.lifecycle.ViewModel
import java.net.URI
import java.net.URISyntaxException

internal class AccountLink(
    val token: String,
    val resetPassword: Boolean,
    val id: String =
        java.util.UUID
            .randomUUID()
            .toString(),
)

internal class PendingAccountLink : ViewModel() {
    val link = mutableStateOf<AccountLink?>(null)
}

private val tokenQuery = Regex("token=([A-Za-z0-9_-]{43})")

internal fun parseAccountLink(
    url: String?,
    trustedHost: String,
): AccountLink? {
    if (url == null || url.length > 512 || trustedHost.isEmpty()) return null
    val uri =
        try {
            URI(url)
        } catch (_: URISyntaxException) {
            return null
        }
    if (
        uri.scheme != "https" || !trustedHost.equals(uri.host, ignoreCase = true) ||
        uri.rawUserInfo != null || uri.port !in setOf(-1, 443) || uri.rawFragment != null
    ) {
        return null
    }
    val reset =
        when (uri.rawPath) {
            "/confirm-email" -> false
            "/reset-password" -> true
            else -> return null
        }
    val token = tokenQuery.matchEntire(uri.rawQuery.orEmpty())?.groupValues?.get(1) ?: return null
    return AccountLink(token, reset)
}
