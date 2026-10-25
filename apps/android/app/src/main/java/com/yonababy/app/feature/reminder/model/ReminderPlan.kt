package com.yonababy.app.feature.reminder.model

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

data class ReminderWrite(
    val title: String,
    val description: String?,
    val type: String,
    val time: String,
    val recurrenceType: String,
    val recurrenceDays: List<Int>,
    val onceDate: String?,
    val endDate: String?,
    val isEnabled: Boolean,
    val localNow: String,
)

fun reminderWrite(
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
): ReminderWrite {
    return ReminderWrite(
        title = title.trim(),
        description = description.trim().ifBlank { null },
        type = type,
        time = time,
        recurrenceType = recurrenceType,
        recurrenceDays = days,
        onceDate = onceDate.ifBlank { null },
        endDate = endDate.ifBlank { null },
        isEnabled = isEnabled,
        localNow = localNow,
    )
}
