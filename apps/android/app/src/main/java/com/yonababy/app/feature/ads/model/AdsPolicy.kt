package com.yonababy.app.feature.ads.model

data class AdsSettings @JvmOverloads constructor(
    val enabled: Boolean = true,
    val interstitialEvery: Int = 3,
    val topicRewardedEvery: Int = 3,
    val replyRewardedEvery: Int = 3,
    val homeNativePosition: Int = 3,
    val spiritualNativePosition: Int = 3,
    val babyNativePosition: Int = 3,
    val forumBannerEvery: Int = 3,
    val sessionTimeout: Int = 100,
)

object AdsSettingsBook {
    @Volatile
    var current: AdsSettings = AdsSettings()
        private set

    fun replace(next: AdsSettings) {
        current = next
    }

    fun reset() {
        current = AdsSettings()
    }
}

object AdsConfig {
    val enabled: Boolean get() = true
    val interstitialEvery: Int get() = 3
    val topicRewardedEvery: Int get() = 3
    val replyRewardedEvery: Int get() = 3
    val homeNativePosition: Int get() = 3
    val spiritualNativePosition: Int get() = 3
    val babyNativePosition: Int get() = 3
    val forumBannerEvery: Int get() = 3
    val sessionTimeoutMs: Long get() = 300_000L
}

private class AdsSettingsWire {
    var enabled: Boolean? = null
    var interstitialEvery: Int? = null
    var topicRewardedEvery: Int? = null
    var replyRewardedEvery: Int? = null
    var homeNativePosition: Int? = null
    var spiritualNativePosition: Int? = null
    var babyNativePosition: Int? = null
    var forumBannerEvery: Int? = null
    var sessionTimeout: Int? = null
}

private val adsGson = com.google.gson.Gson()

fun sanitizeAdsSettings(raw: String?): AdsSettings {
    if (raw.isNullOrBlank()) return AdsSettings()
    val wire = runCatching { adsGson.fromJson(raw, AdsSettingsWire::class.java) }.getOrNull() ?: return AdsSettings()
    return AdsSettings(
        enabled = wire.enabled ?: true,
        interstitialEvery = bounded(wire.interstitialEvery, 0, 30, 4),
        topicRewardedEvery = bounded(wire.topicRewardedEvery, 0, 30, 3),
        replyRewardedEvery = bounded(wire.replyRewardedEvery, 0, 30, 3),
        homeNativePosition = bounded(wire.homeNativePosition, 0, 30, 2),
        spiritualNativePosition = bounded(wire.spiritualNativePosition, 0, 30, 2),
        babyNativePosition = bounded(wire.babyNativePosition, 0, 30, 2),
        forumBannerEvery = bounded(wire.forumBannerEvery, 0, 30, 3),
        sessionTimeout = bounded(wire.sessionTimeout, 60, 3600, 60),
    )
}

fun encodeAdsSettings(settings: AdsSettings): String = adsGson.toJson(settings)

private fun bounded(value: Int?, min: Int, max: Int, fallback: Int): Int {
    if (value == null || value < min || value > max) return fallback
    return value
}

class AdsSettingsSync(
    private val readCache: () -> String?,
    private val writeCache: (String) -> Unit,
    private val fetch: suspend () -> String?,
) {
    private var fetched = false

    fun restore() {
        AdsSettingsBook.replace(sanitizeAdsSettings(readCache()))
    }

    suspend fun refresh(force: Boolean): Boolean {
        if (fetched && !force) return false
        fetched = true
        val raw = try {
            fetch()
        } catch (_: Exception) {
            null
        }
        if (raw.isNullOrBlank()) return false
        val next = sanitizeAdsSettings(raw)
        writeCache(encodeAdsSettings(next))
        AdsSettingsBook.replace(next)
        return true
    }
}

enum class AdGate {
    Allow,
    Rewarded,
}

data class InterstitialStep(
    val count: Int,
    val show: Boolean,
    val counted: Boolean,
)

enum class AgeStatus {
    Unknown,
    Adult,
    Minor,
}

