package com.yonababy.app.feature.notification.domain.repository

import com.yonababy.app.feature.daily.model.DailyNotificationPref
import com.yonababy.app.feature.notification.model.InboxNote

interface NotificationRepository {
    suspend fun dailyNotification(): DailyNotificationPref

    suspend fun saveDailyNotification(enabled: Boolean, time: String?): DailyNotificationPref

    suspend fun notificationTypes(): Map<String, Boolean>

    suspend fun saveNotificationTypes(pushEnabled: Boolean?, types: Map<String, Boolean>?): Map<String, Boolean>

    fun hiddenNoticeIds(): Set<String>

    fun hideNotices(ids: Collection<String>)

    suspend fun notifications(unread: Boolean): List<InboxNote>

    suspend fun unreadNotificationCount(): Int

    suspend fun readNotification(id: String)

    suspend fun readAllNotifications()

    fun noticeChoice(): String?

    fun saveNoticeChoice(choice: String)

    suspend fun registerStoredPushToken(fresh: String? = null): Boolean
}
