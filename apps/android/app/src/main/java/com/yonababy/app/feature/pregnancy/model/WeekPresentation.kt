package com.yonababy.app.feature.pregnancy.model

import com.yonababy.core.watchface.localization.localized

fun approachingBirth(trimester: Int?): Boolean = trimester == 3

data class PregnancySnapshot(
    val startDate: String,
    val dueDate: String,
    val week: Int?,
    val day: Int?,
    val message: String?,
    val totalDays: Int? = null,
    val daysRemaining: Int? = null,
    val trimester: Int? = null,
    val babyName: String? = null,
    val status: String = "active",
    val birthDate: String? = null,
)

data class ContentPreferences(
    val growth: Boolean = true,
    val spirit: Boolean = true,
    val care: Boolean = true,
    val journal: Boolean = false,
    val spiritTheme: String? = null,
)

data class HomeCopy(
    val kicker: String,
    val title: String,
    val note: String,
)

data class WeekSizeView(
    val comparisonName: String,
    val lengthCm: Double,
    val measurementType: String,
    val weightGrams: Double?,
    val imageKey: String?,
    val sourceName: String,
)

data class WeekSource(
    val title: String,
    val url: String?,
    val organization: String?,
)

data class WeekContent(
    val title: String,
    val summary: String,
    val babyDevelopment: String,
    val motherChanges: String,
    val notes: String,
    val sources: List<WeekSource>,
)

fun sourcedNote(
    title: String,
    summary: String,
    babyDevelopment: String,
    motherChanges: String,
    notes: String,
    sources: List<WeekSource>,
): WeekContent? {
    val usable = sources.filter { it.title.isNotBlank() }
    if (title.isBlank() || summary.isBlank() || babyDevelopment.isBlank() || motherChanges.isBlank() || usable.isEmpty()) {
        return null
    }
    return WeekContent(
        title.trim(),
        summary.trim(),
        babyDevelopment.trim(),
        motherChanges.trim(),
        notes.trim(),
        usable,
    )
}

data class WeekPayload(
    val week: Int,
    val currentWeek: Int?,
    val timing: String,
    val content: WeekContent?,
    val size: WeekSizeView?,
)

data class SizeCard(
    val comparisonLine: String,
    val fallbackLine: String,
    val lengthLine: String,
    val measurementLine: String,
    val weightLine: String?,
    val disclaimer: String,
    val sourceLine: String,
    val accessibilityLabel: String,
    val comparisonName: String,
    val lengthAmount: String,
    val weightAmount: String?,
    val measurementShort: String,
)

private const val GESTATION_SCALE_DAYS = 280

fun progressPercent(week: Int, day: Int): Int {
    val totalDays = week * 7 + day
    val ratio = when {
        totalDays <= 0 -> 0.0
        totalDays >= GESTATION_SCALE_DAYS -> 1.0
        else -> totalDays.toDouble() / GESTATION_SCALE_DAYS
    }
    return kotlin.math.round(ratio * 100.0).toInt()
}

private val months get() = listOf(
    localized("loc_journal_ocak"), localized("loc_journal_subat"), localized("loc_journal_mart"), localized("loc_journal_nisan"), localized("loc_journal_mayis"), localized("loc_journal_haziran"),
    localized("loc_journal_temmuz"), localized("loc_journal_agustos"), localized("loc_journal_eylul"), localized("loc_journal_ekim"), localized("loc_journal_kasim"), localized("loc_journal_aralik"),
)

fun homeCopy(profile: PregnancySnapshot?): HomeCopy {
    if (profile == null) {
        return HomeCopy(
            kicker = localized("loc_weekpresentation_gebelik_haftan"),
            title = localized("loc_weekpresentation_tarihini_eklediginde"),
            note = localized("loc_weekpresentation_hafta_gun_ve_tahmini_dogum_tarihi_burada_gorunecek"),
        )
    }
    if (profile.status == "born") {
        val named = profile.babyName?.takeIf { it.isNotBlank() }
        return HomeCopy(
            kicker = localized("loc_weekpresentation_dogum_kaydi"),
            title = named ?: localized("welcome"),
            note = profile.birthDate?.let { localized("loc_birthscreens_dogum_tarihi", formatIsoDateTr(it)) } ?: localized("loc_pregnancysessionviewmodel_hamilelik_anilarin_duruyor"),
        )
    }
    if (profile.week == null || profile.day == null) {
        return HomeCopy(
            kicker = localized("loc_weekpresentation_gebelik_haftan"),
            title = localized("loc_weekpresentation_tarih_araligin_disinda"),
            note = profile.message ?: localized("loc_weekpresentation_bu_tarih_devam_eden_gebelik_araliginin_disinda"),
        )
    }
    return HomeCopy(
        kicker = localized("loc_weekpresentation_gebelik_haftan"),
        title = localized("loc_pregnancysessionviewmodel_hafta_gun", profile.week, profile.day),
        note = localized("loc_homesections_tahmini_dogum", formatIsoDateTr(profile.dueDate)),
    )
}

fun formatIsoDateTr(iso: String): String {
    val parts = iso.split("-")
    if (parts.size != 3) {
        return iso
    }
    val year = parts[0].toIntOrNull() ?: return iso
    val month = parts[1].toIntOrNull() ?: return iso
    val day = parts[2].toIntOrNull() ?: return iso
    if (month !in 1..12 || day !in 1..31) {
        return iso
    }
    return "$day ${months[month - 1]} $year"
}

