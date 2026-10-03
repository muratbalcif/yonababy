package com.yonababy.app.journal

import org.json.JSONObject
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

fun parseJournalPage(body: String): JournalPage {
    val json = JSONObject(body)
    val items = json.optJSONArray("items")
    val parsed = buildList {
        if (items != null) {
            for (index in 0 until items.length()) {
                add(parseJournalEntry(items.getJSONObject(index).toString()))
            }
        }
    }
    return JournalPage(parsed, json.optInt("page", 1), json.optBoolean("hasMore"))
}

fun parseJournalEntry(body: String): JournalEntry {
    val json = JSONObject(body)
    return JournalEntry(
        id = json.getString("id"),
        title = json.optString("title").ifBlank { null },
        displayTitle = json.optString("displayTitle"),
        body = json.optString("body"),
        preview = json.optString("preview"),
        entryDate = json.optString("entryDate"),
        pregnancyWeek = if (json.isNull("pregnancyWeek")) null else json.optInt("pregnancyWeek"),
        mood = json.optString("mood").ifBlank { null },
        entryType = json.optString("entryType", "note"),
        createdAt = json.optString("createdAt"),
        updatedAt = json.optString("updatedAt"),
    )
}

fun journalPayload(title: String, body: String, entryDate: String, mood: String?, entryType: String): String {
    val titleJson = if (title.isBlank()) "null" else JSONObject.quote(title.trim())
    val moodJson = if (mood.isNullOrBlank()) "null" else JSONObject.quote(mood)
    return """{"title":$titleJson,"body":${JSONObject.quote(body)},"entryDate":${JSONObject.quote(entryDate)},"mood":$moodJson,"entryType":${JSONObject.quote(entryType)}}"""
}
