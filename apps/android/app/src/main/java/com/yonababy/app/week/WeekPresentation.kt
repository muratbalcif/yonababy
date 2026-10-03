package com.yonababy.app.week

data class PregnancySnapshot(
    val startDate: String,
    val dueDate: String,
    val week: Int?,
    val day: Int?,
    val message: String?,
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

data class WeekContent(
    val title: String,
    val summary: String,
)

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
)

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
    )
}

fun futureNote(timing: String?): String? {
    if (timing != "future") {
        return null
    }
    return "Bu hafta genel bir bilgilendirmedir. Kişisel bir tahmin değildir."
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

private fun measurementLabel(type: String): String? = when (type) {
    "crown_rump" -> "baş-popo uzunluğu"
    "crown_heel" -> "baş-topuk uzunluğu"
    else -> null
}

private fun formatAmount(value: Double): String {
    val text = java.math.BigDecimal.valueOf(value).stripTrailingZeros().toPlainString()
    return text.replace('.', ',')
}
