package com.yonababy.app.feature.notification.data

import android.content.Context
import androidx.core.app.NotificationManagerCompat
import com.yonababy.app.feature.notification.domain.DeviceNotifications
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class DeviceNotificationsImpl @Inject constructor(
    @ApplicationContext private val context: Context,
) : DeviceNotifications {
    override fun enabled(): Boolean = NotificationManagerCompat.from(context).areNotificationsEnabled()
}
