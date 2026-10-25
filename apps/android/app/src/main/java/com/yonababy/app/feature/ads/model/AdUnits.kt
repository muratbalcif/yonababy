package com.yonababy.app.feature.ads.model

import com.yonababy.app.BuildConfig

object AdUnits {
    const val appId = "ca-app-pub-9057596586284356~5263982619"
    private const val releaseBanner = "ca-app-pub-9057596586284356/4689267547"
    private const val releaseInterstitial = "ca-app-pub-9057596586284356/6193920903"
    private const val releaseAppOpen = "ca-app-pub-9057596586284356/5270991556"
    private const val releaseRewarded = "ca-app-pub-9057596586284356/4403351187"
    private const val releaseNative = "ca-app-pub-9057596586284356/2912142286"
    private const val homeNative="ca-app-pub-9057596586284356/4495856114"
    private const val spiritualNative="ca-app-pub-9057596586284356/5514966300"
    private const val babyNative="ca-app-pub-9057596586284356/3849823004"
    private const val forumBannerNative="ca-app-pub-9057596586284356/2912142286"
    private const val profileNative="ca-app-pub-9057596586284356/7413663495"





    const val testAppId = "ca-app-pub-3940256099942544~3347511713"
    const val testBanner = "ca-app-pub-3940256099942544/6300978111"
    const val testInterstitial = "ca-app-pub-3940256099942544/1033173712"
    const val testAppOpen = "ca-app-pub-3940256099942544/9257395921"
    const val testRewarded = "ca-app-pub-3940256099942544/5224354917"
    const val testNative = "ca-app-pub-3940256099942544/2247696110"

    fun ready(): Boolean {
        if (!AdsConfig.enabled) {
            return false
        }
        if (BuildConfig.ADMOB_TEST) {
            return true
        }
        return listOf(banner(), interstitial(), rewarded(), native(), homeNative(), spiritualNative(), babyNative(), forumBannerNative(), profileNative()).all { it.isNotBlank() }
    }

    fun banner(): String = unit(releaseBanner, testBanner)
    fun interstitial(): String = unit(releaseInterstitial, testInterstitial)
    fun appOpen(): String = unit(releaseAppOpen, testAppOpen)
    fun rewarded(): String = unit(releaseRewarded, testRewarded)
    fun native(): String = unit(releaseNative, testNative)
    fun homeNative(): String = unit(homeNative, testNative)
    fun spiritualNative(): String = unit(spiritualNative, testNative)
    fun babyNative(): String = unit(babyNative, testNative)
    fun forumBannerNative(): String = unit(forumBannerNative, testNative)
    fun profileNative(): String = unit(profileNative, testNative)

    private fun unit(configured: String, test: String): String {
        if (BuildConfig.ADMOB_TEST) {
            return test
        }
        return configured.trim()
    }
}
