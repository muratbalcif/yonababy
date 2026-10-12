package com.yonababy.app.feature.ads.model

object AdsConfig {
    const val enabled = true
    const val interstitialEvery = 4
    const val topicRewardedEvery = 3
    const val replyRewardedEvery = 3
    const val homeNativePosition = 2
    const val spiritualNativePosition = 2
    const val babyNativePosition = 2
    const val forumBannerEvery = 3
    const val sessionTimeoutMs = 5 * 60 * 1000L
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
    if (consent != ConsentStatus.Obtained && consent != ConsentStatus.NotRequired) {
        return false
    }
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
) {
    fun allows(premium: Boolean): Boolean {
        return initialized && canShowAds(premium, age, consent, permitted)
    }
}

fun recordAppSession(
    count: Int,
    alreadyRecorded: Boolean = false,
    every: Int = AdsConfig.interstitialEvery,
): InterstitialStep {
    if (alreadyRecorded) {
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

fun nativeAfterShown(shown: Int, placement: String): Boolean {
    val position = when (placement) {
        "spiritual" -> AdsConfig.spiritualNativePosition
        "baby" -> AdsConfig.babyNativePosition
        else -> AdsConfig.homeNativePosition
    }
    return shown == position
}

fun guideNativeAfter(index: Int, count: Int, every: Int = 3): Boolean {
    if (every <= 0 || count <= 1 || index < 0 || index >= count - 1) return false
    return (index + 1) % every == 0
}

fun interstitialReadyToShow(due: Boolean, adsOn: Boolean, adReady: Boolean): Boolean {
    return due && adsOn && adReady
}

fun previewAction(count: Int, every: Int, adsOn: Boolean): AdGate {
    if (!adsOn) {
        return AdGate.Allow
    }
    return if (count + 1 >= every) AdGate.Rewarded else AdGate.Allow
}

fun advanceAction(count: Int, every: Int, adsOn: Boolean, rewarded: Boolean): Int {
    if (!adsOn) {
        return count
    }
    return if (rewarded) 0 else count + 1
}
