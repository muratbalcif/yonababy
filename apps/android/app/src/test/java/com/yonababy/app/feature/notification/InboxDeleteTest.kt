package com.yonababy.app.feature.notification

import com.yonababy.app.feature.notification.model.inboxClearPrompt
import com.yonababy.app.feature.notification.model.inboxDeleteFailed
import com.yonababy.app.feature.notification.model.inboxDeletedMessage
import com.yonababy.app.feature.notification.model.inboxRemovedIds
import org.junit.Assert.assertEquals
import org.junit.Test

class InboxDeleteTest {
    @Test
    fun clearPromptCountsTheNoticesThatWillGo() {
        assertEquals("1 bildirim silinecek.", inboxClearPrompt(1))
        assertEquals("4 bildirim silinecek.", inboxClearPrompt(4))
    }

    @Test
    fun onlyPersistedIdsLeaveTheList() {
        val removed = inboxRemovedIds(listOf("a", "b"), setOf("a"))
        assertEquals(listOf("a"), removed)
        assertEquals("Bildirim silindi", inboxDeletedMessage)
        assertEquals("Bildirim silinemedi.", inboxDeleteFailed)
    }
}