enum class ConsentStatus {
    Unknown,
    Required,
    Obtained,
    NotRequired,
}

fun shouldShowAds(premium: Boolean, enabled: Boolean = AdsConfig.enabled, unitsReady: Boolean = true): Boolean {
    return enabled && unitsReady && !premium
}

fun canShowAds(
    premium: Boolean,
    age: AgeStatus,
    consent: ConsentStatus,
    permitted: Boolean,
    enabled: Boolean = AdsConfig.enabled,
    unitsReady: Boolean = true,
): Boolean {
    if (age != AgeStatus.Adult) {
        return false
    }
    // UMP canRequestAds() is authoritative, including when an update fails
    // and UMP retains a valid consent decision from a previous session.
    // Never infer permission from the consent status alone.
    if (!permitted) {
        return false
    }
    return shouldShowAds(premium, enabled, unitsReady)
}

fun ageStatusLabel(status: AgeStatus): String = when (status) {
    AgeStatus.Unknown -> "unknown"
    AgeStatus.Adult -> "adult"
    AgeStatus.Minor -> "minor"
}

fun consentStatusLabel(status: ConsentStatus): String = when (status) {
    ConsentStatus.Unknown -> "unknown"
    ConsentStatus.Required -> "required"
    ConsentStatus.Obtained -> "obtained"
    ConsentStatus.NotRequired -> "not_required"
}

data class AdsEligibility(
    val age: AgeStatus = AgeStatus.Unknown,
    val consent: ConsentStatus = ConsentStatus.Unknown,
    val permitted: Boolean = false,
    val privacyOptions: Boolean = false,
    val initialized: Boolean = false,
    val settings: AdsSettings = AdsSettings(),
) {
    fun allows(premium: Boolean): Boolean {
        return initialized && canShowAds(premium, age, consent, permitted, enabled = AdsConfig.enabled)
    }
}

fun recordAppSession(
    count: Int,
    alreadyRecorded: Boolean = false,
    every: Int = AdsConfig.interstitialEvery,
): InterstitialStep {
    if (alreadyRecorded || every <= 0) {
        return InterstitialStep(count, false, false)
    }
    val next = count + 1
    val due = next >= every
    return InterstitialStep(if (due) 0 else next, due, true)
}

fun isNewAppSession(
    coldStart: Boolean,
    backgroundAt: Long,
    now: Long,
    timeoutMs: Long = AdsConfig.sessionTimeoutMs,
): Boolean {
    if (coldStart) {
        return true
    }
    if (backgroundAt <= 0L) {
        return false
    }
    return now - backgroundAt >= timeoutMs
}

fun adHostUsable(finishing: Boolean, destroyed: Boolean): Boolean = !finishing && !destroyed

fun forumBannerAfter(index: Int, every: Int = AdsConfig.forumBannerEvery): Boolean {
    return every > 0 && index >= 0 && (index + 1) % every == 0
}

fun nativeAfterShown(shown: Int, placement: String, settings: AdsSettings = AdsSettingsBook.current): Boolean {
    val position = when (placement) {
        "spiritual" -> settings.spiritualNativePosition
        "baby" -> settings.babyNativePosition
        else -> settings.homeNativePosition
    }
    return position > 0 && shown == position
}

fun guideNativeAfter(index: Int, count: Int, every: Int = 3): Boolean {
    if (every <= 0 || count <= 1 || index < 0 || index >= count - 1) return false
    return (index + 1) % every == 0
}

fun interstitialReadyToShow(due: Boolean, adsOn: Boolean, adReady: Boolean): Boolean {
    return due && adsOn && adReady
}

fun previewAction(count: Int, every: Int, adsOn: Boolean): AdGate {
    if (!adsOn || every <= 0) {
        return AdGate.Allow
    }
    return if (count + 1 >= every) AdGate.Rewarded else AdGate.Allow
}

fun advanceAction(count: Int, every: Int, adsOn: Boolean, rewarded: Boolean): Int {
    if (!adsOn || every <= 0) {
        return count
    }
    return if (rewarded) 0 else count + 1
}
