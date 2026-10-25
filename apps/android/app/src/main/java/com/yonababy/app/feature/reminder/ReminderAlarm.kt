package com.yonababy.app.feature.reminder

import com.yonababy.core.watchface.localization.localized

import com.yonababy.app.feature.reminder.model.ReminderPlan
import com.yonababy.app.feature.reminder.model.nextReminderSlot
import com.yonababy.app.feature.reminder.model.reminderTriggerMillis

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
import com.yonababy.app.feature.daily.restoreDailyReminder
import com.google.gson.JsonSyntaxException
import com.yonababy.app.api.ReminderWire
import com.yonababy.app.api.apiGson
import com.yonababy.app.api.toPlan
import java.time.ZoneId

private const val PREFS = "yonababy.reminders"
private const val ACTION = "com.yonababy.app.REMINDER"
private const val CHANNEL = "reminders"

fun syncReminderAlarms(context: Context, plans: List<ReminderPlan>, showPreview: Boolean) {
    val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
    val encoded = apiGson.toJson(plans)
    prefs.edit().putString("plans", encoded.toString()).putBoolean("showPreview", showPreview).apply()
    val manager = context.getSystemService(NotificationManager::class.java)
    val allowed = manager.areNotificationsEnabled()
    plans.forEach { plan ->
        val code = requestCode(context, plan.id)
        val alarm = context.getSystemService(AlarmManager::class.java)
        val pending = alarmIntent(context, plan.id, code, 0L)
        alarm.cancel(pending)
        if (!allowed || !plan.isEnabled) {
            return@forEach
        }
        val slot = nextReminderSlot(plan, java.time.ZonedDateTime.now()) ?: return@forEach
        val trigger = reminderTriggerMillis(slot, ZoneId.systemDefault())
        if (trigger <= System.currentTimeMillis()) {
            return@forEach
        }
        val next = alarmIntent(context, plan.id, code, trigger)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && !alarm.canScheduleExactAlarms()) {
            alarm.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, trigger, next)
        } else {
            alarm.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, trigger, next)
        }
    }
}

fun reminderShowPreview(context: Context): Boolean =
    context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getBoolean("showPreview", false)

fun reminderFiredIds(context: Context): Set<String> {
    val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
    return prefs.all.keys.filter { it.startsWith("fired.") && prefs.getBoolean(it, false) }.map { it.removePrefix("fired.") }.toSet()
}

fun clearReminderFired(context: Context, id: String) {
    context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().remove("fired.$id").apply()
}

class ReminderAlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != ACTION) {
            restoreDailyReminder(context)
            restoreReminderAlarms(context)
            return
        }
        val id = intent.getStringExtra("reminderId") ?: return
        val slot = intent.getLongExtra("slot", 0L)
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val plans = cachedPlans(prefs.getString("plans", null))
        val plan = plans.find { it.id == id && it.isEnabled } ?: return
        val manager = context.getSystemService(NotificationManager::class.java)
        val late = slot > 0 && System.currentTimeMillis() - slot > 30 * 60 * 1000
        if (manager.areNotificationsEnabled() && !late) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                manager.createNotificationChannel(NotificationChannel(CHANNEL, context.getString(R.string.reminders), NotificationManager.IMPORTANCE_DEFAULT))
            }
            val open = Intent(context, MainActivity::class.java).putExtra("reminderId", id)
            val showPreview = prefs.getBoolean("showPreview", false)
            val notification = NotificationCompat.Builder(context, CHANNEL)
                .setSmallIcon(R.drawable.ic_mark)
                .setContentTitle(plan.title)
                .setContentText(plan.description)
                .setVisibility(NotificationCompat.VISIBILITY_PRIVATE)
                .setPublicVersion(
                    NotificationCompat.Builder(context, CHANNEL)
                        .setSmallIcon(R.drawable.ic_mark)
                        .setContentTitle(if (showPreview) plan.title else localized("loc_reminderalarm_hatirlatma"))
                        .build(),
                )
                .setContentIntent(PendingIntent.getActivity(context, requestCode(context, id), open, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE))
                .setAutoCancel(true)
                .build()
            manager.notify(requestCode(context, id), notification)
            if (plan.recurrenceType == "once") {
                prefs.edit().putBoolean("fired.$id", true).apply()
            }
        }
        syncReminderAlarms(context, plans, prefs.getBoolean("showPreview", false))
    }
}

class ReminderRestoreReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        restoreDailyReminder(context)
        restoreReminderAlarms(context)
    }
}

internal fun clearStoredReminders(context: Context) {
    val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
    val alarm = context.getSystemService(AlarmManager::class.java)
    cachedPlans(prefs.getString("plans", null)).forEach { plan ->
        val code = prefs.getInt("code.${plan.id}", 0)
        if (code != 0) {
            alarm.cancel(alarmIntent(context, plan.id, code, 0L))
        }
    }
    prefs.edit().clear().apply()
}

private fun restoreReminderAlarms(context: Context) {
    val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
    syncReminderAlarms(context, cachedPlans(prefs.getString("plans", null)), prefs.getBoolean("showPreview", false))
}

private fun cachedPlans(raw: String?): List<ReminderPlan> {
    if (raw.isNullOrBlank()) {
        return emptyList()
    }
    val items = try {
        apiGson.fromJson(raw, Array<ReminderWire>::class.java)
    } catch (_: JsonSyntaxException) {
        return emptyList()
    } ?: return emptyList()
    return items.mapNotNull { item ->
        try {
            item.toPlan()
        } catch (_: Exception) {
            null
        }
    }
}

private fun requestCode(context: Context, id: String): Int {
    val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
    val existing = prefs.getInt("code.$id", 0)
    if (existing != 0) {
        return existing
    }
    val next = prefs.getInt("nextCode", 1000)
    prefs.edit().putInt("code.$id", next).putInt("nextCode", next + 1).apply()
    return next
}

private fun alarmIntent(context: Context, id: String, code: Int, slot: Long): PendingIntent {
    val intent = Intent(context, ReminderAlarmReceiver::class.java)
        .setAction(ACTION)
        .putExtra("reminderId", id)
        .putExtra("slot", slot)
    return PendingIntent.getBroadcast(context, code, intent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
}
