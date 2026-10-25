package com.yonababy.app.feature.dhikr.model

import com.yonababy.core.watchface.localization.localized

import com.google.gson.Gson
import com.yonababy.core.watchface.DhikrClock
import com.yonababy.core.watchface.DhikrClockRules
import java.time.DayOfWeek
import java.time.LocalDate

val dhikrNames = listOf(
    "Subhanallah",
    "Elhamdulillah",
    "Allahu Ekber",
    "La ilahe illallah",
    "Salavat",
    "Estağfirullah",
)

val dhikrTargets = listOf(33, 99, 100, 1000)

data class DhikrSession(
    val name: String,
    val count: Int,
    val target: Int,
    val hapticEnabled: Boolean,
    val startedAt: Long,
    val completed: Boolean,
    val dhikrId: String? = null,
)

data class DhikrRecord(
    val id: String,
    val dhikrName: String,
    val target: Int,
    val count: Int,
    val completed: Boolean,
    val startedAt: Long,
    val completedAt: Long?,
    val dhikrId: String? = null,
)

data class DhikrSaved(
    val session: DhikrSession,
    val days: Map<String, Int>,
    val history: List<DhikrRecord>,
    val customs: List<CustomDhikr> = emptyList(),
    val phoneSlot: Int = -1,
    val watchSlot: Int = 0,
)

data class DhikrBar(val label: String, val total: Int)

fun freshDhikr(now: Long): DhikrSaved {
    return DhikrSaved(blankSession(now), emptyMap(), emptyList())
}

fun phoneTaps(saved: DhikrSaved): Int {
    if (saved.phoneSlot >= 0) return saved.phoneSlot
    return (saved.session.count - saved.watchSlot).coerceAtLeast(0)
}

fun tickDhikr(saved: DhikrSaved, day: String, now: Long): DhikrSaved {
    val session = saved.session
    if (session.completed || session.count >= session.target) {
        return saved
    }
    val phone = phoneTaps(saved) + 1
    val count = (phone + saved.watchSlot).coerceAtMost(session.target)
    val done = count >= session.target
    val next = session.copy(count = count, completed = done)
    val days = saved.days.toMutableMap()
    days[day] = (days[day] ?: 0) + 1
    val history = if (done) archive(saved.history, next, true, now) else saved.history
    return saved.copy(session = next, days = days, history = history, phoneSlot = phone)
}

fun resetDhikr(saved: DhikrSaved, now: Long): DhikrSaved {
    val session = saved.session
    val history = if (session.count > 0 && !session.completed) {
        archive(saved.history, session, false, now)
    } else {
        saved.history
    }
    return saved.copy(
        session = session.copy(count = 0, completed = false, startedAt = now),
        history = history,
        phoneSlot = 0,
        watchSlot = 0,
    )
}

fun chooseDhikr(
    saved: DhikrSaved,
    name: String,
    now: Long,
    target: Int = saved.session.target,
    dhikrId: String? = null,
): DhikrSaved {
    val clean = acceptedName(name) ?: return saved
    val session = saved.session
    if (clean == session.name) {
        return saved
    }
    val nextTarget = if (target in dhikrTargets) target else session.target
    val history = if (session.count > 0 && !session.completed) {
        archive(saved.history, session, false, now)
    } else {
        saved.history
    }
    return saved.copy(
        session = session.copy(
            name = clean,
            count = 0,
            target = nextTarget,
            completed = false,
            startedAt = now,
            dhikrId = dhikrId,
        ),
        history = history,
        phoneSlot = 0,
        watchSlot = 0,
    )
}

fun retargetDhikr(saved: DhikrSaved, target: Int): DhikrSaved {
    if (target !in dhikrTargets) {
        return saved
    }
    val session = saved.session
    return saved.copy(session = session.copy(target = target, completed = session.count >= target))
}

fun againDhikr(saved: DhikrSaved, now: Long): DhikrSaved {
    val session = saved.session
    val custom = saved.customs.firstOrNull { it.id == session.dhikrId }
    val target = custom?.defaultTarget?.takeIf { it in dhikrTargets } ?: session.target
    val name = custom?.name ?: session.name
    return saved.copy(
        session = session.copy(count = 0, completed = false, startedAt = now, target = target, name = name),
        phoneSlot = 0,
        watchSlot = 0,
    )
}

