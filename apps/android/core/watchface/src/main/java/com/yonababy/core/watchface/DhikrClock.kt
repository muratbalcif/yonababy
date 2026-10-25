package com.yonababy.core.watchface

import org.json.JSONObject
import com.yonababy.core.watchface.localization.localized

data class DhikrClock(
    val userId: String,
    val sessionId: String,
    val name: String,
    val target: Int,
    val haptic: Boolean,
    val slots: Map<String, Int>,
    val updatedAt: Long,
) {
    val count: Int get() = slots.values.sum().coerceAtLeast(0)
    val completed: Boolean get() = target > 0 && count >= target
}

object DhikrClockRules {
    const val PHONE = "phone"
    const val WATCH = "watch"
    val targets = setOf(33, 99, 100, 1000)
    val names = listOf(
        "Subhanallah",
        "Elhamdulillah",
        "Allahu Ekber",
        "La ilahe illallah",
        "Salavat",
        "Estağfirullah",
    )

    fun fresh(userId: String, now: Long): DhikrClock {
        return DhikrClock(userId, now.toString(), names.first(), 33, true, emptyMap(), now)
    }

    fun tick(clock: DhikrClock, device: String, now: Long): DhikrClock {
        if (device.isBlank() || clock.completed) return clock
        val slots = clock.slots.toMutableMap()
        slots[device] = (slots[device] ?: 0) + 1
        return clock.copy(slots = slots, updatedAt = now)
    }

    fun retarget(clock: DhikrClock, target: Int, now: Long): DhikrClock {
        if (target !in targets || target == clock.target) return clock
        return clock.copy(target = target, updatedAt = now)
    }

    fun choose(clock: DhikrClock, name: String, now: Long): DhikrClock {
        val clean = name.trim()
        if (clean.isEmpty() || clean.length > 60 || clean == clock.name) return clock
        return clock.copy(sessionId = now.toString(), name = clean, slots = emptyMap(), updatedAt = now)
    }

    fun reset(clock: DhikrClock, now: Long): DhikrClock {
        return clock.copy(sessionId = now.toString(), slots = emptyMap(), updatedAt = now)
    }

    fun accept(local: DhikrClock?, remote: DhikrClock?): DhikrClock? {
        if (remote == null || remote.userId.isBlank()) return local
        if (local == null || local.userId != remote.userId) return remote
        if (local.sessionId != remote.sessionId) {
            return if (remote.updatedAt > local.updatedAt) remote else local
        }
        val keys = local.slots.keys + remote.slots.keys
        val slots = keys.associateWith { key -> maxOf(local.slots[key] ?: 0, remote.slots[key] ?: 0) }
        val newer = if (remote.updatedAt >= local.updatedAt) remote else local
        return newer.copy(slots = slots, updatedAt = maxOf(local.updatedAt, remote.updatedAt))
    }
}

object DhikrClockCodec {
    fun encodeClear(): String = JSONObject().put("clear", true).toString()

    fun isClear(raw: String?): Boolean {
        if (raw.isNullOrBlank()) return false
        val json = runCatching { JSONObject(raw) }.getOrNull() ?: return false
        return json.optBoolean("clear")
    }

    fun encode(clock: DhikrClock): String {
        val json = JSONObject()
        json.put("userId", clock.userId)
        json.put("sessionId", clock.sessionId)
        json.put("name", clock.name)
        json.put("target", clock.target)
        json.put("haptic", clock.haptic)
        json.put("updatedAt", clock.updatedAt)
        val slots = JSONObject()
        clock.slots.forEach { (key, value) -> slots.put(key, value) }
        json.put("slots", slots)
        return json.toString()
    }

    fun decode(raw: String?): DhikrClock? {
        if (raw.isNullOrBlank()) return null
        val json = runCatching { JSONObject(raw) }.getOrNull() ?: return null
        val userId = json.optString("userId")
        if (userId.isBlank()) return null
        val target = json.optInt("target", 33).let { if (it in DhikrClockRules.targets) it else 33 }
        val name = json.optString("name").trim().ifBlank { DhikrClockRules.names.first() }
        val slotsJson = json.optJSONObject("slots")
        val slots = mutableMapOf<String, Int>()
        slotsJson?.keys()?.forEach { key ->
            val value = slotsJson.optInt(key)
            if (key.isNotBlank() && value > 0) slots[key] = value
        }
        return DhikrClock(
            userId = userId,
            sessionId = json.optString("sessionId").ifBlank { json.optLong("updatedAt").toString() },
            name = name,
            target = target,
            haptic = json.optBoolean("haptic", true),
            slots = slots,
            updatedAt = json.optLong("updatedAt"),
        )
    }
}

/** Canonical names stay stable in saved clocks and phone/watch synchronization. */
fun dhikrDisplayName(name: String): String {
    val key = when (DhikrClockRules.names.indexOf(name)) {
        0 -> "loc_dhikr_name_subhanallah"
        1 -> "loc_dhikr_name_elhamdulillah"
        2 -> "loc_dhikr_name_allahu_ekber"
        3 -> "loc_dhikr_name_la_ilahe_illallah"
        4 -> "loc_dhikr_name_salavat"
        5 -> "loc_dhikr_name_estagfirullah"
        else -> return name
    }
    return localized(key)
}
