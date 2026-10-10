package com.yonababy.core.watchface

import java.time.Instant
import java.time.ZoneId

data class WatchFace(
    val userId: String,
    val accountStatus: String,
    val week: Int?,
    val day: Int?,
    val weekLine: String?,
    val dueLine: String?,
    val daysRemaining: Int?,
    val development: String,
    val developmentMissing: Boolean,
    val dailyTitle: String,
    val dailySummary: String,
    val dailyMissing: Boolean,
    val syncedAt: String,
    val syncedLabel: String,
)

data class WatchEnvelope(
    val clear: Boolean = false,
    val failed: Boolean = false,
    val userId: String = "",
    val face: WatchFace? = null,
)

data class WatchDisk(
    val face: WatchFace?,
    val failed: Boolean,
)

object WatchFaceRules {
    const val DEVELOPMENT_LIMIT = 400
    const val DAILY_LIMIT = 160

    fun clip(text: String, limit: Int): String {
        val trimmed = text.trim()
        if (trimmed.length <= limit) return trimmed
        return trimmed.take(limit - 1) + "…"
    }

    fun remainingLine(days: Int?): String? = when {
        days == null -> null
        days > 0 -> "Doğuma $days gün kaldı"
        days == 0 -> "Tahmini doğum günü"
        else -> "Tahmini doğum tarihi geçti"
    }

    fun receive(current: WatchFace?, envelope: WatchEnvelope): WatchDisk {
        if (envelope.clear || (envelope.userId.isEmpty() && envelope.face == null && !envelope.failed)) {
            return WatchDisk(null, false)
        }
        if (envelope.failed) {
            if (current != null && current.userId == envelope.userId && envelope.userId.isNotEmpty()) {
                return WatchDisk(current, true)
            }
            return WatchDisk(null, false)
        }
        val face = envelope.face
        if (face == null || face.userId.isEmpty()) {
            return WatchDisk(null, false)
        }
        return WatchDisk(face, false)
    }
}

private val months = listOf("Oca", "Şub", "Mar", "Nis", "May", "Haz", "Tem", "Ağu", "Eyl", "Eki", "Kas", "Ara")

fun watchSyncedLabel(now: Instant = Instant.now()): String {
    val zoned = now.atZone(ZoneId.of("Europe/Istanbul"))
    val month = months[zoned.monthValue - 1]
    val hour = zoned.hour.toString().padStart(2, '0')
    val minute = zoned.minute.toString().padStart(2, '0')
    return "Son güncelleme ${zoned.dayOfMonth} $month $hour:$minute"
}
