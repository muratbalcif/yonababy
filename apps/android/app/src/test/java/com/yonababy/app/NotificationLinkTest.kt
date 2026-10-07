package com.yonababy.app

import com.yonababy.app.feature.notification.model.NotificationTarget
import com.yonababy.app.feature.notification.model.guestCanOpen
import com.yonababy.app.feature.notification.model.parseNotificationLink
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class NotificationLinkTest {
    @Test
    fun linksOpenTheMatchingScreen() {
        assertEquals(NotificationTarget.Daily("abc"), parseNotificationLink("nur://daily-content/abc"))
        assertEquals(NotificationTarget.Week(22), parseNotificationLink("nur://pregnancy/week/22"))
        assertEquals(NotificationTarget.Spirit("verse"), parseNotificationLink("nur://spiritual/verse"))
        assertEquals(NotificationTarget.Forum("topic-1"), parseNotificationLink("nur://forum/topic/topic-1"))
        assertEquals(NotificationTarget.Forum("topic-1", "reply-9"), parseNotificationLink("nur://forum/topic/topic-1/reply/reply-9"))
        assertEquals(NotificationTarget.Inbox, parseNotificationLink("nur://notifications"))
        assertEquals(NotificationTarget.Home, parseNotificationLink("nur://home"))
        assertEquals(NotificationTarget.Care("2026-10-07"), parseNotificationLink("nur://care/2026-10-07"))
        assertEquals(NotificationTarget.Subscription, parseNotificationLink("nur://subscription"))
        assertEquals(NotificationTarget.Profile, parseNotificationLink("nur://profile"))
        assertEquals(NotificationTarget.Security, parseNotificationLink("nur://profile/security"))
        assertNull(parseNotificationLink("nur://something/unknown"))
        assertNull(parseNotificationLink("https://example.com"))
        assertEquals(false, guestCanOpen(NotificationTarget.Security))
        assertEquals(true, guestCanOpen(NotificationTarget.Forum("topic-1")))
    }
}
