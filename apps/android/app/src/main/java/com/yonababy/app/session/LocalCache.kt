package com.yonababy.app.session

import android.content.Context
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKeys
import com.yonababy.app.feature.pregnancy.model.ContentPreferences
import com.yonababy.app.feature.pregnancy.model.PregnancySnapshot
import com.yonababy.app.feature.pregnancy.model.WeekContent
import com.yonababy.app.feature.pregnancy.model.WeekSource
import com.yonababy.app.api.PreferencesWire
import com.yonababy.app.api.apiGson
import com.yonababy.app.api.toPreferences
import com.yonababy.app.feature.pregnancy.model.sourcedNote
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
        val stored = StoredWeek(content.title, content.summary, content.babyDevelopment, content.motherChanges, content.notes, content.sources)
        prefs.edit().putString(weekKey(userId, week), apiGson.toJson(stored)).apply()
    }

    fun readWeek(userId: String, week: Int): WeekContent? {
        val raw = prefs.getString(weekKey(userId, week), null) ?: return null
        return try {
            val stored = apiGson.fromJson(raw, StoredWeek::class.java) ?: return null
            sourcedNote(
                title = stored.title.orEmpty(),
                summary = stored.summary.orEmpty(),
                babyDevelopment = stored.babyDevelopment.orEmpty(),
                motherChanges = stored.motherChanges.orEmpty(),
                notes = stored.notes.orEmpty(),
                sources = stored.sources.orEmpty(),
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
        val stored = apiGson.fromJson(raw, StoredOnboarding::class.java) ?: return null
        val profile = stored.profile ?: return null
        val startDate = profile.startDate ?: return null
        val dueDate = profile.dueDate ?: return null
        if (profile.status != "active") {
            return null
        }
        PregnancySnapshot(
            startDate = startDate,
            dueDate = dueDate,
            week = profile.week,
            day = profile.day,
            message = profile.message?.ifBlank { null },
            totalDays = profile.totalDays,
            daysRemaining = profile.daysRemaining,
            trimester = profile.trimester,
            babyName = profile.babyName?.ifBlank { null },
        ) to (stored.preferences ?: PreferencesWire()).toPreferences()
    } catch (_: Exception) {
        null
    }
}

private data class StoredWeek(
    val title: String? = null,
    val summary: String? = null,
    val babyDevelopment: String? = null,
    val motherChanges: String? = null,
    val notes: String? = null,
    val sources: List<WeekSource>? = null,
)

private data class StoredPregnancy(
    val startDate: String? = null,
    val dueDate: String? = null,
    val week: Int? = null,
    val day: Int? = null,
    val status: String? = null,
    val message: String? = null,
    val totalDays: Int? = null,
    val daysRemaining: Int? = null,
    val trimester: Int? = null,
    val babyName: String? = null,
)

private data class StoredOnboarding(
    val profile: StoredPregnancy? = null,
    val preferences: PreferencesWire? = null,
)

private fun onboardingJson(pregnancy: PregnancySnapshot, preferences: ContentPreferences): String {
    val stored = StoredOnboarding(
        profile = StoredPregnancy(
            startDate = pregnancy.startDate,
            dueDate = pregnancy.dueDate,
            week = pregnancy.week,
            day = pregnancy.day,
            status = "active",
            message = pregnancy.message,
            totalDays = pregnancy.totalDays,
            daysRemaining = pregnancy.daysRemaining,
            trimester = pregnancy.trimester,
            babyName = pregnancy.babyName,
        ),
        preferences = PreferencesWire(preferences.growth, preferences.spirit, preferences.care, preferences.journal, preferences.spiritTheme),
    )
    return apiGson.toJson(stored)
}
