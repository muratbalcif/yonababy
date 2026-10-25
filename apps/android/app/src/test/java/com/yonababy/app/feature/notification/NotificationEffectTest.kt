package com.yonababy.app.feature.notification

import com.yonababy.app.feature.daily.model.DailyNotificationPref
import com.yonababy.app.feature.notification.domain.DeviceNotifications
import com.yonababy.app.feature.notification.domain.repository.NotificationRepository
import com.yonababy.app.feature.notification.model.InboxNote
import com.yonababy.app.feature.notification.model.NoticeBoard
import com.yonababy.app.feature.notification.model.QueuedNotice
import com.yonababy.app.feature.notification.presentation.NotificationEffect
import com.yonababy.app.feature.notification.viewmodel.NotificationViewModel
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class NotificationEffectTest {
    @Before
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun deletePublishesAMessageAndDropsTheRow() {
        val notes = MemoryNotices()
        val model = NotificationViewModel(notes, deviceNotifications(false))
        model.open()
        assertEquals(1, model.state.value.items.size)
        val seen = mutableListOf<NotificationEffect>()
        val job = CoroutineScope(Dispatchers.Main).launch { model.effect.collect { seen += it } }
        model.dismiss("n1")
        assertEquals(listOf(NotificationEffect.ShowMessage("Bildirim silindi")), seen)
        assertEquals(0, model.state.value.items.size)
        assertNull(model.state.value.error)
        job.cancel()
    }

    @Test
    fun noticeBoardKeepsTheForegroundQueueAndTraySeparate() {
        val board = NoticeBoard()
        board.offer(QueuedNotice("1", "Başlık", "Gövde", "nur://home", "n1"))
        assertEquals("1", board.foreground.value?.id)
        board.dismiss()
        assertNull(board.foreground.value)
        board.hold("nur://home", "n1")
        assertEquals("nur://home", board.tray.value?.link)
        board.consume()
        assertNull(board.tray.value)
    }
}

private class MemoryNotices : NotificationRepository {
    private val hidden = mutableSetOf<String>()
    private val items = listOf(InboxNote("n1", "Başlık", "Gövde", "nur://home", false, "2026-01-01T00:00:00Z"))

    override suspend fun dailyNotification(): DailyNotificationPref = DailyNotificationPref(false, null)
    override suspend fun saveDailyNotification(enabled: Boolean, time: String?): DailyNotificationPref = DailyNotificationPref(enabled, time)
    override suspend fun notificationTypes(): Map<String, Boolean> = emptyMap()
    override suspend fun saveNotificationTypes(pushEnabled: Boolean?, types: Map<String, Boolean>?): Map<String, Boolean> = emptyMap()
    override fun hiddenNoticeIds(): Set<String> = hidden
    override fun hideNotices(ids: Collection<String>) { hidden += ids }
    override suspend fun notifications(unread: Boolean): List<InboxNote> = items
    override suspend fun unreadNotificationCount(): Int = 0
    override suspend fun readNotification(id: String) = Unit
    override suspend fun readAllNotifications() = Unit
    override fun noticeChoice(): String? = null
    override fun saveNoticeChoice(choice: String) = Unit
    override suspend fun registerStoredPushToken(fresh: String?): Boolean = false
}

private fun deviceNotifications(enabled: Boolean): DeviceNotifications = object : DeviceNotifications {
    override fun enabled(): Boolean = enabled
}
