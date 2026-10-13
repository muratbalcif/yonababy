package com.yonababy.app.feature.notification

import android.app.PendingIntent
import android.content.Intent
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.yonababy.app.MainActivity
import com.yonababy.app.R
import com.yonababy.app.feature.notification.model.QueuedNotice

fun postSystemNotice(context: android.content.Context, item: QueuedNotice, type: String?) {
    val launch = Intent(context, MainActivity::class.java).apply {
        flags = Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
        putExtra("deepLink", item.link)
        item.notificationId?.let { putExtra("notificationId", it) }
    }
    val pending = PendingIntent.getActivity(
        context,
        item.id.hashCode(),
        launch,
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
    )
    val channel = if (type == "SECURITY" || type == "ACCOUNT" || type == "WEEKLY_PREGNANCY" || type == "SUBSCRIPTION") {
        "NUR_HIGH_PRIORITY"
    } else {
        "NUR_ALERTS_V2"
    }
    val notice = NotificationCompat.Builder(context, channel)
        .setSmallIcon(R.drawable.ic_stat_notice)
        .setPriority(NotificationCompat.PRIORITY_HIGH)
        .setCategory(NotificationCompat.CATEGORY_MESSAGE)
        .setContentTitle(item.title)
        .setContentText(item.body)
        .setAutoCancel(true)
        .setContentIntent(pending)
        .build()
    try {
        NotificationManagerCompat.from(context).notify(item.id.hashCode(), notice)
    } catch (_: SecurityException) {
    }
}
