package com.yonababy.app.feature.pregnancy.model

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

private val months = listOf(
    "Ocak", "Şubat", "Mart", "Nisan", "Mayıs", "Haziran",
    "Temmuz", "Ağustos", "Eylül", "Ekim", "Kasım", "Aralık",
)

fun homeCopy(profile: PregnancySnapshot?): HomeCopy {
    if (profile == null) {
        return HomeCopy(
            kicker = "Gebelik haftan",
            title = "Tarihini eklediğinde",
            note = "Hafta, gün ve tahmini doğum tarihi burada görünecek.",
        )
    }
    if (profile.status == "born") {
        val named = profile.babyName?.takeIf { it.isNotBlank() }
        return HomeCopy(
            kicker = "Doğum kaydı",
            title = named ?: "Hoş geldin",
            note = profile.birthDate?.let { "Doğum tarihi ${formatIsoDateTr(it)}" } ?: "Hamilelik anıların duruyor.",
        )
    }
    if (profile.week == null || profile.day == null) {
        return HomeCopy(
            kicker = "Gebelik haftan",
            title = "Tarih aralığın dışında",
            note = profile.message ?: "Bu tarih devam eden gebelik aralığının dışında.",
        )
    }
    return HomeCopy(
        kicker = "Gebelik haftan",
        title = "${profile.week}. hafta, ${profile.day}. gün",
        note = "Tahmini doğum ${formatIsoDateTr(profile.dueDate)}",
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
    val other = if (size.measurementType == "crown_rump") "Baş-topuk uzunluğu" else "Baş-popo uzunluğu"
    val comparison = "Bebeğin bu hafta ${size.comparisonName} büyüklüğünde."
    val fallback = "Görsel yok. Benzetme metinle gösterilir: ${size.comparisonName}"
    val length = "Yaklaşık boy: ${formatAmount(size.lengthCm)} cm"
    val measurementLine = "Ölçüm türü: $measurement. $other değildir."
    val weight = size.weightGrams?.let { "Yaklaşık ağırlık: ${formatAmount(it)} g" }
    val disclaimer = "Değerler ortalama ve temsilidir. Benzetme tıbbi ölçüm veya gelişim değerlendirmesi değildir."
    val source = "Kaynak: ${size.sourceName}"
    val label = listOfNotNull(
        "Bebeğin boyutu",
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
        lengthAmount = "${formatAmount(size.lengthCm)} cm",
        weightAmount = size.weightGrams?.let { "${formatAmount(it)} gr" },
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
    return "Bu hafta genel bir bilgilendirmedir. Kişisel bir tahmin değildir."
}

fun failureNote(failure: WeekFailure, hasCache: Boolean): String = when (failure) {
    WeekFailure.Offline -> if (hasCache) {
        "Bağlantı yok. Son kaydedilen not gösteriliyor."
    } else {
        "Bağlantı yok. Bu haftanın notu için bağlantı gerekir."
    }
    WeekFailure.Error -> if (hasCache) {
        "Gelişim notu alınamadı. Son kaydedilen not gösteriliyor."
    } else {
        "Gelişim notu alınamadı."
    }
}

fun noteCopy(content: WeekContent?, failure: WeekFailure?): String {
    if (failure == WeekFailure.Offline) {
        return "Bağlantı yok. Bu haftanın notu için bağlantı gerekir."
    }
    if (failure == WeekFailure.Error) {
        return "Gelişim notu alınamadı."
    }
    if (content == null) {
        return "Bu hafta için yayımlanmış bir gelişim notu yok. Kaynağı olmayan metin gösterilmez."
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
    "crown_heel" -> "Baş-topuk"
    else -> "Baş-popo"
}

private fun measurementLabel(type: String): String? = when (type) {
    "crown_rump" -> "baş-popo uzunluğu"
    "crown_heel" -> "baş-topuk uzunluğu"
    else -> null
}

private fun formatAmount(value: Double): String {
    val text = java.math.BigDecimal.valueOf(value).stripTrailingZeros().toPlainString()
    return text.replace('.', ',')
}
