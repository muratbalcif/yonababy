package com.yonababy.app

import com.yonababy.app.feature.notification.model.NoticeQueue
import com.yonababy.app.feature.notification.model.QueuedNotice
import com.yonababy.app.feature.notification.model.noticeLink
import com.yonababy.app.feature.notification.model.noticeSurface
import com.yonababy.app.feature.notification.model.shouldPostSystemNotice
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class NoticeQueueTest {
    @Test
    fun showsOneAtATimeAndSkipsDuplicates() {
        val queue = NoticeQueue()
        assertTrue(queue.offer(notice("1")))
        assertTrue(queue.offer(notice("2")))
        assertFalse(queue.offer(notice("1")))
        assertEquals("1", queue.showing?.id)
        queue.dismiss()
        assertEquals("2", queue.showing?.id)
        queue.dismiss()
        assertNull(queue.showing)
    }

    @Test
    fun keepsTheLinkUntilTheShellCanOpenIt() {
        assertEquals("nur://daily-content/123", noticeLink("nur://daily-content/123", null, null))
        assertEquals("nur://forum/topic/4", noticeLink(null, "nur://forum/topic/4", "nur://home"))
        assertNull(noticeLink("https://example.com", null, null))
        assertEquals("banner", noticeSurface(true))
        assertEquals("system", noticeSurface(false))
        assertFalse(shouldPostSystemNotice(foreground = true, hasDisplayPayload = true))
        assertFalse(shouldPostSystemNotice(foreground = true, hasDisplayPayload = false))
        assertFalse(shouldPostSystemNotice(foreground = false, hasDisplayPayload = true))
        assertTrue(shouldPostSystemNotice(foreground = false, hasDisplayPayload = false))
    }

    private fun notice(id: String) = QueuedNotice(id, "Başlık", "Gövde", "nur://home", id)
}