fun formatDueCompact(iso: String, todayYear: Int): String {
    val full = formatIsoDateTr(iso)
    val parts = iso.split("-")
    if (parts.size != 3) return full
    val year = parts[0].toIntOrNull() ?: return full
    val month = parts[1].toIntOrNull() ?: return full
    val day = parts[2].toIntOrNull() ?: return full
    if (month !in 1..12 || day !in 1..31 || year != todayYear) return full
    return "$day ${months[month - 1]}"
}

fun rememberedWeek(payloads: Map<Int, WeekPayload>, week: Int, force: Boolean): WeekPayload? {
    if (force) {
        return null
    }
    return payloads[week]
}

fun sizeCard(payload: WeekPayload): SizeCard? {
    val size = payload.size ?: return null
    if (payload.timing == "unknown") {
        return null
    }
    val measurement = measurementLabel(size.measurementType) ?: return null
    val other = if (size.measurementType == "crown_rump") localized("loc_weekpresentation_bas_topuk_uzunlugu") else localized("loc_weekpresentation_bas_popo_uzunlugu")
    val comparison = localized("loc_contenthome_bebegin_bu_hafta_buyuklugunde", size.comparisonName)
    val fallback = localized("loc_weekpresentation_gorsel_yok_benzetme_metinle_gosterilir", size.comparisonName)
    val length = localized("loc_weekpresentation_yaklasik_boy_cm", formatAmount(size.lengthCm))
    val measurementLine = localized("loc_weekpresentation_olcum_turu_degildir", measurement, other)
    val weight = size.weightGrams?.let { localized("loc_weekpresentation_yaklasik_agirlik_g", formatAmount(it)) }
    val disclaimer = localized("loc_weekpresentation_degerler_ortalama_ve_temsilidir_benzetme_tibbi_olcum_veya_gelisim")
    val source = "Kaynak: ${size.sourceName}"
    val label = listOfNotNull(
        localized("loc_weekpresentation_bebegin_boyutu"),
        comparison,
        fallback,
        length,
        measurementLine,
        weight,
        disclaimer,
        source,
    ).joinToString(" ")
    return SizeCard(
        comparisonLine = comparison,
        fallbackLine = fallback,
        lengthLine = length,
        measurementLine = measurementLine,
        weightLine = weight,
        disclaimer = disclaimer,
        sourceLine = source,
        accessibilityLabel = label,
        comparisonName = size.comparisonName,
        lengthAmount = localized("loc_weekpresentation_cm", formatAmount(size.lengthCm)),
        weightAmount = size.weightGrams?.let { localized("loc_weekpresentation_gr", formatAmount(it)) },
        measurementShort = measurementShort(size.measurementType),
    )
}

fun weekParagraphs(text: String): List<String> {
    val trimmed = text.trim()
    if (trimmed.isEmpty()) {
        return emptyList()
    }
    return trimmed.split(Regex("\\n\\s*\\n")).map { it.trim() }.filter { it.isNotEmpty() }
}

fun sourceLink(url: String?): String? {
    val clean = url?.trim().orEmpty()
    if (clean.startsWith("https://") || clean.startsWith("http://")) {
        return clean
    }
    return null
}

fun futureNote(timing: String?): String? {
    if (timing != "future") {
        return null
    }
    return localized("loc_weekpresentation_bu_hafta_genel_bir_bilgilendirmedir_kisisel_bir_tahmin_degildir")
}

fun failureNote(failure: WeekFailure, hasCache: Boolean): String = when (failure) {
    WeekFailure.Offline -> if (hasCache) {
        localized("loc_pregnancysessionviewmodel_baglanti_yok_son_kaydedilen_not_gosteriliyor")
    } else {
        localized("loc_pregnancysessionviewmodel_baglanti_yok_bu_haftanin_notu_icin_baglanti_gerekir")
    }
    WeekFailure.Error -> if (hasCache) {
        localized("loc_pregnancysessionviewmodel_gelisim_notu_alinamadi_son_kaydedilen_not_gosteriliyor")
    } else {
        localized("loc_apimodels_gelisim_notu_alinamadi")
    }
}

fun noteCopy(content: WeekContent?, failure: WeekFailure?): String {
    if (failure == WeekFailure.Offline) {
        return localized("loc_pregnancysessionviewmodel_baglanti_yok_bu_haftanin_notu_icin_baglanti_gerekir")
    }
    if (failure == WeekFailure.Error) {
        return localized("loc_apimodels_gelisim_notu_alinamadi")
    }
    if (content == null) {
        return localized("loc_pregnancysessionviewmodel_bu_hafta_icin_yayimlanmis_bir_gelisim_notu_yok_kaynagi_olmayan_me")
    }
    return content.summary
}

enum class WeekFailure { Offline, Error }

fun optionalWeightGrams(unit: String?, value: Double): Double? {
    if (unit != "g" || value.isNaN() || value <= 0.0) {
        return null
    }
    return value
}

private fun measurementShort(type: String): String = when (type) {
    "crown_heel" -> localized("loc_weekpresentation_bas_topuk")
    else -> localized("loc_weekpresentation_bas_popo")
}

private fun measurementLabel(type: String): String? = when (type) {
    "crown_rump" -> localized("loc_weekpresentation_bas_popo_uzunlugu_2")
    "crown_heel" -> localized("loc_weekpresentation_bas_topuk_uzunlugu_2")
    else -> null
}

private fun formatAmount(value: Double): String {
    val text = java.math.BigDecimal.valueOf(value).stripTrailingZeros().toPlainString()
    return text.replace('.', ',')
}
