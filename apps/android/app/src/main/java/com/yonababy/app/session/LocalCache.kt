package com.yonababy.app.session

import android.content.Context
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKeys
import com.yonababy.app.feature.pregnancy.model.ContentPreferences
import com.yonababy.app.feature.pregnancy.model.PregnancySnapshot
import com.yonababy.app.feature.pregnancy.model.WeekContent
import com.yonababy.app.feature.pregnancy.model.WeekSource
import com.yonababy.app.feature.spirit.model.SpiritJourney
import com.yonababy.app.api.PreferencesWire
import com.yonababy.app.api.apiGson
import com.yonababy.app.api.toPreferences
import com.yonababy.app.feature.daily.clearStoredDaily
import com.yonababy.app.feature.pregnancy.model.sourcedNote
import com.yonababy.app.feature.reminder.clearStoredReminders
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class LocalCache @Inject constructor(@ApplicationContext context: Context) : SessionCache {
    private val appContext = context.applicationContext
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

    fun readStoryTitle(userId: String): String {
        if (userId.isBlank()) return defaultStoryTitle
        return prefs.getString(storyKey(userId), null)?.trim()?.ifBlank { null } ?: defaultStoryTitle
    }

    fun saveStoryTitle(userId: String, title: String) {
        if (userId.isBlank()) return
        val clean = title.trim().ifBlank { defaultStoryTitle }.take(80)
        prefs.edit().putString(storyKey(userId), clean).apply()
    }

    override fun clearUser(userId: String) {
        if (userId.isBlank()) {
            return
        }
        val editor = prefs.edit()
        prefs.all.keys
            .filter { key -> userScopedKey(key, userId) }
            .forEach { key -> editor.remove(key) }
        editor.apply()
        clearPushOwner()
        clearStoredReminders(appContext)
        clearStoredDaily(appContext)
    }

    override fun sealSession(userId: String) {
        if (userId.isBlank()) {
            return
        }
        clearPushOwner()
        clearPushDeviceId()
        clearStoredReminders(appContext)
        clearStoredDaily(appContext)
    }

    override fun markEntered() {
        prefs.edit().putBoolean(ENTERED, true).apply()
    }

    override fun hasEntered(): Boolean = prefs.getBoolean(ENTERED, false)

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

    fun saveSpiritJourney(userId: String, date: String, journey: SpiritJourney) {
        if (userId.isBlank() || date.isBlank()) {
            return
        }
        prefs.edit().putString(spiritJourneyCacheKey(userId, date), apiGson.toJson(journey)).apply()
    }

    fun readSpiritJourney(userId: String, date: String): SpiritJourney? {
        if (userId.isBlank() || date.isBlank()) {
            return null
        }
        val key = spiritJourneyCacheKey(userId, date)
        val raw = prefs.getString(key, null) ?: return null
        val journey = acceptedSpiritJourney(raw, date)
        if (journey == null) {
            prefs.edit().remove(key).apply()
        }
        return journey
    }

    fun readJourneyDone(userId: String, date: String): Set<String> {
        if (userId.isBlank() || date.isBlank()) {
            return emptySet()
        }
        return parseJourneyDone(prefs.getString(journeyDoneKey(userId, date), null))
    }

    fun readHiddenNotices(userId: String): Set<String> {
        if (userId.isBlank()) {
            return emptySet()
        }
        return parseHiddenNotices(prefs.getString(hiddenNoticeKey(userId), null))
    }

    fun writeHiddenNotices(userId: String, ids: Set<String>) {
        if (userId.isBlank()) {
            return
        }
        val stored = ids.filter { it.isNotBlank() }.take(200).joinToString(",")
        prefs.edit().putString(hiddenNoticeKey(userId), stored).apply()
    }

    fun writeJourneyDone(userId: String, date: String, done: Set<String>) {
        if (userId.isBlank() || date.isBlank()) {
            return
        }
        prefs.edit().putString(journeyDoneKey(userId, date), parseJourneyDone(done.joinToString(",")).joinToString(",")).apply()
    }

    fun clearSpiritJourney(userId: String, date: String? = null) {
        if (userId.isBlank()) {
            return
        }
        val editor = prefs.edit()
        if (date.isNullOrBlank()) {
            val prefix = spiritJourneyPrefix(userId)
            prefs.all.keys.filter { key -> key.startsWith(prefix) }.forEach { key -> editor.remove(key) }
        } else {
            editor.remove(spiritJourneyCacheKey(userId, date))
        }
        editor.apply()
    }

    fun savePushToken(token: String) {
        prefs.edit().putString("push.token", token).apply()
    }

    fun readPushToken(): String? = prefs.getString("push.token", null)?.takeIf { it.isNotBlank() }

    fun readInstallationId(): String {
        val existing = prefs.getString("push.installation", null)
        if (!existing.isNullOrBlank()) {
            return existing
        }
        val created = java.util.UUID.randomUUID().toString()
        prefs.edit().putString("push.installation", created).commit()
        return prefs.getString("push.installation", null) ?: created
    }

    fun savePushDeviceId(id: String) {
        prefs.edit().putString("push.device", id).apply()
    }

    fun readPushDeviceId(): String? = prefs.getString("push.device", null)?.takeIf { it.isNotBlank() }

    fun clearPushDeviceId() {
        prefs.edit().remove("push.device").apply()
    }

    fun savePushOwner(userId: String) {
        if (userId.isBlank()) {
            return
        }
        prefs.edit().putString("push.owner", userId).apply()
    }

    fun readPushOwner(): String? = prefs.getString("push.owner", null)?.takeIf { it.isNotBlank() }

    fun clearPushOwner() {
        prefs.edit().remove("push.owner").apply()
    }

    fun saveNoticeChoice(userId: String, choice: String) {
        if (userId.isBlank()) {
            return
        }
        prefs.edit().putString("notice.choice.$userId", choice).apply()
    }

    fun readNoticeChoice(userId: String): String? =
        prefs.getString("notice.choice.$userId", null)?.takeIf { userId.isNotBlank() && it.isNotBlank() }

    fun readAdCount(userId: String, name: String): Int {
        if (userId.isBlank()) {
            return 0
        }
        return prefs.getInt("ads.$userId.$name", 0)
    }

    fun writeAdCount(userId: String, name: String, count: Int) {
        if (userId.isBlank()) {
            return
        }
        prefs.edit().putInt("ads.$userId.$name", count).apply()
    }

    fun readSessionBackgroundAt(): Long = prefs.getLong(sessionBackgroundKey, 0L)

    fun writeSessionBackgroundAt(time: Long) {
        prefs.edit().putLong(sessionBackgroundKey, time).apply()
    }

    fun readDhikr(userId: String): String? {
        if (userId.isBlank()) {
            return null
        }
        return prefs.getString("dhikr.$userId", null)
    }

    fun writeDhikr(userId: String, raw: String) {
        if (userId.isBlank()) {
            return
        }
        prefs.edit().putString("dhikr.$userId", raw).apply()
    }

    private fun onboardingKey(userId: String) = "onboarding.$userId"

    private fun storyKey(userId: String) = "story.$userId"

    private companion object {
        const val ENTERED = "app.entered"
    }

    private fun weekKey(userId: String, week: Int) = weekCacheKey(userId, week)
}

