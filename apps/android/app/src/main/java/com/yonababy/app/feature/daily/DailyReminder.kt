package com.yonababy.app.feature.daily

import com.yonababy.app.feature.daily.domain.DailyAlarm
import com.yonababy.app.feature.daily.model.DailyItem
import com.yonababy.app.feature.daily.model.dailyNoticeDue
import com.yonababy.app.feature.daily.model.nextIstanbulDelayMillis

import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import com.yonababy.app.MainActivity
import com.yonababy.app.R
import dagger.hilt.android.qualifiers.ApplicationContext
import java.time.LocalDate
import java.time.ZoneId
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class DailyReminder @Inject constructor(@ApplicationContext private val context: Context) : DailyAlarm {
    private val prefs = context.getSharedPreferences("yonababy.daily", Context.MODE_PRIVATE)

    override fun sync(enabled: Boolean, time: String?, item: DailyItem?) {
        prefs.edit()
            .putBoolean("enabled", enabled)
            .putString("time", time)
            .putString("title", item?.title)
            .putString("summary", item?.summary)
            .putString("id", item?.id)
            .putString("date", item?.date)
            .apply()
        armDaily(context, enabled, time)
    }

    fun restore() {
        armDaily(context, prefs.getBoolean("enabled", false), prefs.getString("time", null))
    }
}

internal fun clearStoredDaily(context: Context) {
    context.getSharedPreferences("yonababy.daily", Context.MODE_PRIVATE).edit().clear().apply()
    armDaily(context, false, null)
}

fun restoreDailyReminder(context: Context) {
    val prefs = context.getSharedPreferences("yonababy.daily", Context.MODE_PRIVATE)
    armDaily(context, prefs.getBoolean("enabled", false), prefs.getString("time", null))
}

private fun armDaily(context: Context, enabled: Boolean, time: String?) {
    val alarm = context.getSystemService(AlarmManager::class.java)
    val pending = pending(context)
    if (!enabled || time == null) {
        alarm.cancel(pending)
        return
    }
    val parts = time.split(":")
    val hour = parts.getOrNull(0)?.toIntOrNull() ?: return
    val minute = parts.getOrNull(1)?.toIntOrNull() ?: return
    val trigger = System.currentTimeMillis() + nextIstanbulDelayMillis(System.currentTimeMillis(), hour, minute)
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && !alarm.canScheduleExactAlarms()) {
        alarm.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, trigger, pending)
    } else {
        alarm.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, trigger, pending)
    }
}

class DailyReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val prefs = context.getSharedPreferences("yonababy.daily", Context.MODE_PRIVATE)
        if (!prefs.getBoolean("enabled", false)) {
            return
        }
        val today = LocalDate.now(ZoneId.of("Europe/Istanbul")).toString()
        val title = prefs.getString("title", null)
        val date = prefs.getString("date", null)
        if (!dailyNoticeDue(prefs.getBoolean("enabled", false), title, date, prefs.getString("shown", null), today)) {
            return
        }
        val manager = context.getSystemService(NotificationManager::class.java)
        if (!manager.areNotificationsEnabled()) {
            return
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            manager.createNotificationChannel(NotificationChannel("daily", context.getString(R.string.daily_reading), NotificationManager.IMPORTANCE_DEFAULT))
        }
        val open = Intent(context, MainActivity::class.java).putExtra("dailyId", prefs.getString("id", null))
        val notification = NotificationCompat.Builder(context, "daily")
            .setSmallIcon(R.drawable.ic_mark)
            .setContentTitle(title)
            .setContentText(prefs.getString("summary", null) ?: context.getString(R.string.todays_reading_ready))
            .setContentIntent(PendingIntent.getActivity(context, 2, open, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE))
            .setAutoCancel(true)
            .build()
        manager.notify(41, notification)
        prefs.edit().putString("shown", today).apply()
        val time = prefs.getString("time", null) ?: return
        val parts = time.split(":")
        val hour = parts.getOrNull(0)?.toIntOrNull() ?: return
        val minute = parts.getOrNull(1)?.toIntOrNull() ?: return
        val alarm = context.getSystemService(AlarmManager::class.java)
        val trigger = System.currentTimeMillis() + nextIstanbulDelayMillis(System.currentTimeMillis(), hour, minute)
        alarm.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, trigger, pending(context))
    }
}

private fun pending(context: Context): PendingIntent {
    val intent = Intent(context, DailyReminderReceiver::class.java)
    return PendingIntent.getBroadcast(context, 41, intent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
}
