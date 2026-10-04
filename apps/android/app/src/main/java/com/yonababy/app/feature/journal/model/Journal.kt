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

fun journalTypeLabel(type: String): String = when (type) {
    "note" -> "Günlük not"
    "moment" -> "Özel an"
    "letter" -> "Bebeğe mektup"
    "future" -> "Geleceğe not"
    "thought" -> "Kişisel düşünce"
    else -> "Anı"
}

fun journalMoodLabel(mood: String?): String? = when (mood) {
    "huzur" -> "Huzur"
    "sevinç" -> "Sevinç"
    "merak" -> "Merak"
    "özlem" -> "Özlem"
    "minnet" -> "Minnet"
    "sakin" -> "Sakin"
    null, "" -> null
    else -> null
}

val journalTypes = listOf("note", "moment", "letter", "future", "thought")
val journalMoods = listOf("huzur", "sevinç", "merak", "özlem", "minnet", "sakin")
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