internal const val sessionBackgroundKey = "ads.session.backgroundAt"

internal fun userScopedKey(key: String, userId: String): Boolean {
    if (userId.isBlank()) {
        return false
    }
    return key == "onboarding.$userId" ||
        key.startsWith("week.$userId.") ||
        key.startsWith("spirit.journey.$userId.") ||
        key.startsWith("ads.$userId.") ||
        key.startsWith("dhikr.$userId") ||
        key == hiddenNoticeKey(userId) ||
        key == "notice.choice.$userId" ||
        key == "story.$userId"
}

internal fun weekCacheKey(userId: String, week: Int) = "week.$userId.$week"

internal fun spiritJourneyCacheKey(userId: String, date: String) = "spirit.journey.$userId.$date"

internal fun journeyDoneKey(userId: String, date: String) = "spirit.journey.$userId.$date.done"

internal fun hiddenNoticeKey(userId: String) = "notice.hidden.$userId"

internal const val defaultStoryTitle = "Benim Hamilelik Hikâyem"

internal fun parseHiddenNotices(raw: String?): Set<String> =
    raw.orEmpty().split(',').map { it.trim() }.filter { it.isNotEmpty() }.take(200).toSet()

internal fun parseJourneyDone(raw: String?): Set<String> {
    val allowed = setOf("intention", "prayer", "verse", "reading", "reflection", "step")
    return raw.orEmpty().split(',').map { it.trim() }.filter { it in allowed }.toSet()
}

internal fun spiritJourneyPrefix(userId: String) = "spirit.journey.$userId."

internal fun acceptedSpiritJourney(raw: String, date: String): SpiritJourney? {
    return try {
        val journey = apiGson.fromJson(raw, SpiritJourney::class.java) ?: return null
        if (journey.date != date) {
            return null
        }
        journey
    } catch (_: Exception) {
        null
    }
}

internal fun parseOnboarding(raw: String): Pair<PregnancySnapshot, ContentPreferences>? {
    return try {
        val stored = apiGson.fromJson(raw, StoredOnboarding::class.java) ?: return null
        val profile = stored.profile ?: return null
        val startDate = profile.startDate ?: return null
        val dueDate = profile.dueDate ?: return null
        if (profile.status != "active" && profile.status != "born") {
            return null
        }
        val born = profile.status == "born"
        PregnancySnapshot(
            startDate = startDate,
            dueDate = dueDate,
            week = if (born) null else profile.week,
            day = if (born) null else profile.day,
            message = profile.message?.ifBlank { null },
            totalDays = if (born) null else profile.totalDays,
            daysRemaining = if (born) null else profile.daysRemaining,
            trimester = if (born) null else profile.trimester,
            babyName = profile.babyName?.ifBlank { null },
            status = if (born) "born" else "active",
            birthDate = profile.birthDate?.ifBlank { null },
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
    val birthDate: String? = null,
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
            status = pregnancy.status,
            message = pregnancy.message,
            totalDays = pregnancy.totalDays,
            daysRemaining = pregnancy.daysRemaining,
            trimester = pregnancy.trimester,
            babyName = pregnancy.babyName,
            birthDate = pregnancy.birthDate,
        ),
        preferences = PreferencesWire(preferences.growth, preferences.spirit, preferences.care, preferences.journal, preferences.spiritTheme),
    )
    return apiGson.toJson(stored)
}
