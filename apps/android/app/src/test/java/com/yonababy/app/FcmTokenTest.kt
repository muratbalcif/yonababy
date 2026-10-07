package com.yonababy.app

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
}
