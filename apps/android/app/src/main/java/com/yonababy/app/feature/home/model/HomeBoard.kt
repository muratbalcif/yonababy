package com.yonababy.app.feature.home.model

import com.yonababy.core.watchface.localization.localized

import com.yonababy.app.feature.daily.model.DailyItem
import com.yonababy.app.feature.journal.model.JournalEntry
import com.yonababy.app.feature.pregnancy.model.approachingBirth
import com.yonababy.app.feature.reminder.model.ReminderPlan
import com.yonababy.app.feature.reminder.model.ReminderSlot
import com.yonababy.app.feature.reminder.model.nextReminderSlot
import com.yonababy.app.feature.spirit.model.SpiritItem
import com.yonababy.app.feature.spirit.model.SpiritJourney
import com.yonababy.app.feature.spirit.model.birthVerse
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

private val homeCards = setOf("pregnancy", "development", "spirit", "journal", "birth", "name")

fun homeShowsCard(id: String): Boolean = id in homeCards

fun homeGreeting(hour: Int): String = when (hour) {
    in 5..11 -> localized("loc_homeboard_gunaydin")
    in 12..17 -> localized("loc_homeboard_iyi_gunler")
    in 18..21 -> localized("loc_homeboard_iyi_aksamlar")
    else -> localized("loc_homeboard_iyi_geceler")
}

fun homeHello(greeting: String, name: String?): String {
    val clean = name?.trim().orEmpty()
    if (clean.isEmpty() || clean == "Misafir") {
        return greeting
    }
    return "$greeting, $clean"
}

data class HomeWeekSpan(val progress: Float, val passed: Int, val left: Int)

fun homeWeekSpan(week: Int): HomeWeekSpan {
    val passed = week.coerceAtLeast(0).coerceAtMost(40)
    val left = (40 - week).coerceAtLeast(0)
    return HomeWeekSpan(passed / 40f, passed, left)
}

/** Dört kart yan yana okunmuyorsa (dar ekran veya büyük yazı) ikili ızgaraya iner. */
fun homeActionColumns(widthDp: Float, fontScale: Float, count: Int): Int {
    val wanted = count.coerceIn(1, 4)
    return if (widthDp / fontScale / wanted >= 76f) wanted else minOf(2, wanted)
}

fun homeUnreadBadge(count: Int): String? = when {
    count <= 0 -> null
    count >= 10 -> "9+"
    else -> count.toString()
}

fun homeWeekLine(week: Int?, day: Int?): String? {
    if (week == null || day == null) {
        return null
    }
    if (day == 0) {
        return localized("loc_screenchrome_hafta", week)
    }
    return localized("loc_homeboard_hafta_gun", week, day)
}

fun homeDevelopmentFailed(note: String?): Boolean {
    val text = note.orEmpty()
    return text.startsWith("Bağlantı") || text.contains("alınamadı")
}

fun homeJournalLine(entry: JournalEntry?): String? {
    if (entry == null) {
        return null
    }
    val text = entry.preview.trim().ifBlank { entry.body.trim() }
    if (text.isEmpty()) {
        return null
    }
    return text
}

fun homeSpiritPick(journey: SpiritJourney?): SpiritItem? {
    return journey?.prayer
        ?: birthVerse(journey)
        ?: journey?.dhikr
        ?: journey?.intention
        ?: journey?.reflection
}

fun homeSpiritKind(item: SpiritItem): String = when {
    item.type == "ayet" || item.quranVerse != null -> localized("verse")
    item.type == "dua" -> localized("loc_homeboard_bir_dua")
    item.type == "zikir" -> localized("loc_homeboard_bir_zikir")
    else -> localized("loc_homeboard_bugunun_duragin")
}

fun homeSpiritArabic(item: SpiritItem): String {
    val stored = item.quranVerse?.arabicText?.trim().orEmpty()
    if (stored.isNotEmpty()) {
        return stored
    }
    return item.arabicText.trim()
}

fun homeSpiritPreview(item: SpiritItem): String {
    if (item.type == "dua") {
        val meaning = item.body.trim()
        if (meaning.isNotEmpty()) {
            return meaning
        }
    }
    val meal = item.quranVerse?.translationText?.trim().orEmpty()
    if (meal.isNotEmpty()) {
        return meal
    }
    val summary = item.summary.trim()
    if (summary.isNotEmpty()) {
        return summary
    }
    return item.body.trim()
}

fun homeKindness(readings: List<DailyItem>, featuredId: String?): DailyItem? {
    return readings.firstOrNull { item ->
        item.id != featuredId && (item.summary.isNotBlank() || item.body.isNotBlank())
    }
}

fun showBirthOnHome(spiritOn: Boolean, trimester: Int?, hasContent: Boolean): Boolean {
    return spiritOn && approachingBirth(trimester) && hasContent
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