fun hapticDhikr(saved: DhikrSaved, enabled: Boolean): DhikrSaved {
    return saved.copy(session = saved.session.copy(hapticEnabled = enabled))
}

fun todayTotal(saved: DhikrSaved, day: String): Int = saved.days[day] ?: 0

fun exportDhikrClock(userId: String, saved: DhikrSaved, now: Long): DhikrClock {
    val slots = buildMap {
        val phone = phoneTaps(saved)
        if (phone > 0) put(DhikrClockRules.PHONE, phone)
        if (saved.watchSlot > 0) put(DhikrClockRules.WATCH, saved.watchSlot)
    }
    return DhikrClock(
        userId = userId,
        sessionId = saved.session.startedAt.toString(),
        name = saved.session.name,
        target = saved.session.target,
        haptic = saved.session.hapticEnabled,
        slots = slots,
        updatedAt = maxOf(now, saved.session.startedAt),
    )
}

fun absorbWatchDhikr(saved: DhikrSaved, remote: DhikrClock, day: String, now: Long): DhikrSaved {
    if (remote.userId.isBlank()) return saved
    val localId = saved.session.startedAt.toString()
    if (remote.sessionId != localId) {
        if (remote.updatedAt <= saved.session.startedAt) return saved
        val phone = remote.slots[DhikrClockRules.PHONE] ?: 0
        val watch = remote.slots[DhikrClockRules.WATCH] ?: 0
        val target = if (remote.target in dhikrTargets) remote.target else saved.session.target
        val count = (phone + watch).coerceAtMost(target)
        val history = if (saved.session.count > 0 && !saved.session.completed) {
            archive(saved.history, saved.session, false, now)
        } else {
            saved.history
        }
        return saved.copy(
            session = saved.session.copy(
                name = acceptedName(remote.name) ?: saved.session.name,
                count = count,
                target = target,
                hapticEnabled = remote.haptic,
                completed = count >= target,
                startedAt = remote.updatedAt,
            ),
            history = history,
            phoneSlot = phone,
            watchSlot = watch,
        )
    }
    val phone = maxOf(phoneTaps(saved), remote.slots[DhikrClockRules.PHONE] ?: 0)
    val watch = maxOf(saved.watchSlot, remote.slots[DhikrClockRules.WATCH] ?: 0)
    val added = (phone - phoneTaps(saved)) + (watch - saved.watchSlot)
    val count = (phone + watch).coerceAtMost(saved.session.target)
    val days = saved.days.toMutableMap()
    if (added > 0) days[day] = (days[day] ?: 0) + added
    val next = saved.session.copy(count = count, completed = count >= saved.session.target)
    val history = if (!saved.session.completed && next.completed) {
        archive(saved.history, next, true, now)
    } else {
        saved.history
    }
    return saved.copy(session = next, days = days, history = history, phoneSlot = phone, watchSlot = watch)
}

fun weekBars(days: Map<String, Int>, today: LocalDate): List<DhikrBar> {
    return (6 downTo 0).map { offset ->
        val date = today.minusDays(offset.toLong())
        DhikrBar(dayLabel(date.dayOfWeek), days[date.toString()] ?: 0)
    }
}

fun encodeDhikr(saved: DhikrSaved): String {
    val session = saved.session
    return dhikrGson.toJson(
        mapOf(
            "name" to session.name,
            "count" to session.count,
            "target" to session.target,
            "haptic" to session.hapticEnabled,
            "dhikrId" to session.dhikrId,
            "startedAt" to session.startedAt,
            "completed" to session.completed,
            "customs" to saved.customs,
            "days" to saved.days,
            "history" to saved.history,
            "phoneSlot" to saved.phoneSlot,
            "watchSlot" to saved.watchSlot,
        ),
    )
}

fun decodeDhikr(raw: String?, now: Long): DhikrSaved {
    if (raw.isNullOrBlank()) {
        return freshDhikr(now)
    }
    val parsed = try {
        dhikrGson.fromJson(raw, DhikrWire::class.java)
    } catch (_: Exception) {
        null
    } ?: return freshDhikr(now)
    return normalize(parsed, now)
}

private fun blankSession(now: Long) = DhikrSession("Subhanallah", 0, 33, true, now, false)

internal fun acceptedName(name: String): String? {
    val clean = cleanDhikrName(name)
    if (clean.isEmpty() || clean.length > 60) {
        return null
    }
    return clean
}

