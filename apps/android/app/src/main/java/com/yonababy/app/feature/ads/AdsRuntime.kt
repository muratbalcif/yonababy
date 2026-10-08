package com.yonababy.app.feature.ads

import android.app.Activity
import android.content.Context
import com.google.android.gms.ads.AdError
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.FullScreenContentCallback
import com.google.android.gms.ads.LoadAdError
import com.google.android.gms.ads.MobileAds
import com.google.android.gms.ads.interstitial.InterstitialAd
import com.google.android.gms.ads.interstitial.InterstitialAdLoadCallback
import com.google.android.gms.ads.rewarded.RewardedAd
import com.google.android.gms.ads.rewarded.RewardedAdLoadCallback
import com.yonababy.app.feature.ads.model.AdUnits
import com.yonababy.app.feature.ads.model.AdsEligibility
import com.yonababy.app.feature.ads.model.AgeStatus
import com.yonababy.app.feature.ads.model.ConsentStatus
import com.yonababy.app.feature.ads.model.advanceAction
import com.yonababy.app.feature.ads.model.ageStatusLabel
import com.yonababy.app.feature.ads.model.canShowAds
import com.yonababy.app.feature.ads.model.consentStatusLabel
import com.yonababy.app.feature.ads.model.previewAction
import com.yonababy.app.feature.ads.model.recordAppSession
import com.yonababy.app.feature.ads.model.isNewAppSession
import com.yonababy.app.feature.ads.model.interstitialReadyToShow
import com.yonababy.app.feature.ads.model.AdGate
import com.yonababy.app.feature.ads.model.AdsConfig
import com.yonababy.app.session.LocalCache
import dagger.hilt.android.qualifiers.ApplicationContext
import java.lang.ref.WeakReference
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.MutableStateFlow

