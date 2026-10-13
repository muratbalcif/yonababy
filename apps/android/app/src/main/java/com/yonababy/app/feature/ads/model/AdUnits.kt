package com.yonababy.app.feature.ads.model

import com.yonababy.app.BuildConfig

object AdUnits {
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
        return listOf(banner(), interstitial(), rewarded(), native()).all { it.isNotBlank() }
    }

    fun banner(): String = unit(BuildConfig.ADMOB_BANNER, testBanner)
    fun interstitial(): String = unit(BuildConfig.ADMOB_INTERSTITIAL, testInterstitial)
    fun appOpen(): String = unit(BuildConfig.ADMOB_APP_OPEN, testAppOpen)
    fun rewarded(): String = unit(BuildConfig.ADMOB_REWARDED, testRewarded)
    fun native(): String = unit(BuildConfig.ADMOB_NATIVE, testNative)

    private fun unit(configured: String, test: String): String {
        if (BuildConfig.ADMOB_TEST) {
            return test
        }
        return configured.trim()
    }
}
