package com.yonababy.app

import com.yonababy.app.feature.notification.model.choiceAfterOpeningOsSettings
import com.yonababy.app.feature.notification.model.nextNoticeStep
import com.yonababy.app.feature.notification.model.resumeRegistersDevice
import com.yonababy.app.feature.notification.model.showNoticeOffer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class NoticePermissionTest {
    @Test
    fun asksOnceThenSendsTheUserToSettings() {
        assertEquals("ready", nextNoticeStep(runtimePermission = false, enabled = true, asked = false))
        assertEquals("settings", nextNoticeStep(runtimePermission = false, enabled = false, asked = false))
        assertEquals("ask", nextNoticeStep(runtimePermission = true, enabled = false, asked = false))
        assertEquals("settings", nextNoticeStep(runtimePermission = true, enabled = false, asked = true))
        assertEquals("ready", nextNoticeStep(runtimePermission = true, enabled = true, asked = true))
    }

    @Test
    fun returningFromOsSettingsRemembersTheAskAndRegistersWhenEnabled() {
        assertEquals("asked", choiceAfterOpeningOsSettings(null))
        assertEquals("asked", choiceAfterOpeningOsSettings("skip"))
        assertEquals("allow", choiceAfterOpeningOsSettings("allow"))
        assertFalse(resumeRegistersDevice(openedSettings = false, enabled = true))
        assertFalse(resumeRegistersDevice(openedSettings = true, enabled = false))
        assertTrue(resumeRegistersDevice(openedSettings = true, enabled = true))
    }

    @Test
    fun offerAppearsOnlyBeforeAChoiceAndWhileNotificationsAreOff() {
        assertTrue(showNoticeOffer(null, notificationsEnabled = false))
        assertFalse(showNoticeOffer(null, notificationsEnabled = true))
        assertFalse(showNoticeOffer("skip", notificationsEnabled = false))
        assertFalse(showNoticeOffer("allow", notificationsEnabled = false))
        assertFalse(showNoticeOffer("asked", notificationsEnabled = false))
    }
}
