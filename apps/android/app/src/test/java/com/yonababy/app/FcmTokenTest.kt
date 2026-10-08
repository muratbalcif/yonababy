package com.yonababy.app

import com.yonababy.app.feature.notification.data.shouldSendPushRegistration
import com.yonababy.app.feature.notification.model.isFcmRegistrationToken
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class FcmTokenTest {
    @Test
    fun acceptsARegistrationTokenAndRejectsAnInstallationId() {
        val registration = "a".repeat(20) + ":" + "b".repeat(80)
        assertTrue(isFcmRegistrationToken(" $registration "))
        assertFalse(isFcmRegistrationToken("11111111-1111-1111-1111-111111111111"))
        assertFalse(isFcmRegistrationToken("com.google.android.gms.tasks.zzw@1a2b3c"))
        assertFalse(isFcmRegistrationToken(""))
    }

    @Test
    fun skipsTheSameTokenForTheSameUserAndSendsAfterASwitch() {
        val token = "a".repeat(140)
        assertFalse(shouldSendPushRegistration(token, "user-a", "device-1", token, "user-a"))
        assertTrue(shouldSendPushRegistration(token, "user-a", "device-1", token, "user-b"))
        assertTrue(shouldSendPushRegistration(token, "user-a", "device-1", token + "x", "user-a"))
        assertTrue(shouldSendPushRegistration(token, "user-a", null, token, "user-a"))
        assertTrue(shouldSendPushRegistration(token, "user-a", "device-1", token, ""))
    }
}
