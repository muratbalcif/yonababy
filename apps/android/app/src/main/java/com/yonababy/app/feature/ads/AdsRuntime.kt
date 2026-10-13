package com.yonababy.app.feature.ads

import android.app.Activity
import android.content.Context
import android.util.Log
import android.widget.Toast
import com.google.android.gms.ads.AdError
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.FullScreenContentCallback
import com.google.android.gms.ads.LoadAdError
import com.google.android.gms.ads.MobileAds
import com.google.android.gms.ads.interstitial.InterstitialAd
import com.google.android.gms.ads.interstitial.InterstitialAdLoadCallback
import com.google.android.gms.ads.rewarded.RewardedAd
import com.google.android.gms.ads.rewarded.RewardedAdLoadCallback
import com.google.android.gms.ads.rewarded.ServerSideVerificationOptions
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
import com.yonababy.app.feature.ads.model.adHostUsable
import com.yonababy.app.feature.ads.model.AdGate
import com.yonababy.app.feature.ads.data.AdsSettingsApi
import com.yonababy.app.feature.ads.model.AdsSettingsSync
import com.yonababy.app.feature.ads.model.encodeAdsSettings
import com.yonababy.app.feature.ads.model.AdsSettingsBook
import com.yonababy.app.feature.ads.model.AdsConfig
import com.yonababy.app.logging.AppLogger
import com.yonababy.app.logging.LogTags
import com.yonababy.app.session.LocalCache
import dagger.hilt.android.qualifiers.ApplicationContext
import java.lang.ref.WeakReference
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch

