package com.yonababy.app.session

import android.content.Context
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKeys
import com.yonababy.app.week.ContentPreferences
import com.yonababy.app.week.PregnancySnapshot
import com.yonababy.app.week.WeekContent
import com.yonababy.app.week.WeekSource
import com.yonababy.app.week.sourcedNote
import org.json.JSONArray
import org.json.JSONObject
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class LocalCache @Inject constructor(@ApplicationContext context: Context) {
    private val prefs = EncryptedSharedPreferences.create(
        "yonababy.cache",
        MasterKeys.getOrCreate(MasterKeys.AES256_GCM_SPEC),
        context,
        EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
        EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM,
    )

    fun saveOnboarding(userId: String, pregnancy: PregnancySnapshot, preferences: ContentPreferences) {
        prefs.edit().putString(onboardingKey(userId), onboardingJson(pregnancy, preferences)).apply()
    }

    fun readOnboarding(userId: String): Pair<PregnancySnapshot, ContentPreferences>? {
        val raw = prefs.getString(onboardingKey(userId), null) ?: return null
        return parseOnboarding(raw)
    }

    fun clearOnboarding(userId: String) {
        prefs.edit().remove(onboardingKey(userId)).apply()
    }

    fun clearUser(userId: String) {
        if (userId.isBlank()) {
            return
        }
        val editor = prefs.edit()
        prefs.all.keys
            .filter { key -> key == onboardingKey(userId) || key.startsWith("week.$userId.") }
            .forEach { key -> editor.remove(key) }
        editor.apply()
    }

    fun saveWeek(userId: String, week: Int, content: WeekContent) {
        val sources = JSONArray()
        content.sources.forEach { source ->
            sources.put(
                JSONObject()
                    .put("title", source.title)
                    .put("url", source.url)
                    .put("organization", source.organization),
            )
        }
        val json = JSONObject()
            .put("title", content.title)
            .put("summary", content.summary)
            .put("babyDevelopment", content.babyDevelopment)
            .put("motherChanges", content.motherChanges)
            .put("notes", content.notes)
            .put("sources", sources)
        prefs.edit().putString(weekKey(userId, week), json.toString()).apply()
    }

    fun readWeek(userId: String, week: Int): WeekContent? {
        val raw = prefs.getString(weekKey(userId, week), null) ?: return null
        return try {
            val json = JSONObject(raw)
            val sources = json.optJSONArray("sources")
            sourcedNote(
                title = json.optString("title"),
                summary = json.optString("summary"),
                babyDevelopment = json.optString("babyDevelopment"),
                motherChanges = json.optString("motherChanges"),
                notes = json.optString("notes"),
                sources = (0 until (sources?.length() ?: 0)).mapNotNull { index ->
                    sources?.optJSONObject(index)?.let { source ->
                        WeekSource(
                            title = source.optString("title"),
                            url = source.optionalCacheString("url"),
                            organization = source.optionalCacheString("organization"),
                        )
                    }
                },
            )
        } catch (_: Exception) {
            null
        }
    }

    fun clearWeek(userId: String, week: Int) {
        prefs.edit().remove(weekKey(userId, week)).apply()
    }

    private fun onboardingKey(userId: String) = "onboarding.$userId"

    private fun weekKey(userId: String, week: Int) = weekCacheKey(userId, week)
}

internal fun weekCacheKey(userId: String, week: Int) = "week.$userId.$week"

internal fun parseOnboarding(raw: String): Pair<PregnancySnapshot, ContentPreferences>? {
    return try {
        val json = JSONObject(raw)
        val profile = json.getJSONObject("profile")
        val preferences = json.getJSONObject("preferences")
        if (profile.optString("status") != "active") {
            return null
        }
        PregnancySnapshot(
            startDate = profile.getString("startDate"),
            dueDate = profile.getString("dueDate"),
            week = if (profile.isNull("week")) null else profile.getInt("week"),
            day = if (profile.isNull("day")) null else profile.getInt("day"),
            message = profile.optString("message").ifBlank { null },
            totalDays = if (profile.isNull("totalDays")) null else profile.optInt("totalDays"),
            daysRemaining = if (profile.isNull("daysRemaining")) null else profile.optInt("daysRemaining"),
            trimester = if (profile.isNull("trimester")) null else profile.optInt("trimester"),
        ) to ContentPreferences(
            growth = preferences.getBoolean("growth"),
            spirit = preferences.getBoolean("spirit"),
            care = preferences.getBoolean("care"),
            journal = preferences.getBoolean("journal"),
        )
    } catch (_: Exception) {
        null
    }
}

private fun JSONObject.optionalCacheString(key: String): String? {
    if (!has(key) || isNull(key)) {
        return null
    }
    return optString(key).ifBlank { null }
}

private fun onboardingJson(pregnancy: PregnancySnapshot, preferences: ContentPreferences): String {
    val profile = JSONObject()
        .put("startDate", pregnancy.startDate)
        .put("dueDate", pregnancy.dueDate)
        .put("week", pregnancy.week)
        .put("day", pregnancy.day)
        .put("status", "active")
        .put("message", pregnancy.message)
        .put("totalDays", pregnancy.totalDays ?: JSONObject.NULL)
        .put("daysRemaining", pregnancy.daysRemaining ?: JSONObject.NULL)
        .put("trimester", pregnancy.trimester ?: JSONObject.NULL)
    val prefs = JSONObject()
        .put("growth", preferences.growth)
        .put("spirit", preferences.spirit)
        .put("care", preferences.care)
        .put("journal", preferences.journal)
    return JSONObject().put("profile", profile).put("preferences", prefs).toString()
}
