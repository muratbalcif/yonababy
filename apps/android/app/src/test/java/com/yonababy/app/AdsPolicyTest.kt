package com.yonababy.app

import com.yonababy.app.feature.ads.model.AdGate
import com.yonababy.app.feature.ads.model.AdsConfig
import com.yonababy.app.feature.ads.model.AgeStatus
import com.yonababy.app.feature.ads.model.ConsentStatus
import com.yonababy.app.feature.ads.model.advanceAction
import com.yonababy.app.feature.ads.model.canShowAds
import com.yonababy.app.feature.ads.model.previewAction
import com.yonababy.app.feature.ads.model.recordAppEntry
import com.yonababy.app.feature.ads.model.shouldShowAds
import com.yonababy.app.session.userScopedKey
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AdsPolicyTest {
    @Test
    fun interstitialOpensOnEveryThirdAppEntry() {
        var count = 0
        val shown = mutableListOf<Int>()
        repeat(6) { index ->
            val step = recordAppEntry(count, adsOn = true)
            count = step.count
            if (step.show) shown += index + 1
        }
        assertEquals(listOf(3, 6), shown)
    }

    @Test
    fun sameVisitDoesNotCountTwice() {
        val first = recordAppEntry(0, adsOn = true)
        val again = recordAppEntry(first.count, adsOn = true, alreadyCounted = true)
        assertFalse(again.counted)
        assertEquals(1, again.count)
        assertFalse(again.show)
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
        val step = recordAppEntry(0, adsOn = false)
        assertFalse(step.show)
        assertFalse(step.counted)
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
        val step = recordAppEntry(2, adsOn = false)
        assertFalse(step.show)
        assertFalse(step.counted)
        assertEquals(2, step.count)
        assertEquals(AdGate.Allow, previewAction(2, AdsConfig.topicRewardedEvery, adsOn = false))
        assertEquals(AdGate.Allow, previewAction(2, AdsConfig.replyRewardedEvery, adsOn = false))
    }

    @Test
    fun adultWithConsentOrNotRequiredCanSeeAdsUnlessPremium() {
        assertTrue(canShowAds(false, AgeStatus.Adult, ConsentStatus.Obtained, permitted = true))
        assertTrue(canShowAds(false, AgeStatus.Adult, ConsentStatus.NotRequired, permitted = true))
        assertFalse(canShowAds(true, AgeStatus.Adult, ConsentStatus.Obtained, permitted = true))
        assertEquals(4, advanceAction(4, AdsConfig.interstitialEvery, adsOn = false, rewarded = false))
    }

    @Test
    fun logoutKeepsAdCounters() {
        assertTrue(userScopedKey("ads.guest-1.topic", "guest-1"))
        assertFalse(userScopedKey("ads.other.topic", "guest-1"))
    }
}