@Singleton
class AdsRuntime @Inject constructor(
    @ApplicationContext private val context: Context,
    private val cache: LocalCache,
) : AdsController {
    private val consentGate = ConsentGate(context)
    private var age: AgeStatus = AgeStatus.Adult
    private var consent: ConsentStatus = ConsentStatus.Unknown
    private var permitted = false
    private var privacyOptions = false
    private var initialized = false
    private var consentRequested = false
    private var consentSettled = false
    private var accountId = ""
    private var pendingSession = false
    private var navigationReady = false
    private var hostRef: WeakReference<Activity>? = null
    private var interstitial: InterstitialAd? = null
    private var rewarded: RewardedAd? = null
    override val eligibility = MutableStateFlow(AdsEligibility())

    fun prepare() {
        age = AgeStatus.Adult
        pendingSession = true
        publish()
    }

    override fun attach(activity: Activity?) {
        refreshConsent(activity)
    }

    override fun noteAccount(userId: String) {
        accountId = userId
        publish()
        consumeSession()
    }

    override fun onNavigationReady() {
        if (navigationReady) {
            return
        }
        navigationReady = true
        consumeSession()
    }

    fun onForeground(activity: Activity) {
        hostRef = WeakReference(activity)
        if (pendingSession) {
            return
        }
        val leftAt = cache.readSessionBackgroundAt()
        if (isNewAppSession(coldStart = false, leftAt, System.currentTimeMillis())) {
            pendingSession = true
        } else {
            adsLog("[SESSION] unchanged")
        }
        consumeSession()
    }

    fun onBackground() {
        cache.writeSessionBackgroundAt(System.currentTimeMillis())
    }

    override fun showPrivacyOptions(activity: Activity?) {
        val host = activity ?: return
        consentGate.showPrivacy(host) { status, allowed, privacy ->
            applyConsent(status, allowed, privacy)
        }
    }

    fun allows(premium: Boolean = false): Boolean = eligibility.value.allows(premium)

    fun topicGate(userId: String, premium: Boolean): AdGate {
        return previewAction(cache.readAdCount(userId, "topic"), AdsConfig.topicRewardedEvery, allows(premium))
    }

    fun replyGate(userId: String, premium: Boolean): AdGate {
        return previewAction(cache.readAdCount(userId, "reply"), AdsConfig.replyRewardedEvery, allows(premium))
    }

    fun commitTopic(userId: String, premium: Boolean, rewarded: Boolean) {
        write("topic", userId, premium, rewarded, AdsConfig.topicRewardedEvery)
    }

    fun commitReply(userId: String, premium: Boolean, rewarded: Boolean) {
        write("reply", userId, premium, rewarded, AdsConfig.replyRewardedEvery)
    }

    override fun showRewarded(activity: Activity?, onReward: () -> Unit, onDismiss: () -> Unit, onUnavailable: () -> Unit) {
        if (!allows()) {
            adsLog("REWARDED_FAILED")
            onUnavailable()
            return
        }
        val ad = rewarded
        val host = activity
        if (ad == null || host == null || host.isFinishing) {
            adsLog("REWARDED_FAILED")
            preloadRewarded()
            onUnavailable()
            return
        }
        var earned = false
        ad.fullScreenContentCallback = object : FullScreenContentCallback() {
            override fun onAdShowedFullScreenContent() {
                adsLog("REWARDED_SHOWN")
            }

            override fun onAdDismissedFullScreenContent() {
                rewarded = null
                preloadRewarded()
                if (earned) {
                    adsLog("REWARDED_COMPLETED")
                    onReward()
                } else {
                    adsLog("REWARDED_DISMISSED")
                    onDismiss()
                }
            }

            override fun onAdFailedToShowFullScreenContent(error: AdError) {
                rewarded = null
                adsLog("REWARDED_FAILED")
                preloadRewarded()
                onUnavailable()
            }
        }
        try {
            ad.show(host) { earned = true }
        } catch (error: RuntimeException) {
            adsLog("REWARDED_FAILED")
            onUnavailable()
        }
    }

    private fun write(name: String, userId: String, premium: Boolean, rewarded: Boolean, every: Int) {
        if (userId.isBlank()) {
            return
        }
        val next = advanceAction(cache.readAdCount(userId, name), every, allows(premium), rewarded)
        cache.writeAdCount(userId, name, next)
    }

    private fun showInterstitial(activity: Activity?) {
        val ad = interstitial
        val host = activity
        if (ad == null || host == null || host.isFinishing) {
            adsLog("INTERSTITIAL_FAILED")
            preloadInterstitial()
            return
        }
        ad.fullScreenContentCallback = object : FullScreenContentCallback() {
            override fun onAdShowedFullScreenContent() {
                adsLog("INTERSTITIAL_SHOWN")
            }

            override fun onAdDismissedFullScreenContent() {
                interstitial = null
                preloadInterstitial()
            }

            override fun onAdFailedToShowFullScreenContent(error: AdError) {
                interstitial = null
                adsLog("INTERSTITIAL_FAILED")
                preloadInterstitial()
            }
        }
        try {
            ad.show(host)
        } catch (error: RuntimeException) {
            adsLog("INTERSTITIAL_FAILED")
        }
    }

    private fun preloadInterstitial() {
        if (!allows()) {
            return
        }
        InterstitialAd.load(context, AdUnits.interstitial(), AdRequest.Builder().build(), object : InterstitialAdLoadCallback() {
            override fun onAdLoaded(ad: InterstitialAd) {
                interstitial = ad
                adsLog("INTERSTITIAL_LOADED")
            }

            override fun onAdFailedToLoad(error: LoadAdError) {
                interstitial = null
                adsLog("INTERSTITIAL_FAILED")
            }
        })
    }

    private fun preloadRewarded() {
        if (!allows()) {
            return
        }
        RewardedAd.load(context, AdUnits.rewarded(), AdRequest.Builder().build(), object : RewardedAdLoadCallback() {
            override fun onAdLoaded(ad: RewardedAd) {
                rewarded = ad
                adsLog("REWARDED_LOADED")
            }

            override fun onAdFailedToLoad(error: LoadAdError) {
                rewarded = null
                adsLog("REWARDED_FAILED")
            }
        })
    }

    private fun refreshConsent(activity: Activity?) {
        val host = activity ?: return
        if (consentRequested || age != AgeStatus.Adult) {
            return
        }
        consentRequested = true
        consentGate.update(host) { status, allowed, privacy ->
            applyConsent(status, allowed, privacy)
        }
    }

    private fun applyConsent(status: ConsentStatus, allowed: Boolean, privacy: Boolean) {
        consent = status
        permitted = allowed
        privacyOptions = privacy
        consentSettled = true
        if (canShowAds(false, age, consent, permitted)) {
            openSdk()
        } else {
            interstitial = null
            rewarded = null
            publish()
        }
        consumeSession()
    }

    private fun consumeSession() {
        if (!pendingSession || !navigationReady || !consentSettled || accountId.isBlank()) {
            return
        }
        val step = recordAppSession(cache.readAdCount(accountId, "interstitial"))
        if (!step.counted) {
            return
        }
        pendingSession = false
        cache.writeAdCount(accountId, "interstitial", step.count)
        val number = if (step.show) AdsConfig.interstitialEvery else step.count
        adsLog("[SESSION] new session #$number")
        if (!step.show) {
            return
        }
        adsLog("[INTERSTITIAL] eligible")
        val host = hostRef?.get()
        val ready = interstitial != null && host != null && !host.isFinishing
        if (interstitialReadyToShow(step.show, allows(), ready)) {
            showInterstitial(host)
        }
    }

    private fun openSdk() {
        if (initialized || !AdUnits.ready()) {
            publish()
            return
        }
        initialized = true
        publish()
        try {
            MobileAds.initialize(context) {
                adsLog("ADS_INITIALIZED")
                preloadInterstitial()
                preloadRewarded()
            }
        } catch (error: RuntimeException) {
            initialized = false
            interstitial = null
            rewarded = null
            publish()
        }
    }

    private fun publish() {
        eligibility.value = AdsEligibility(age, consent, permitted, privacyOptions, initialized)
        val showing = eligibility.value.allows(false)
        adsLog("AGE_STATUS age=${ageStatusLabel(age)}")
        adsLog("CONSENT_STATUS consent=${consentStatusLabel(consent)}")
        adsLog("ADS_ELIGIBILITY premium=false enabled=$showing")
    }

    companion object {
        @Volatile
        var current: AdsRuntime? = null
    }

    init {
        current = this
    }
}
