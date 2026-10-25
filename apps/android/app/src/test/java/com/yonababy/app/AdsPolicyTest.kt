package com.yonababy.app

import com.yonababy.app.feature.ads.model.AdGate
import com.yonababy.app.feature.ads.model.AdsConfig
import com.yonababy.app.feature.ads.model.AdsSettings
import com.yonababy.app.feature.ads.model.AdsSettingsBook
import com.yonababy.app.feature.ads.model.AdsSettingsSync
import com.yonababy.app.feature.ads.model.encodeAdsSettings
import com.yonababy.app.feature.ads.model.sanitizeAdsSettings
import com.yonababy.app.feature.ads.model.AgeStatus
import com.yonababy.app.feature.ads.model.ConsentStatus
import com.yonababy.app.feature.ads.model.adHostUsable
import com.yonababy.app.feature.ads.model.advanceAction
import com.yonababy.app.feature.ads.model.canShowAds
import com.yonababy.app.feature.ads.model.forumBannerAfter
import com.yonababy.app.feature.ads.model.nativeAfterShown
import com.yonababy.app.feature.ads.model.guideNativeAfter
import com.yonababy.app.feature.ads.model.interstitialReadyToShow
import com.yonababy.app.feature.ads.model.isNewAppSession
import com.yonababy.app.feature.ads.model.previewAction
import com.yonababy.app.feature.ads.model.recordAppSession
import com.yonababy.app.feature.ads.model.shouldShowAds
import com.yonababy.app.session.userScopedKey
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AdsPolicyTest {
    @After
    fun resetSettings() {
        AdsSettingsBook.reset()
    }

    @Test
    fun forumListPlacesABannerAfterEveryThirdTopic() {
        val slots = (0 until 9).filter { forumBannerAfter(it) }
        assertEquals(listOf(2, 5, 8), slots)
        assertFalse(forumBannerAfter(1))
        assertFalse(forumBannerAfter(-1))
    }

    @Test
    fun spiritualAndBabyPlaceANativeAfterTheSecondCard() {
        assertTrue(nativeAfterShown(2, "spiritual"))
        assertTrue(nativeAfterShown(2, "baby"))
        assertFalse(nativeAfterShown(1, "spiritual"))
        assertFalse(nativeAfterShown(3, "baby"))
        assertTrue(nativeAfterShown(2, "home"))
        assertFalse(nativeAfterShown(1, "home"))
        assertFalse(nativeAfterShown(3, "home"))
    }

    @Test
    fun nativePositionFollowsTheSharedSetting() {
        for (position in listOf(2, 3, 4)) {
            AdsSettingsBook.replace(AdsSettings(homeNativePosition = position, spiritualNativePosition = position, babyNativePosition = position))
            assertTrue(nativeAfterShown(position, "home"))
            assertFalse(nativeAfterShown(position - 1, "home"))
            assertTrue(nativeAfterShown(position, "spiritual"))
            assertTrue(nativeAfterShown(position, "baby"))
            assertEquals(position == 2, nativeAfterShown(2, "baby"))
        }
        AdsSettingsBook.replace(AdsSettings(homeNativePosition = 0, spiritualNativePosition = 0, babyNativePosition = 0, forumBannerEvery = 0, interstitialEvery = 0, topicRewardedEvery = 0))
        assertFalse(nativeAfterShown(2, "home"))
        assertFalse(nativeAfterShown(2, "spiritual"))
        assertFalse(nativeAfterShown(2, "baby"))
        assertFalse(forumBannerAfter(2))
        val step = recordAppSession(3)
        assertFalse(step.show)
        assertFalse(step.counted)
        assertEquals(3, step.count)
        assertEquals(AdGate.Allow, previewAction(2, AdsConfig.topicRewardedEvery, adsOn = true))
        assertEquals(2, advanceAction(2, AdsConfig.topicRewardedEvery, adsOn = true, rewarded = false))
    }

    @Test
    fun invalidSettingsFallBackAndAFailedRefreshKeepsTheCache() = runBlocking {
        val sanitized = sanitizeAdsSettings("""{"enabled":false,"homeNativePosition":80,"forumBannerEvery":0,"sessionTimeout":10}""")
        assertFalse(sanitized.enabled)
        assertEquals(2, sanitized.homeNativePosition)
        assertEquals(0, sanitized.forumBannerEvery)
        assertEquals(300, sanitized.sessionTimeout)
        var stored = encodeAdsSettings(AdsSettings(homeNativePosition = 4))
        var calls = 0
        val sync = AdsSettingsSync(
            readCache = { stored },
            writeCache = { stored = it },
            fetch = {
                calls += 1
                throw IllegalStateException("down")
            },
        )
        sync.restore()
        assertEquals(4, AdsSettingsBook.current.homeNativePosition)
        assertFalse(sync.refresh(false))
        assertFalse(sync.refresh(false))
        assertEquals(1, calls)
        assertEquals(4, AdsSettingsBook.current.homeNativePosition)
        assertFalse(shouldShowAds(premium = true))
    }

    @Test
    fun guideListPlacesAnAdAfterEveryThirdArticleExceptTheTail() {
        assertEquals(listOf(2, 5), (0 until 7).filter { guideNativeAfter(it, 7) })
        assertEquals(listOf(2), (0 until 6).filter { guideNativeAfter(it, 6) })
        assertEquals(emptyList<Int>(), (0 until 3).filter { guideNativeAfter(it, 3) })
        assertTrue(guideNativeAfter(2, 4))
        assertFalse(guideNativeAfter(5, 6))
    }

    @Test
    fun interstitialOpensOnEveryFourthSession() {
        var count = 0
        val shown = mutableListOf<Int>()
        repeat(8) { index ->
            val step = recordAppSession(count)
            count = step.count
            if (step.show) shown += index + 1
        }
        assertEquals(listOf(4, 8), shown)
        assertEquals(0, count)
    }

    @Test
    fun sameSessionDoesNotCountTwice() {
        val first = recordAppSession(0)
        val again = recordAppSession(first.count, alreadyRecorded = true)
        assertFalse(again.counted)
        assertEquals(1, again.count)
        assertFalse(again.show)
    }

    @Test
    fun shortBackgroundAndNavigationDoNotOpenASession() {
        val now = 1_000_000L
        assertFalse(isNewAppSession(false, now, now + 10_000L))
        assertFalse(isNewAppSession(false, 0L, now))
        assertTrue(isNewAppSession(true, now, now + 10_000L))
        assertTrue(isNewAppSession(false, now, now + AdsConfig.sessionTimeoutMs))
    }

    @Test
    fun fourthSessionWithoutAReadyAdDoesNotShowAndResets() {
        val step = recordAppSession(3)
        assertTrue(step.show)
        assertEquals(0, step.count)
        assertFalse(interstitialReadyToShow(step.show, adsOn = true, adReady = false))
        assertFalse(interstitialReadyToShow(step.show, adsOn = false, adReady = true))
        assertTrue(interstitialReadyToShow(step.show, adsOn = true, adReady = true))
    }

    @Test
    fun topicAndReplyCountersStaySeparate() {
        val topic = advanceAction(1, AdsConfig.topicRewardedEvery, true, rewarded = false)
        val reply = advanceAction(0, AdsConfig.replyRewardedEvery, true, rewarded = false)
        assertEquals(2, topic)
        assertEquals(1, reply)
        assertEquals(AdGate.Rewarded, previewAction(2, AdsConfig.topicRewardedEvery, true))
        assertEquals(AdGate.Allow, previewAction(1, AdsConfig.replyRewardedEvery, true))
    }

    @Test
    fun premiumSkipsEveryFormat() {
        assertFalse(shouldShowAds(premium = true))
        assertEquals(AdGate.Allow, previewAction(2, AdsConfig.topicRewardedEvery, adsOn = false))
        assertEquals(AdGate.Allow, previewAction(2, AdsConfig.replyRewardedEvery, adsOn = false))
        val step = recordAppSession(0)
        assertTrue(step.counted)
        assertFalse(interstitialReadyToShow(step.show, adsOn = false, adReady = true))
        assertEquals(4, advanceAction(4, AdsConfig.interstitialEvery, adsOn = false, rewarded = false))
    }

    @Test
    fun guestCanReachTheThirdTopic() {
        assertEquals(AdGate.Rewarded, previewAction(2, AdsConfig.topicRewardedEvery, adsOn = true))
        assertEquals(AdGate.Rewarded, previewAction(2, AdsConfig.replyRewardedEvery, adsOn = true))
    }

    @Test
    fun minorAndMissingConsentBlockEveryFormat() {
        assertFalse(canShowAds(false, AgeStatus.Minor, ConsentStatus.Obtained, permitted = true))
        assertFalse(canShowAds(false, AgeStatus.Unknown, ConsentStatus.NotRequired, permitted = true))
        assertFalse(canShowAds(false, AgeStatus.Adult, ConsentStatus.Unknown, permitted = false))
        assertFalse(canShowAds(false, AgeStatus.Adult, ConsentStatus.Required, permitted = false))
        assertFalse(canShowAds(false, AgeStatus.Adult, ConsentStatus.Obtained, permitted = false))
        val step = recordAppSession(3)
        assertTrue(step.show)
        assertEquals(0, step.count)
        assertFalse(interstitialReadyToShow(step.show, adsOn = false, adReady = true))
        assertEquals(AdGate.Allow, previewAction(2, AdsConfig.topicRewardedEvery, adsOn = false))
        assertEquals(AdGate.Allow, previewAction(2, AdsConfig.replyRewardedEvery, adsOn = false))
    }

    @Test
    fun umpCachedPermissionAllowsAdsAfterConsentUpdateFailure() {
        assertTrue(canShowAds(false, AgeStatus.Adult, ConsentStatus.Unknown, permitted = true))
        assertFalse(canShowAds(false, AgeStatus.Adult, ConsentStatus.Unknown, permitted = false))
        assertFalse(canShowAds(false, AgeStatus.Minor, ConsentStatus.Unknown, permitted = true))
        assertFalse(canShowAds(true, AgeStatus.Adult, ConsentStatus.Unknown, permitted = true))
        assertFalse(canShowAds(false, AgeStatus.Adult, ConsentStatus.Unknown, permitted = true, enabled = false))
    }

    @Test
    fun adultWithConsentOrNotRequiredCanSeeAdsUnlessPremium() {
        assertTrue(canShowAds(false, AgeStatus.Adult, ConsentStatus.Obtained, permitted = true))
        assertTrue(canShowAds(false, AgeStatus.Adult, ConsentStatus.NotRequired, permitted = true))
        assertFalse(canShowAds(true, AgeStatus.Adult, ConsentStatus.Obtained, permitted = true))
        assertEquals(4, advanceAction(4, AdsConfig.interstitialEvery, adsOn = false, rewarded = false))
    }

    @Test
    fun destroyedHostDoesNotPresentAnAd() {
        assertTrue(adHostUsable(finishing = false, destroyed = false))
        assertFalse(adHostUsable(finishing = true, destroyed = false))
        assertFalse(adHostUsable(finishing = false, destroyed = true))
    }

    @Test
    fun logoutKeepsAdCounters() {
        assertTrue(userScopedKey("ads.guest-1.topic", "guest-1"))
        assertFalse(userScopedKey("ads.session.backgroundAt", "guest-1"))
        assertFalse(userScopedKey("ads.other.topic", "guest-1"))
    }
}
