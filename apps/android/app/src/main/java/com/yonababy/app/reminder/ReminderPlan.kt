package com.yonababy.app.reminder

import org.json.JSONArray
import org.json.JSONObject
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZonedDateTime

data class ReminderPlan(
    val id: String,
    val title: String,
    val description: String?,
    val type: String,
    val time: String,
    val recurrenceType: String,
    val recurrenceDays: List<Int>,
    val onceDate: String?,
    val startDate: String?,
    val endDate: String?,
    val isEnabled: Boolean,
)

data class ReminderSlot(val date: String, val time: String)

fun reminderTypeLabel(type: String): String = when (type) {
    "appointment" -> "Doktor randevusu"
    "checkup" -> "Kontrol günü"
    "ultrasound" -> "Ultrason randevusu"
    "journal" -> "Deftere not"
    "moment" -> "Özel bir an"
    "water" -> "Su molası"
    "rest" -> "Dinlenme"
    "walk" -> "Kısa yürüyüş"
    "care" -> "Kişisel bakım"
    "note" -> "Günlük not"
    "spirit" -> "Manevi okuma"
    else -> "Kendi hatırlatmam"
}

fun reminderRecurrenceLabel(plan: ReminderPlan): String = when (plan.recurrenceType) {
    "daily" -> "Her gün ${plan.time}"
    "weekly", "custom" -> "Seçili günler ${plan.time}"
    else -> plan.onceDate?.let { "$it ${plan.time}" } ?: plan.time
}

fun nextReminderSlot(plan: ReminderPlan, now: ZonedDateTime): ReminderSlot? {
    if (!plan.isEnabled) {
        return null
    }
    val clock = runCatching { LocalTime.parse(plan.time) }.getOrNull() ?: return null
    val today = now.toLocalDate()
    if (plan.recurrenceType == "once") {
        val date = plan.onceDate?.let { runCatching { LocalDate.parse(it) }.getOrNull() } ?: return null
        val slot = ZonedDateTime.ofLocal(date.atTime(clock), now.zone, null)
        return if (slot.isAfter(now)) ReminderSlot(date.toString(), plan.time) else null
    }
    for (offset in 0 until 370) {
        val date = today.plusDays(offset.toLong())
        if (plan.startDate != null && date.toString() < plan.startDate) {
            continue
        }
        if (plan.endDate != null && date.toString() > plan.endDate) {
            return null
        }
        val matches = plan.recurrenceType == "daily" || plan.recurrenceDays.contains(date.dayOfWeek.value)
        if (!matches) {
            continue
        }
        val slot = ZonedDateTime.ofLocal(date.atTime(clock), now.zone, null)
        if (slot.isAfter(now)) {
            return ReminderSlot(date.toString(), plan.time)
        }
    }
    return null
}

fun reminderTriggerMillis(slot: ReminderSlot, zone: ZoneId): Long {
    val date = LocalDate.parse(slot.date)
    val time = LocalTime.parse(slot.time)
    return ZonedDateTime.ofLocal(date.atTime(time), zone, null).toInstant().toEpochMilli()
}

fun localNowStamp(now: ZonedDateTime = ZonedDateTime.now()): String {
    val date = now.toLocalDate()
    val time = now.toLocalTime().withSecond(0).withNano(0)
    return "${date}T%02d:%02d".format(time.hour, time.minute)
}

fun parseReminder(json: JSONObject): ReminderPlan {
    val days = json.optJSONArray("recurrenceDays")
    return ReminderPlan(
        id = json.getString("id"),
        title = json.optString("title"),
        description = json.optString("description").ifBlank { null },
        type = json.optString("type", "custom"),
        time = json.optString("time"),
        recurrenceType = json.optString("recurrenceType", "once"),
        recurrenceDays = buildList {
            if (days != null) {
                for (index in 0 until days.length()) add(days.optInt(index))
            }
        },
        onceDate = json.optString("onceDate").ifBlank { null },
        startDate = json.optString("startDate").ifBlank { null },
        endDate = json.optString("endDate").ifBlank { null },
        isEnabled = json.optBoolean("isEnabled", true),
    )
}

fun parseReminderList(body: String): List<ReminderPlan> {
    val items = JSONObject(body).optJSONArray("items") ?: JSONArray()
    return buildList {
        for (index in 0 until items.length()) {
            add(parseReminder(items.getJSONObject(index)))
        }
    }
}

fun reminderPayload(
    title: String,
    description: String,
    type: String,
    time: String,
    recurrenceType: String,
    days: List<Int>,
    onceDate: String,
    endDate: String,
    isEnabled: Boolean,
    localNow: String,
): String {
    val descriptionJson = if (description.isBlank()) "null" else JSONObject.quote(description.trim())
    val onceJson = if (onceDate.isBlank()) "null" else JSONObject.quote(onceDate)
    val endJson = if (endDate.isBlank()) "null" else JSONObject.quote(endDate)
    val dayJson = days.joinToString(prefix = "[", postfix = "]")
    return """{"title":${JSONObject.quote(title.trim())},"description":$descriptionJson,"type":${JSONObject.quote(type)},"time":${JSONObject.quote(time)},"recurrenceType":${JSONObject.quote(recurrenceType)},"recurrenceDays":$dayJson,"onceDate":$onceJson,"endDate":$endJson,"isEnabled":$isEnabled,"localNow":${JSONObject.quote(localNow)}}"""
}