@Singleton
class AdsRuntime @Inject constructor(
    @ApplicationContext private val context: Context,
    private val cache: LocalCache,
    private val logger: AppLogger,
    private val settingsApi: AdsSettingsApi,
) : AdsController {
    private fun log(event: String) {
        logger.debug(LogTags.ADS, event)
        Log.i("YonaBabyAds", event)
    }
    private fun logFailure(event: String, error: com.google.android.gms.ads.AdError) {
        Log.e("YonaBabyAds", "$event code=${error.code} domain=${error.domain} message=${error.message}")
    }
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
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val settingsSync = AdsSettingsSync(
        readCache = { cache.readAdsSettings() },
        writeCache = { cache.writeAdsSettings(it) },
        fetch = { encodeAdsSettings(settingsApi.settings()) },
    )

    fun prepare() {
        settingsSync.restore()
        age = AgeStatus.Adult
        pendingSession = true
        publish()
        scope.launch {
            if (settingsSync.refresh(false)) publish()
        }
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
            scope.launch {
                if (settingsSync.refresh(true)) publish()
            }
        } else {
            log("[SESSION] unchanged")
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

    override fun showPhotoReward(
        activity: Activity?,
        customData: String,
        onReward: () -> Unit,
        onDismiss: () -> Unit,
        onUnavailable: () -> Unit,
    ) {
        presentRewarded(activity, customData, onReward, onDismiss, onUnavailable)
    }

    override fun showRewarded(activity: Activity?, onReward: () -> Unit, onDismiss: () -> Unit, onUnavailable: () -> Unit) {
        presentRewarded(activity, null, onReward, onDismiss, onUnavailable)
    }

    private fun presentRewarded(
        activity: Activity?,
        customData: String?,
        onReward: () -> Unit,
        onDismiss: () -> Unit,
        onUnavailable: () -> Unit,
    ) {
        if (!allows()) {
            log("REWARDED_FAILED")
            onUnavailable()
            return
        }
        val ad = rewarded
        val host = activity
        if (ad == null || host == null || !adHostUsable(host.isFinishing, host.isDestroyed)) {
            log("REWARDED_FAILED")
            preloadRewarded()
            onUnavailable()
            return
        }
        var earned = false
        ad.fullScreenContentCallback = object : FullScreenContentCallback() {
            override fun onAdShowedFullScreenContent() {
                log("REWARDED_SHOWN")
            }

            override fun onAdDismissedFullScreenContent() {
                rewarded = null
                preloadRewarded()
                if (earned) {
                    log("REWARDED_COMPLETED")
                    onReward()
                } else {
                    log("REWARDED_DISMISSED")
                    onDismiss()
                }
            }

            override fun onAdFailedToShowFullScreenContent(error: AdError) {
                rewarded = null
                logFailure("REWARDED_SHOW_FAILED", error)
                preloadRewarded()
                onUnavailable()
            }
        }
        if (!customData.isNullOrBlank()) {
            if (accountId.isBlank()) {
                log("REWARDED_FAILED")
                onUnavailable()
                return
            }
            ad.setServerSideVerificationOptions(
                ServerSideVerificationOptions.Builder().setCustomData(customData).setUserId(accountId).build(),
            )
        }
        try {
            ad.show(host) { earned = true }
        } catch (error: RuntimeException) {
            log("REWARDED_FAILED")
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
        if (ad == null || host == null || !adHostUsable(host.isFinishing, host.isDestroyed)) {
            log("INTERSTITIAL_FAILED")
            preloadInterstitial()
            return
        }
        ad.fullScreenContentCallback = object : FullScreenContentCallback() {
            override fun onAdShowedFullScreenContent() {
                log("INTERSTITIAL_SHOWN")
            }

            override fun onAdDismissedFullScreenContent() {
                interstitial = null
                preloadInterstitial()
            }

            override fun onAdFailedToShowFullScreenContent(error: AdError) {
                interstitial = null
                logFailure("INTERSTITIAL_SHOW_FAILED", error)
                preloadInterstitial()
            }
        }
        try {
            ad.show(host)
        } catch (error: RuntimeException) {
            log("INTERSTITIAL_FAILED")
        }
    }

    private fun preloadInterstitial() {
        if (!allows()) {
            return
        }
        log("INTERSTITIAL_REQUEST")
        InterstitialAd.load(context, AdUnits.interstitial(), AdRequest.Builder().build(), object : InterstitialAdLoadCallback() {
            override fun onAdLoaded(ad: InterstitialAd) {
                interstitial = ad
                log("INTERSTITIAL_LOADED")
            }

            override fun onAdFailedToLoad(error: LoadAdError) {
                interstitial = null
                logFailure("INTERSTITIAL_LOAD_FAILED", error)
            }
        })
    }

    private fun preloadRewarded() {
        if (!allows()) {
            return
        }
        log("REWARDED_REQUEST")
        RewardedAd.load(context, AdUnits.rewarded(), AdRequest.Builder().build(), object : RewardedAdLoadCallback() {
            override fun onAdLoaded(ad: RewardedAd) {
                rewarded = ad
                log("REWARDED_LOADED")
            }

            override fun onAdFailedToLoad(error: LoadAdError) {
                rewarded = null
                logFailure("REWARDED_LOAD_FAILED", error)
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
        openSdk()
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
        log("[SESSION] new session #$number")
        if (!step.show) {
            return
        }
        log("[INTERSTITIAL] eligible")
        val host = hostRef?.get()
        val ready = interstitial != null && host != null && adHostUsable(host.isFinishing, host.isDestroyed)
        if (interstitialReadyToShow(step.show, allows(), ready)) {
            showInterstitial(host)
        }
    }

    private fun openSdk() {
        if (initialized || !AdUnits.ready()) {
            log("SDK_INIT_SKIPPED initialized=$initialized unitsReady=${AdUnits.ready()} adsEnabled=${AdsConfig.enabled}")
            publish()
            return
        }
        log("SDK_INIT_START")
        initialized = true
        publish()
        try {
            MobileAds.initialize(context) {
                log("ADS_INITIALIZED")
                preloadInterstitial()
                preloadRewarded()
            }
        } catch (error: RuntimeException) {
            Log.e("YonaBabyAds", "SDK_INIT_FAILED ${error.javaClass.simpleName}: ${error.message}")
            initialized = false
            interstitial = null
            rewarded = null
            publish()
        }
    }

    private fun publish() {
        eligibility.value = AdsEligibility(age, consent, permitted, privacyOptions, initialized, AdsSettingsBook.current)
        val showing = eligibility.value.allows(false)
        log("AGE_STATUS age=${ageStatusLabel(age)}")
        log("CONSENT_STATUS consent=${consentStatusLabel(consent)}")
        log("ADS_ELIGIBILITY premium=false enabled=$showing")
    }

}
