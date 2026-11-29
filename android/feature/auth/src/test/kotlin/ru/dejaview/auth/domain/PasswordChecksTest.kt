package ru.dejaview.auth.domain

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PasswordChecksTest {
    @Test fun acceptsTheServerPolicyIncludingUnicodeSpecialCharacters() {
        assertTrue(passwordChecks("Cinema!2000").complete)
        assertTrue(passwordChecks("Cinema20я").complete)
        assertTrue(passwordChecks("Az1" + "🎬".repeat(125)).complete)
        assertFalse(passwordChecks("Az1" + "🎬".repeat(126)).complete)
    }

    @Test fun reportsMissingRequirementsIndependently() {
        assertFalse(passwordChecks("Az!199").length)
        assertFalse(passwordChecks("cinema!2000").mixedCase)
        assertFalse(passwordChecks("Cinema!!").digit)
        assertFalse(passwordChecks("Cinema2000").special)
    }
}
