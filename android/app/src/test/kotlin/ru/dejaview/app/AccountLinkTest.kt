package ru.dejaview.app

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AccountLinkTest {
    private val host = "app.example.test"
    private val token = "A".repeat(43)

    @Test fun acceptsOnlyTheDocumentedPaths() {
        val reset = parseAccountLink("https://$host/reset-password?token=$token", host)
        assertTrue(reset?.resetPassword == true)
        assertEquals(token, reset?.token)
        val confirmation = parseAccountLink("https://$host/confirm-email?token=$token", host)
        assertEquals(false, confirmation?.resetPassword)
        assertEquals(token, confirmation?.token)
    }

    @Test fun rejectsUntrustedOriginsAndAmbiguousTokens() {
        val invalid =
            listOf(
                "http://$host/reset-password?token=$token",
                "https://$host.other.test/reset-password?token=$token",
                "https://other.test@$host/reset-password?token=$token",
                "https://$host:444/reset-password?token=$token",
                "https://$host/redirect?token=$token",
                "https://$host/reset-password?token=$token&token=$token",
                "https://$host/reset-password?token=$token#fragment",
                "https://$host/reset-password?token=short",
                "https://$host/reset-password?token=%41${token.drop(1)}",
            )
        invalid.forEach { assertNull(parseAccountLink(it, host)) }
        assertNull(parseAccountLink("https://$host/reset-password?token=$token", ""))
    }
}
