package com.yonababy.app.feature.journal.model

import java.time.LocalDate
import java.time.ZoneId

data class JournalEntry(
    val id: String,
    val title: String?,
    val displayTitle: String,
    val body: String,
    val preview: String,
    val entryDate: String,
    val pregnancyWeek: Int?,
    val pregnancyDay: Int?,
    val mood: String?,
    val entryType: String,
    val createdAt: String,
    val updatedAt: String,
)

data class JournalPage(
    val items: List<JournalEntry>,
    val page: Int,
    val hasMore: Boolean,
)

fun istanbulTodayIso(): String = LocalDate.now(ZoneId.of("Europe/Istanbul")).toString()

fun journalDisplayTitle(title: String?, body: String, entryDate: String): String {
    val named = title?.trim().orEmpty()
    if (named.isNotEmpty()) {
        return named
    }
    val line = body.lineSequence().map { it.trim() }.firstOrNull { it.isNotEmpty() }.orEmpty()
    if (line.isNotEmpty()) {
        return line.take(80)
    }
    return entryDate
}

fun journalLetterHeading(babyName: String?): String {
    val name = babyName?.trim().orEmpty()
    return if (name.isEmpty()) "Bebeğime mektup" else "$name için bir mektup yaz"
}

fun journalTypeLabel(type: String): String = when (type) {
    "note" -> "Günlüğüm"
    "moment" -> "Özel an"
    "letter" -> "Bebeğime mektup"
    "future" -> "Geleceğe not"
    "thought" -> "Kişisel düşünce"
    "feeling" -> "Duygu"
    else -> "Anı"
}

fun journalMoodLabel(mood: String?): String? = when (mood) {
    "happy" -> "Mutlu"
    "peaceful" -> "Huzurlu"
    "emotional" -> "Duygusal"
    "anxious" -> "Endişeli"
    "tired" -> "Yorgun"
    "excited" -> "Heyecanlı"
    "grateful" -> "Şükür dolu"
    "overwhelmed" -> "Bunalmış"
    "huzur" -> "Huzur"
    "sevinç" -> "Sevinç"
    "merak" -> "Merak"
    "özlem" -> "Özlem"
    "minnet" -> "Minnet"
    "sakin" -> "Sakin"
    null, "" -> null
    else -> null
}

fun journalFeelingMark(mood: String?): String = when (mood) {
    "happy" -> "😊"
    "peaceful" -> "😌"
    "emotional" -> "🥹"
    "anxious" -> "😟"
    "tired" -> "😴"
    "excited" -> "✨"
    "grateful" -> "🙏"
    "overwhelmed" -> "😮‍💨"
    else -> ""
}

fun journalListBadge(type: String, mood: String?): String {
    if (type == "letter") {
        return "💌 Bebeğime mektup"
    }
    val label = journalMoodLabel(mood)
    if (label != null) {
        val mark = journalFeelingMark(mood)
        return if (mark.isEmpty()) label else "$mark $label"
    }
    return journalTypeLabel(type)
}

fun journalListDate(iso: String): String {
    val labeled = journalDateLabel(iso, true)
    return if (labeled.length > 1 && labeled[0] == '0' && labeled[1].isDigit()) labeled.drop(1) else labeled
}

fun journalDateLabel(iso: String, withYear: Boolean): String {
    val parts = iso.split("-")
    if (parts.size != 3) {
        return iso
    }
    val month = parts[1].toIntOrNull() ?: return iso
    val day = parts[2].toIntOrNull() ?: return iso
    if (month !in 1..12 || day !in 1..31) {
        return iso
    }
    val text = "%02d %s".format(day, journalMonths[month - 1])
    return if (withYear) "$text ${parts[0]}" else text
}

fun journalWeekLabel(week: Int?, day: Int?, includeDay: Boolean): String? {
    if (week == null) {
        return null
    }
    if (!includeDay || day == null) {
        return "$week. Hafta"
    }
    return "$week. Hafta, $day. gün"
}

fun journalComposerTypes(current: String?): List<String> {
    val base = listOf("note", "letter", "feeling")
    if (current.isNullOrBlank() || current in base) {
        return base
    }
    return base + current
}

fun journalFeelingChoices(current: String?): List<String> {
    if (current.isNullOrBlank() || current in journalFeelings) {
        return journalFeelings
    }
    return listOf(current) + journalFeelings
}

fun journalErrorCopy(status: Int?, message: String?): String {
    val text = message?.trim().orEmpty()
    if (status == 400 && text.isNotEmpty() && text.length <= 180 && '\n' !in text) {
        return text
    }
    return "Bir sorun oluştu. Lütfen tekrar deneyin."
}

private val journalMonths = listOf(
    "Ocak", "Şubat", "Mart", "Nisan", "Mayıs", "Haziran",
    "Temmuz", "Ağustos", "Eylül", "Ekim", "Kasım", "Aralık",
)

val journalTypes = listOf("note", "letter", "feeling")
val journalFeelings = listOf("happy", "peaceful", "emotional", "anxious", "tired", "excited", "grateful", "overwhelmed")
val journalMoods = journalFeelings
val journalSuggestions = listOf("İlk ultrason", "İlk kalp atışı", "İlk hareket", "Özel gün", "Doktor ziyareti")

data class JournalWrite(
    val title: String?,
    val body: String,
    val entryDate: String,
    val mood: String?,
    val entryType: String,
)

fun journalWrite(title: String, body: String, entryDate: String, mood: String?, entryType: String): JournalWrite {
    return JournalWrite(
        title = title.trim().ifBlank { null },
        body = body,
        entryDate = entryDate,
        mood = mood?.ifBlank { null },
        entryType = entryType,
    )
}
