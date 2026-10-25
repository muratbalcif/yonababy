package com.yonababy.core.watchface

import com.yonababy.core.watchface.localization.localized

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
    val pregnancyStatus: String = "",
    val intention: String = "",
    val prayer: String = "",
    val verse: String = "",
    val thought: String = "",
    val spiritDay: String = "",
    val length: String = "",
    val weight: String = "",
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
        days > 0 -> localized("loc_watchface_doguma_gun_kaldi", days)
        days == 0 -> localized("loc_watchface_tahmini_dogum_gunu")
        else -> localized("loc_watchface_tahmini_dogum_tarihi_gecti")
    }

    fun receive(current: WatchFace?, envelope: WatchEnvelope): WatchDisk {
        if (envelope.clear || (envelope.userId.isEmpty() && envelope.face == null && !envelope.failed)) {
            return WatchDisk(null, false)
        }
        if (envelope.failed) {
            return WatchDisk(current, true)
        }
        val face = envelope.face
        if (face == null || face.userId.isEmpty()) {
            return WatchDisk(null, false)
        }
        return WatchDisk(face, false)
    }

    fun sameStory(left: WatchFace, right: WatchFace): Boolean {
        return left.copy(syncedAt = "", syncedLabel = "") == right.copy(syncedAt = "", syncedLabel = "")
    }

    fun progress(week: Int, day: Int): Float {
        val total = week * 7 + day
        if (total <= 0) return 0f
        if (total >= GESTATION_DAYS) return 1f
        return total.toFloat() / GESTATION_DAYS
    }
}

private const val GESTATION_DAYS = 280

enum class WatchSummaryKind { Empty, NeedsDate, Born, Pregnant }

data class WatchSummary(
    val kind: WatchSummaryKind,
    val weekTitle: String?,
    val detail: String?,
    val progress: Float,
    val progressPercent: Int,
    val remaining: String?,
    val development: String,
    val syncedLabel: String,
    val weekNumber: String?,
    val daysRemaining: Int?,
    val mark: String? = null,
    val length: String? = null,
    val weight: String? = null,
)

fun watchSummary(face: WatchFace?): WatchSummary {
    if (face == null) {
        return WatchSummary(WatchSummaryKind.Empty, null, null, 0f, 0, null, "", "", null, null)
    }
    if (face.pregnancyStatus == "born") {
        return WatchSummary(
            WatchSummaryKind.Born,
            null,
            null,
            0f,
            0,
            null,
            localized("loc_watchface_hamilelik_anilarin_duruyor"),
            face.syncedLabel,
            null,
            null,
        )
    }
    val week = face.week
    val day = face.day
    if (week == null || day == null) {
        return WatchSummary(WatchSummaryKind.NeedsDate, null, null, 0f, 0, null, "", face.syncedLabel, null, null)
    }
    val progress = WatchFaceRules.progress(week, day)
    val percent = kotlin.math.round(progress * 100f).toInt()
    val development = if (face.developmentMissing || face.development.isBlank()) {
        localized("loc_watchface_bu_haftaya_ait_gelisim_bilgisi_su_anda_bulunmuyor")
    } else {
        face.development
    }
    return WatchSummary(
        WatchSummaryKind.Pregnant,
        localized("loc_watchface_hafta", week),
        localized("loc_watchface_hafta_gun", week, day),
        progress,
        percent,
        WatchFaceRules.remainingLine(face.daysRemaining),
        development,
        face.syncedLabel,
        week.toString(),
        face.daysRemaining,
        localized("loc_watchface_", week, day),
        face.length.ifBlank { null },
        face.weight.ifBlank { null },
    )
}

private val months get() = listOf(localized("loc_watchface_oca"), localized("loc_watchface_sub"), localized("loc_watchface_mar"), localized("loc_watchface_nis"), localized("loc_watchface_may"), localized("loc_watchface_haz"), localized("loc_watchface_tem"), localized("loc_watchface_agu"), localized("loc_watchface_eyl"), localized("loc_watchface_eki"), localized("loc_watchface_kas"), localized("loc_watchface_ara"))

fun watchSyncedLabel(now: Instant = Instant.now()): String {
    val zoned = now.atZone(ZoneId.of("Europe/Istanbul"))
    val month = months[zoned.monthValue - 1]
    val hour = zoned.hour.toString().padStart(2, '0')
    val minute = zoned.minute.toString().padStart(2, '0')
    return localized("loc_watchface_son_guncelleme", zoned.dayOfMonth, month, hour, minute)
}
