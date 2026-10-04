package com.yonababy.app.feature.home.model

import com.yonababy.app.feature.reminder.model.ReminderPlan
import com.yonababy.app.feature.reminder.model.ReminderSlot
import com.yonababy.app.feature.reminder.model.nextReminderSlot
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZonedDateTime
import java.time.temporal.ChronoUnit

private val ritualTypes = setOf("water", "walk", "rest", "care", "spirit")
private val visitTypes = setOf("appointment", "checkup", "ultrasound")

data class HomeVisit(
    val plan: ReminderPlan,
    val slot: ReminderSlot,
)

data class HomeBoard(
    val rituals: List<ReminderPlan>,
    val visit: HomeVisit?,
    val tasks: List<HomeVisit>,
)

fun homeGreeting(hour: Int): String = when (hour) {
    in 5..11 -> "Günaydın"
    in 12..17 -> "İyi günler"
    in 18..21 -> "İyi akşamlar"
    else -> "İyi geceler"
}

fun homeMonth(totalDays: Int?): Int? {
    if (totalDays == null || totalDays < 0) {
        return null
    }
    return (totalDays / 30).coerceIn(0, 8) + 1
}

fun daysUntil(today: LocalDate, iso: String): Int? {
    val date = runCatching { LocalDate.parse(iso) }.getOrNull() ?: return null
    return ChronoUnit.DAYS.between(today, date).toInt()
}

fun homeBoard(plans: List<ReminderPlan>, now: ZonedDateTime = ZonedDateTime.now(ZoneId.of("Europe/Istanbul"))): HomeBoard {
    val today = now.toLocalDate()
    val rituals = plans.filter { it.isEnabled && it.type in ritualTypes && occursOn(it, today) }
    val visit = plans
        .filter { it.type in visitTypes }
        .mapNotNull { plan -> nextReminderSlot(plan, now)?.let { HomeVisit(plan, it) } }
        .minByOrNull { it.slot.date + it.slot.time }
    val horizon = today.plusDays(7).toString()
    val tasks = plans.mapNotNull { plan ->
        if (plan.id == visit?.plan?.id || plan.type in ritualTypes || plan.type in visitTypes) {
            return@mapNotNull null
        }
        val slot = nextReminderSlot(plan, now) ?: return@mapNotNull null
        if (slot.date > horizon) {
            return@mapNotNull null
        }
        HomeVisit(plan, slot)
    }.sortedBy { it.slot.date + it.slot.time }.take(4)
    return HomeBoard(rituals, visit, tasks)
}

private fun occursOn(plan: ReminderPlan, today: LocalDate): Boolean {
    if (plan.startDate != null && today.toString() < plan.startDate) {
        return false
    }
    if (plan.endDate != null && today.toString() > plan.endDate) {
        return false
    }
    return when (plan.recurrenceType) {
        "daily" -> true
        "once" -> plan.onceDate == today.toString()
        else -> plan.recurrenceDays.contains(today.dayOfWeek.value)
    }
}
