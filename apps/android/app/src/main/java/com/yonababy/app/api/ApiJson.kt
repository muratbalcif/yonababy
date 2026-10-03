package com.yonababy.app.api

import com.yonababy.app.week.PregnancySnapshot
import com.yonababy.app.week.WeekContent
import com.yonababy.app.week.WeekPayload
import com.yonababy.app.week.WeekSizeView
import com.yonababy.app.week.optionalWeightGrams
import org.json.JSONObject

data class UserGlance(
    val displayName: String?,
    val status: String,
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
    val displayName = user.optString("displayName").ifBlank { null }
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
    return UserGlance(
        displayName = json.optString("displayName").ifBlank { null },
        status = json.optString("status"),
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
    )
}

fun parseWeek(body: String, requestedWeek: Int): WeekPayload {
    val json = JSONObject(body)
    val week = json.getInt("week")
    if (week != requestedWeek) {
        throw ApiException(null, "Gelişim notu alınamadı.")
    }
    val contentJson = json.optionalObject("content")
    val content = contentJson?.let {
        WeekContent(
            title = it.optString("title"),
            summary = it.optString("summary"),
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

private fun JSONObject.optionalString(key: String): String? {
    if (!has(key) || isNull(key)) {
        return null
    }
    return optString(key).ifBlank { null }
}