private fun archive(history: List<DhikrRecord>, session: DhikrSession, completed: Boolean, at: Long): List<DhikrRecord> {
    if (session.count <= 0) {
        return history
    }
    if (history.any { it.startedAt == session.startedAt && it.dhikrName == session.name }) {
        return history
    }
    val record = DhikrRecord(
        id = "${session.startedAt}:${session.name}:${session.count}",
        dhikrName = session.name,
        target = session.target,
        count = session.count,
        completed = completed,
        startedAt = session.startedAt,
        completedAt = if (completed) at else null,
        dhikrId = session.dhikrId,
    )
    return (history + record).takeLast(40)
}

private fun normalize(saved: DhikrWire, now: Long): DhikrSaved {
    val target = if (saved.target in dhikrTargets) saved.target else 33
    val name = acceptedName(saved.name.orEmpty()) ?: "Subhanallah"
    val count = saved.count.coerceIn(0, target)
    val customs = readCustoms(saved)
    val days = saved.days.orEmpty().filter { (day, total) -> day.length == 10 && total > 0 }
    val history = saved.history.orEmpty().mapNotNull { record ->
        val recordName = acceptedName(record.dhikrName.orEmpty()) ?: return@mapNotNull null
        val recordTarget = if (record.target in dhikrTargets) record.target else 33
        DhikrRecord(
            id = record.id?.takeIf { it.isNotBlank() } ?: "${record.startedAt}:$recordName",
            dhikrName = recordName,
            target = recordTarget,
            count = record.count.coerceAtLeast(0),
            completed = record.completed,
            startedAt = record.startedAt,
            completedAt = record.completedAt,
            dhikrId = record.dhikrId?.takeIf { it.isNotBlank() },
        )
    }.takeLast(40)
    return DhikrSaved(
        session = DhikrSession(
            name,
            count,
            target,
            saved.haptic,
            saved.startedAt.takeIf { it > 0 } ?: now,
            count >= target,
            saved.dhikrId?.takeIf { it.isNotBlank() },
        ),
        days = days,
        history = history,
        customs = customs,
        phoneSlot = saved.phoneSlot,
        watchSlot = saved.watchSlot.coerceAtLeast(0),
    )
}

private class DhikrWire {
    var name: String? = null
    var count: Int = 0
    var target: Int = 33
    var haptic: Boolean = true
    var dhikrId: String? = null
    var custom: List<String>? = null
    var customs: List<CustomWire>? = null
    var startedAt: Long = 0
    var completed: Boolean = false
    var days: Map<String, Int>? = null
    var history: List<RecordWire>? = null
    var phoneSlot: Int = -1
    var watchSlot: Int = 0
}

private class RecordWire {
    var id: String? = null
    var dhikrName: String? = null
    var target: Int = 33
    var count: Int = 0
    var completed: Boolean = false
    var startedAt: Long = 0
    var completedAt: Long? = null
    var dhikrId: String? = null
}

internal class CustomWire {
    var id: String? = null
    var name: String? = null
    var defaultTarget: Int = 33
    var createdAt: Long = 0
    var updatedAt: Long = 0
}

private fun readCustoms(saved: DhikrWire): List<CustomDhikr> {
    val objects = saved.customs?.mapIndexedNotNull { index, wire ->
        customFromParts(wire.id, wire.name, wire.defaultTarget, wire.createdAt, wire.updatedAt, index)
    }
    val raw = if (objects != null) {
        objects
    } else {
        saved.custom.orEmpty().mapIndexedNotNull { index, raw ->
            customFromParts(null, raw, 33, index.toLong(), index.toLong(), index)
        }
    }
    return raw.distinctBy { dhikrNameKey(it.name) }.sortedByDescending { it.createdAt }.take(40)
}

private fun dayLabel(day: DayOfWeek): String = when (day) {
    DayOfWeek.MONDAY -> localized("loc_dhikrpolicy_pzt")
    DayOfWeek.TUESDAY -> localized("loc_dhikrpolicy_sal")
    DayOfWeek.WEDNESDAY -> localized("loc_dhikrpolicy_car")
    DayOfWeek.THURSDAY -> localized("loc_dhikrpolicy_per")
    DayOfWeek.FRIDAY -> localized("loc_dhikrpolicy_cum")
    DayOfWeek.SATURDAY -> localized("loc_dhikrpolicy_cmt")
    DayOfWeek.SUNDAY -> localized("loc_dhikrpolicy_paz")
}

private val dhikrGson = Gson()
