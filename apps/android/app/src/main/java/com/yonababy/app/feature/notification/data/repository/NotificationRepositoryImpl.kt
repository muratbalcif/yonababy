package com.yonababy.app.feature.notification.data.repository

import com.yonababy.app.api.YonababyApi
import com.yonababy.app.feature.daily.model.DailyNotificationPref
import com.yonababy.app.feature.notification.data.PushDeviceRegistration
import com.yonababy.app.feature.notification.domain.repository.NotificationRepository
import com.yonababy.app.feature.notification.model.InboxNote
import com.yonababy.app.session.LocalCache
import com.yonababy.app.session.SessionManager
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class NotificationRepositoryImpl @Inject constructor(
    private val api: YonababyApi,
    private val session: SessionManager,
    private val cache: LocalCache,
    private val devices: PushDeviceRegistration,
) : NotificationRepository {
    override suspend fun dailyNotification(): DailyNotificationPref = session.requireSession { api.dailyNotification() }

    override suspend fun saveDailyNotification(enabled: Boolean, time: String?): DailyNotificationPref =
        session.requireSession { api.saveDailyNotification(enabled, time) }

    override suspend fun notificationTypes(): Map<String, Boolean> = session.requireSession { api.notificationTypes() }

    override suspend fun saveNotificationTypes(pushEnabled: Boolean?, types: Map<String, Boolean>?): Map<String, Boolean> =
        session.requireSession { api.saveNotificationTypes(pushEnabled, types) }

    override fun hiddenNoticeIds(): Set<String> = cache.readHiddenNotices(session.userId())

    override fun hideNotices(ids: Collection<String>) {
        val id = session.userId()
        if (id.isBlank()) {
            return
        }
        cache.writeHiddenNotices(id, cache.readHiddenNotices(id) + ids.filter { it.isNotBlank() })
    }

    override suspend fun notifications(unread: Boolean): List<InboxNote> = session.requireSession { api.notifications(unread) }

    override suspend fun unreadNotificationCount(): Int = session.requireSession { api.unreadNotificationCount() }

    override suspend fun readNotification(id: String) {
        session.requireSession { api.readNotification(id) }
    }

    override suspend fun readAllNotifications() {
        session.requireSession { api.readAllNotifications() }
    }

    override fun noticeChoice(): String? = cache.readNoticeChoice(session.userId())

    override fun saveNoticeChoice(choice: String) {
        cache.saveNoticeChoice(session.userId(), choice)
    }

    override suspend fun registerStoredPushToken(fresh: String?): Boolean = devices.register(fresh, session.userId())
}
