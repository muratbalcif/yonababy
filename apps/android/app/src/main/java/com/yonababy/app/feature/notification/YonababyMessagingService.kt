package com.yonababy.app.feature.notification

import com.yonababy.core.watchface.localization.localized

import androidx.core.app.NotificationManagerCompat
import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage
import com.yonababy.app.YonababyApplication
import com.yonababy.app.feature.notification.model.NoticeBoard
import com.yonababy.app.feature.notification.model.QueuedNotice
import com.yonababy.app.feature.notification.model.isFcmRegistrationToken
import com.yonababy.app.feature.notification.model.noticeSurface
import com.yonababy.app.feature.notification.model.shouldPostSystemNotice
import com.yonababy.app.session.LocalCache
import com.yonababy.app.feature.notification.domain.repository.NotificationRepository
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import javax.inject.Inject

@AndroidEntryPoint
class YonababyMessagingService : FirebaseMessagingService() {
    @Inject lateinit var cache: LocalCache
    @Inject lateinit var notices: NotificationRepository
    @Inject lateinit var board: NoticeBoard

    override fun onMessageReceived(message: RemoteMessage) {
        val data = message.data
        val link = data["deepLink"]?.takeIf { it.startsWith("nur://") } ?: return
        val id = data["notificationId"]?.takeIf { it.isNotBlank() }
        val item = QueuedNotice(
            id = id ?: link,
            title = data["title"] ?: message.notification?.title ?: localized("loc_yonababymessagingservice_bildirim"),
            body = data["body"] ?: message.notification?.body.orEmpty(),
            link = link,
            notificationId = id,
        )
        val foreground = (applicationContext as YonababyApplication).inForeground
        if (noticeSurface(foreground) == "banner") {
            board.offer(item)
        }
        if (shouldPostSystemNotice(foreground, message.notification != null)) {
            postSystemNotice(this, item, data["type"])
        }
    }

    override fun onNewToken(token: String) {
        if (!isFcmRegistrationToken(token)) {
            return
        }
        cache.savePushToken(token)
        if (notices.noticeChoice() != "allow") {
            return
        }
        if (!NotificationManagerCompat.from(this).areNotificationsEnabled()) {
            return
        }
        CoroutineScope(Dispatchers.IO).launch {
            try {
                notices.registerStoredPushToken(token)
            } catch (_: Exception) {
            }
        }
    }
}
