package com.yonababy.app.api

import com.yonababy.app.daily.DailyItem
import com.yonababy.app.daily.DailyNotificationPref
import com.yonababy.app.daily.DailyPage
import com.yonababy.app.daily.DailySource
import com.yonababy.app.daily.dailyItemOrNull
import com.yonababy.app.spirit.SpiritCatalog
import com.yonababy.app.spirit.SpiritItem
import com.yonababy.app.spirit.SpiritSource
import com.yonababy.app.spirit.spiritItemOrNull
import com.yonababy.app.week.PregnancySnapshot
import com.yonababy.app.week.WeekContent
import com.yonababy.app.week.WeekPayload
import com.yonababy.app.week.WeekSizeView
import com.yonababy.app.week.WeekSource
import com.yonababy.app.week.sourcedNote
import com.yonababy.app.week.optionalWeightGrams
import org.json.JSONObject

data class DeletionGlance(
    val status: String,
    val requestedAt: String,
)

data class UserGlance(
    val userId: String,
    val email: String?,
    val displayName: String?,
    val status: String,
    val emailVerified: Boolean?,
    val hasPassword: Boolean,
    val hasGoogle: Boolean,
    val deletion: DeletionGlance?,
)

data class AuthSession(
    val userId: String,
    val displayName: String?,
    val status: String,
    val accessToken: String,
    val refreshToken: String,
)

class ApiException(val status: Int?, message: String) : Exception(message)

fun parseAuth(body: String): AuthSession {
    val json = JSONObject(body)
    val user = json.getJSONObject("user")
    val tokens = json.getJSONObject("tokens")
    val displayName = user.optionalString("displayName")
    return AuthSession(
        userId = user.getString("id"),
        displayName = displayName,
        status = user.getString("status"),
        accessToken = tokens.getString("accessToken"),
        refreshToken = tokens.getString("refreshToken"),
    )
}

fun parseUser(body: String): UserGlance {
    val json = JSONObject(body)
    val deletion = json.optionalObject("deletionRequest")
    return UserGlance(
        userId = json.optString("id"),
        email = json.optionalString("email"),
        displayName = json.optionalString("displayName"),
        status = json.optString("status"),
        emailVerified = json.optionalBoolean("emailVerified"),
        hasPassword = json.optBoolean("hasPassword"),
        hasGoogle = json.optBoolean("hasGoogle"),
        deletion = deletion?.let {
            DeletionGlance(it.optString("status"), it.optString("requestedAt"))
        },
    )
}

fun parsePreferences(body: String): com.yonababy.app.week.ContentPreferences {
    val json = JSONObject(body)
    return com.yonababy.app.week.ContentPreferences(
        growth = json.optBoolean("growth", true),
        spirit = json.optBoolean("spirit", true),
        care = json.optBoolean("care", true),
        journal = json.optBoolean("journal", false),
    )
}

fun parsePregnancy(body: String): PregnancySnapshot {
    val json = JSONObject(body)
    return PregnancySnapshot(
        startDate = json.getString("startDate"),
        dueDate = json.getString("dueDate"),
        week = json.optionalInt("week"),
        day = json.optionalInt("day"),
        message = json.optString("message").ifBlank { null },
        totalDays = json.optionalInt("totalDays"),
        daysRemaining = json.optionalInt("daysRemaining"),
        trimester = json.optionalInt("trimester"),
    )
}

fun parseWeek(body: String, requestedWeek: Int): WeekPayload {
    val json = JSONObject(body)
    val week = json.getInt("week")
    if (week != requestedWeek) {
        throw ApiException(null, "Gelişim notu alınamadı.")
    }
    val contentJson = json.optionalObject("content")
    val content = contentJson?.let { note ->
        val noteWeek = if (note.has("week") && !note.isNull("week")) note.getInt("week") else requestedWeek
        if (noteWeek != requestedWeek) {
            throw ApiException(200, "Gelişim notu alınamadı.")
        }
        sourcedNote(
            title = note.optString("title"),
            summary = note.optString("summary"),
            babyDevelopment = note.optString("babyDevelopment"),
            motherChanges = note.optString("motherChanges"),
            notes = note.optString("notes"),
            sources = note.optionalArray("sources").map { source ->
                WeekSource(
                    title = source.optString("title"),
                    url = source.optionalString("url"),
                    organization = source.optionalString("organization"),
                )
            },
        )
    }
    return WeekPayload(
        week = week,
        currentWeek = json.optionalInt("currentWeek"),
        timing = json.optString("timing").ifBlank { "unknown" },
        content = content,
        size = parseSize(json.optionalObject("size")),
    )
}

