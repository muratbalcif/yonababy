package com.yonababy.app.feature.journal.model

import com.yonababy.core.watchface.localization.localized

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
    return if (name.isEmpty()) localized("loc_journal_bebegime_mektup") else localized("loc_journal_icin_bir_mektup_yaz", name)
}

fun journalTypeLabel(type: String): String = when (type) {
    "note" -> localized("loc_journal_gunlugum")
    "moment" -> localized("loc_journal_ozel_an")
    "letter" -> localized("loc_journal_bebegime_mektup")
    "future" -> localized("loc_journal_gelecege_not")
    "thought" -> localized("loc_journal_kisisel_dusunce")
    "feeling" -> localized("loc_journal_duygu")
    else -> localized("journal_memory")
}

fun journalMoodLabel(mood: String?): String? = when (mood) {
    "happy" -> localized("loc_journal_mutlu")
    "peaceful" -> localized("loc_journal_huzurlu")
    "emotional" -> localized("loc_journal_duygusal")
    "anxious" -> localized("loc_journal_endiseli")
    "tired" -> localized("loc_journal_yorgun")
    "excited" -> localized("loc_journal_heyecanli")
    "grateful" -> localized("loc_journal_sukur_dolu")
    "overwhelmed" -> localized("loc_journal_bunalmis")
    "huzur" -> localized("loc_journal_huzur")
    "sevinç" -> localized("loc_journal_sevinc")
    "merak" -> localized("loc_journal_merak")
    "özlem" -> localized("loc_journal_ozlem")
    "minnet" -> localized("loc_journal_minnet")
    "sakin" -> localized("loc_journal_sakin")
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
        return localized("loc_journal_bebegime_mektup_2")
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
        return localized("loc_journal_hafta", week)
    }
    return localized("loc_journal_hafta_gun", week, day)
}

fun journalMetaLine(entry: JournalEntry): String =
    listOfNotNull(journalListDate(entry.entryDate), journalWeekLabel(entry.pregnancyWeek, entry.pregnancyDay, true)).joinToString(" · ")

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
    return localized("loc_journal_bir_sorun_olustu_lutfen_tekrar_deneyin")
}

private val journalMonths get() = listOf(
    localized("loc_journal_ocak"), localized("loc_journal_subat"), localized("loc_journal_mart"), localized("loc_journal_nisan"), localized("loc_journal_mayis"), localized("loc_journal_haziran"),
    localized("loc_journal_temmuz"), localized("loc_journal_agustos"), localized("loc_journal_eylul"), localized("loc_journal_ekim"), localized("loc_journal_kasim"), localized("loc_journal_aralik"),
)

val journalTypes = listOf("note", "letter", "feeling")
val journalFeelings = listOf("happy", "peaceful", "emotional", "anxious", "tired", "excited", "grateful", "overwhelmed")
val journalMoods = journalFeelings
val journalSuggestions get() = listOf(localized("loc_journal_ilk_ultrason"), localized("loc_journal_ilk_kalp_atisi"), localized("loc_journal_ilk_hareket"), localized("loc_journal_ozel_gun"), localized("loc_journal_doktor_ziyareti"))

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
