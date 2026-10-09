package com.yonababy.app.feature.settings.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class PrivacyPolicyLinkTest {
    @Test
    fun keepsAnHttpsPolicyAddress() {
        assertEquals(
            "https://yonababy.com/gizlilik-politikasi",
            privacyPolicyHttpsUrl(" https://yonababy.com/gizlilik-politikasi "),
        )
    }

    @Test
    fun dropsABlankOrInsecureAddress() {
        assertNull(privacyPolicyHttpsUrl(""))
        assertNull(privacyPolicyHttpsUrl("http://yonababy.com/gizlilik-politikasi"))
    }
}
