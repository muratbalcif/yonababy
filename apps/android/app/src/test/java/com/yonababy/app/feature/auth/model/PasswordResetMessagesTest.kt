package com.yonababy.app.feature.auth.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test

class PasswordResetMessagesTest {
    @Test
    fun unknownAccountUsesTheSameMessageAsASentReset() {
        val missing = passwordResetOutcome("ERROR_USER_NOT_FOUND")
        val disabled = passwordResetOutcome("ERROR_USER_DISABLED")
        assertEquals(200 to PASSWORD_RESET_ACCEPTED, missing)
        assertEquals(missing, disabled)
        assertFalse(missing.second.contains("bulunamadı", ignoreCase = true))
    }

    @Test
    fun configurationFailuresStayDistinctFromAMissingAccount() {
        assertEquals(400 to "E-posta adresi geçersiz.", passwordResetOutcome("ERROR_INVALID_EMAIL"))
        assertEquals(429, passwordResetOutcome("ERROR_TOO_MANY_REQUESTS").first)
        assertEquals(0 to "Bağlantı kurulamadı.", passwordResetOutcome("ERROR_NETWORK_REQUEST_FAILED"))
        assertEquals(503, passwordResetOutcome("ERROR_OPERATION_NOT_ALLOWED").first)
        assertEquals(503, passwordResetOutcome("ERROR_INVALID_SENDER").first)
        assertEquals(503, passwordResetOutcome("ERROR_UNAUTHORIZED_DOMAIN").first)
        assertEquals(400 to "Parola sıfırlama e-postası gönderilemedi.", passwordResetOutcome("UNKNOWN"))
    }

    @Test
    fun verificationDoesNotClaimTheMessageWasSent() {
        assertEquals(503, emailVerificationOutcome("ERROR_INVALID_SENDER").first)
        assertEquals(400 to "Doğrulama e-postası gönderilemedi.", emailVerificationOutcome("MISSING_USER"))
    }
}
