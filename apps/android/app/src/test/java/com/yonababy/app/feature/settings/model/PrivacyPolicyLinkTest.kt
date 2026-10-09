package com.yonababy.app.feature.settings.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class PrivacyPolicyLinkTest {
    @Test
    fun keepsAnHttpsPolicyAddress() {
        assertEquals(
            "https://admin.yonababy.com/gizlilik-politikasi",
            privacyPolicyHttpsUrl(" https://admin.yonababy.com/gizlilik-politikasi "),
        )
    }

    @Test
    fun dropsABlankOrInsecureAddress() {
        assertNull(privacyPolicyHttpsUrl(""))
        assertNull(privacyPolicyHttpsUrl("http://admin.yonababy.com/gizlilik-politikasi"))
    }
}
