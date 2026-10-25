package com.yonababy.app

import com.yonababy.app.analytics.notificationTargetName
import com.yonababy.app.feature.couple.model.coupleSurface
import com.yonababy.app.feature.notification.model.NotificationTarget
import com.yonababy.app.feature.notification.model.guestCanOpen
import com.yonababy.app.feature.notification.model.inboxMatchesType
import com.yonababy.app.feature.notification.model.NoticeDay
import com.yonababy.app.feature.notification.model.noticeClock
import com.yonababy.app.feature.notification.model.noticeDay
import java.time.Instant
import com.yonababy.app.feature.notification.model.noticeKindLabel
import com.yonababy.app.feature.notification.model.noticeOpensLink
import com.yonababy.app.feature.notification.model.parseNotificationLink
import com.yonababy.app.session.hiddenNoticeKey
import com.yonababy.app.session.parseHiddenNotices
import com.yonababy.app.session.userScopedKey
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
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
        assertEquals(NotificationTarget.Couple, parseNotificationLink("nur://couple"))
        assertNull(parseNotificationLink("nur://something/unknown"))
        assertNull(parseNotificationLink("https://example.com"))
        assertEquals(false, guestCanOpen(NotificationTarget.Security))
        assertEquals(true, guestCanOpen(NotificationTarget.Forum("topic-1")))
        assertEquals(true, guestCanOpen(NotificationTarget.Couple))
        assertEquals("couple", notificationTargetName(NotificationTarget.Couple))
        assertEquals("account", coupleSurface(accountRequired = true, ownedStatus = null, joined = false))
        assertEquals("pending", coupleSurface(accountRequired = false, ownedStatus = "pending", joined = false))
        assertEquals("linked", coupleSurface(accountRequired = false, ownedStatus = "active", joined = false))
        assertEquals("invite", coupleSurface(accountRequired = false, ownedStatus = null, joined = false))
    }

    @Test
    fun typeFilterKeepsTheMatchingKind() {
        assertTrue(inboxMatchesType("SPIRITUAL", null))
        assertTrue(inboxMatchesType("SPIRITUAL", "SPIRITUAL"))
        assertFalse(inboxMatchesType("CARE", "SPIRITUAL"))
        assertTrue(inboxMatchesType("FORUM_REPLY", "FORUM"))
        assertTrue(inboxMatchesType("FORUM_LIKE", "FORUM"))
        assertFalse(inboxMatchesType("SYSTEM", "FORUM"))
    }

    @Test
    fun groupsNoticesByIstanbulDay() {
        val now = Instant.parse("2026-10-09T18:00:00Z")
        assertEquals(NoticeDay.Today, noticeDay("2026-10-09T10:00:00Z", now))
        assertEquals(NoticeDay.Today, noticeDay("2026-10-08T21:30:00Z", now))
        assertEquals(NoticeDay.Yesterday, noticeDay("2026-10-08T18:00:00Z", now))
        assertEquals(NoticeDay.Earlier, noticeDay("2026-10-07T18:00:00Z", now))
        assertEquals(NoticeDay.Earlier, noticeDay("not-a-date", now))
    }

    @Test
    fun opensOnlyAKnownLinkAndHidesTheTypeCode() {
        assertTrue(noticeOpensLink("nur://home"))
        assertFalse(noticeOpensLink(""))
        assertFalse(noticeOpensLink("nur://something/unknown"))
        assertEquals("Manevi", noticeKindLabel("SPIRITUAL"))
        assertEquals("Forum", noticeKindLabel("FORUM_REPLY"))
        assertEquals("Bildirim", noticeKindLabel("NOT_A_TYPE"))
        assertEquals("7 Eki 17:00", noticeClock("2026-10-07T14:00:00Z"))
        assertEquals("", noticeClock("not-a-date"))
        assertEquals(setOf("a", "b"), parseHiddenNotices(" a, b "))
        assertTrue(userScopedKey(hiddenNoticeKey("user-1"), "user-1"))
        assertFalse(userScopedKey(hiddenNoticeKey("user-1"), "user-2"))
        assertTrue(userScopedKey("notice.choice.user-1", "user-1"))
        assertFalse(userScopedKey("notice.choice.user-1", "user-2"))
    }
}