fun parseSize(json: JSONObject?): WeekSizeView? {
    if (json == null) {
        return null
    }
    val name = json.optString("comparisonName").trim()
    val length = json.optionalObject("length") ?: return null
    val value = length.optDouble("value", Double.NaN)
    val measurement = length.optString("measurementType")
    if (name.isEmpty() || length.optString("unit") != "cm" || value.isNaN() || value <= 0.0) {
        return null
    }
    if (measurement != "crown_rump" && measurement != "crown_heel") {
        return null
    }
    val source = json.optionalObject("source")
    val sourceName = source?.optString("name")?.trim().orEmpty()
    if (sourceName.isEmpty()) {
        return null
    }
    return WeekSizeView(
        comparisonName = name,
        lengthCm = value,
        measurementType = measurement,
        weightGrams = parseWeight(json.optionalObject("weight")),
        imageKey = json.optionalString("imageKey"),
        sourceName = sourceName,
    )
}

fun parseErrorMessage(body: String, fallback: String): String {
    return try {
        val message = JSONObject(body).opt("message")
        when (message) {
            is String -> message.ifBlank { fallback }
            is org.json.JSONArray -> (0 until message.length()).joinToString(", ") { message.optString(it) }.ifBlank { fallback }
            else -> fallback
        }
    } catch (_: Exception) {
        fallback
    }
}

fun parseDailyPage(body: String): DailyPage {
    val json = JSONObject(body)
    return DailyPage(json.optString("date"), json.optionalObject("item")?.let { parseDailyItem(it) })
}

fun parseDailyCategories(body: String): Map<String, Boolean> {
    val json = JSONObject(body).optJSONObject("categories") ?: return emptyMap()
    val categories = linkedMapOf<String, Boolean>()
    val keys = json.keys()
    while (keys.hasNext()) {
        val key = keys.next()
        categories[key] = json.optBoolean(key, true)
    }
    return categories
}

fun parseDailyNotification(body: String): DailyNotificationPref {
    val json = JSONObject(body)
    return DailyNotificationPref(json.optBoolean("enabled"), json.optionalString("time"))
}

fun parseDailyDetail(body: String): DailyItem? = parseDailyItem(JSONObject(body))

private fun parseDailyItem(json: JSONObject): DailyItem? = dailyItemOrNull(
    json.optString("id"),
    json.optString("title"),
    json.optString("summary"),
    json.optString("body"),
    json.optString("category"),
    json.optString("date"),
    json.optionalArray("sources").map { source ->
        DailySource(source.optString("title"), source.optionalString("url"), source.optionalString("organization"))
    },
)

fun parseSpiritCatalog(body: String): SpiritCatalog {
    val json = JSONObject(body)
    val items = json.optionalArray("items").mapNotNull { parseSpiritItem(it) }
    return SpiritCatalog(items, json.optionalObject("daily")?.let { parseSpiritItem(it) })
}

fun parseSpiritItems(body: String): List<SpiritItem> =
    JSONObject(body).optionalArray("items").mapNotNull { parseSpiritItem(it) }

private fun parseSpiritItem(json: JSONObject) = spiritItemOrNull(
    json.optString("id"),
    json.optString("type"),
    json.optString("title"),
    json.optString("summary"),
    json.optString("body"),
    json.optionalArray("sources").map { source ->
        SpiritSource(
            source.optString("title"),
            source.optionalString("url"),
            source.optionalString("organization"),
        )
    },
    json.optString("arabicText"),
    json.optString("transliteration"),
    json.optString("mealSource"),
    json.optString("surahName"),
    json.optInt("surahNumber").takeIf { json.has("surahNumber") && !json.isNull("surahNumber") },
    json.optInt("ayahNumber").takeIf { json.has("ayahNumber") && !json.isNull("ayahNumber") },
    json.optString("theme"),
)

private fun parseWeight(json: JSONObject?): Double? {
    if (json == null) {
        return null
    }
    return optionalWeightGrams(json.optString("unit"), json.optDouble("value", Double.NaN))
}

private fun JSONObject.optionalInt(key: String): Int? {
    if (!has(key) || isNull(key)) {
        return null
    }
    return optInt(key)
}

private fun JSONObject.optionalObject(key: String): JSONObject? {
    if (!has(key) || isNull(key)) {
        return null
    }
    return optJSONObject(key)
}

private fun JSONObject.optionalArray(key: String): List<JSONObject> {
    if (!has(key) || isNull(key)) {
        return emptyList()
    }
    val array = optJSONArray(key) ?: return emptyList()
    return (0 until array.length()).mapNotNull { array.optJSONObject(it) }
}

private fun JSONObject.optionalBoolean(key: String): Boolean? {
    if (!has(key) || isNull(key)) {
        return null
    }
    return getBoolean(key)
}

private fun JSONObject.optionalString(key: String): String? {
    if (!has(key) || isNull(key)) {
        return null
    }
    return optString(key).ifBlank { null }
}
