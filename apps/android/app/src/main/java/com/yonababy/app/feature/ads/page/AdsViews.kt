package com.yonababy.app.feature.ads.page

import android.app.Activity
import android.util.Log
import androidx.lifecycle.DefaultLifecycleObserver
import androidx.lifecycle.LifecycleOwner
import java.util.WeakHashMap
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.ui.unit.dp
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import com.yonababy.app.logging.LogTags
import com.yonababy.app.logging.rememberAppLogger
import com.google.android.gms.ads.AdListener
import com.google.android.gms.ads.AdLoader
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.AdSize
import com.google.android.gms.ads.AdView
import com.google.android.gms.ads.LoadAdError
import com.google.android.gms.ads.nativead.NativeAd
import com.google.android.gms.ads.nativead.NativeAdView
import com.yonababy.app.R
import com.yonababy.app.feature.ads.model.AdUnits
import com.yonababy.app.feature.ads.model.AdsSettings
import com.yonababy.app.feature.ads.model.nativeAfterShown

// Retain native ad data across tab compositions, but never beyond the Activity lifecycle.
private object SessionAdCache {
    private const val NATIVE_TTL_MS = 30 * 60 * 1000L
    private data class NativeEntry(val ad: NativeAd, val loadedAt: Long)
    private val natives = WeakHashMap<Activity, MutableMap<String, NativeEntry>>()
    private val observed = WeakHashMap<Activity, Boolean>()
    private val loading = WeakHashMap<Activity, MutableSet<String>>()

    fun observe(activity: Activity) {
        if (observed.put(activity, true) != null) return
        (activity as? LifecycleOwner)?.lifecycle?.addObserver(object : DefaultLifecycleObserver {
            override fun onDestroy(owner: LifecycleOwner) {
                natives.remove(activity)?.values?.forEach { it.ad.destroy() }
                loading.remove(activity)
                observed.remove(activity)
                owner.lifecycle.removeObserver(this)
            }
        })
    }

    fun native(activity: Activity, placement: String): NativeAd? {
        val entries = natives[activity] ?: return null
        val entry = entries[placement] ?: return null
        if (System.currentTimeMillis() - entry.loadedAt < NATIVE_TTL_MS) return entry.ad
        entries.remove(placement)?.ad?.destroy()
        return null
    }

    fun beginLoad(activity: Activity, placement: String): Boolean {
        observe(activity)
        return loading.getOrPut(activity) { mutableSetOf() }.add(placement)
    }

    fun finishLoad(activity: Activity, placement: String, ad: NativeAd?) {
        loading[activity]?.remove(placement)
        if (activity.isFinishing || activity.isDestroyed) {
            ad?.destroy()
            return
        }
        if (ad != null) {
            natives.getOrPut(activity) { mutableMapOf() }.put(
                placement, NativeEntry(ad, System.currentTimeMillis())
            )?.ad?.destroy()
        }
    }

    fun clear(activity: Activity) {
        natives.remove(activity)?.values?.forEach { it.ad.destroy() }
        loading.remove(activity)
    }
}

class CardCounter {
    var shown: Int = 0
}

val LocalAdsOpen = compositionLocalOf { false }
val LocalAdsSettings = compositionLocalOf { AdsSettings() }

@Composable
fun CountedCard(counter: CardCounter, placement: String, content: @Composable () -> Unit) {
    val settings = LocalAdsSettings.current
    content()
    counter.shown += 1
    if (nativeAfterShown(counter.shown, placement, settings)) {
        NativeAd(placement)
    }
}

@Composable
private fun adsOpen(): Boolean = LocalAdsOpen.current

@Composable
fun BannerAd(modifier: Modifier = Modifier) {
    if (!adsOpen()) {
        return
    }
    val logger = rememberAppLogger()
    val activity = LocalContext.current as? Activity ?: return
    val orientation = LocalConfiguration.current.orientation
    BoxWithConstraints(modifier = modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
        // Use the actual slot, including parent padding and split-screen constraints.
        // Keep the 320 dp minimum without forcing a wider ad into a narrow window.
        val width = maxWidth.value.toInt()
        if (width < 320 || !constraints.hasBoundedWidth) return@BoxWithConstraints
        key(activity, width, orientation) {
            AndroidView(
                modifier = Modifier.fillMaxWidth(),
                factory = { context ->
                    // Each slot and size owns its View; a resized window releases the old ad.
                    AdView(activity).apply {
                        visibility = View.GONE
                        layoutParams = ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0)
                        setAdSize(AdSize.getCurrentOrientationAnchoredAdaptiveBannerAdSize(context, width))
                        adUnitId = AdUnits.banner()
                        adListener = object : AdListener() {
                            override fun onAdLoaded() {
                                visibility = View.VISIBLE
                                // Gap keeps the banner off adjacent tappable UI (nav bar, list items); only once an ad exists.
                                val gap = (12 * resources.displayMetrics.density).toInt()
                                setPadding(0, gap, 0, gap)
                                layoutParams = ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
                                logger.debug(LogTags.ADS, "BANNER_LOADED")
                                Log.i("YonaBabyAds", "BANNER_LOADED")
                            }

                            override fun onAdFailedToLoad(error: LoadAdError) {
                                visibility = View.GONE
                                Log.e("YonaBabyAds", "BANNER_LOAD_FAILED code=${error.code} domain=${error.domain} message=${error.message}")
                            }
                        }
                        try {
                            Log.i("YonaBabyAds", "BANNER_REQUEST")
                            loadAd(AdRequest.Builder().build())
                        } catch (error: RuntimeException) {
                            Log.e("YonaBabyAds", "BANNER_REQUEST_EXCEPTION ${error.javaClass.simpleName}: ${error.message}")
                        }
                    }
                },
                onRelease = { view ->
                    view.adListener = object : AdListener() {}
                    view.destroy()
                },
            )
        }
    }
}

@Composable
fun NativeAd(placement: String, modifier: Modifier = Modifier) {
    if (!adsOpen() || placement.isBlank()) {
        return
    }
    val context = LocalContext.current
    val logger = rememberAppLogger()
    val activity = context as? Activity ?: return
    var loaded by remember(activity, placement) { mutableStateOf(SessionAdCache.native(activity, placement)) }
    DisposableEffect(activity, placement) {
        val bannerId = when(placement){
            "spiritual" -> AdUnits.spiritualNative()
            "baby" -> AdUnits.babyNative()
            "home"-> AdUnits.homeNative()
            "forum"-> AdUnits.forumBannerNative()
            "profile"-> AdUnits.profileNative()
            else -> AdUnits.homeNative()
        }
        val cached = SessionAdCache.native(activity, placement)
        if (cached != null) {
            loaded = cached
        } else if (SessionAdCache.beginLoad(activity, placement)) {
            val loader = AdLoader.Builder(context, bannerId)
                .forNativeAd { ad ->
                    SessionAdCache.finishLoad(activity, placement, ad)
                    if (!activity.isDestroyed && !activity.isFinishing) {
                        loaded = ad
                        logger.debug(LogTags.ADS, "NATIVE_LOADED")
                        Log.i("YonaBabyAds", "NATIVE_LOADED placement=$placement")
                    }
                }
                .withAdListener(object : AdListener() {
                    override fun onAdFailedToLoad(error: LoadAdError) {
                        SessionAdCache.finishLoad(activity, placement, null)
                        Log.e("YonaBabyAds", "NATIVE_LOAD_FAILED placement=$placement code=${error.code} domain=${error.domain} message=${error.message}")
                    }
                }).build()
            try {
                Log.i("YonaBabyAds", "NATIVE_REQUEST placement=$placement")
                loader.loadAd(AdRequest.Builder().build())
            } catch (error: RuntimeException) {
                SessionAdCache.finishLoad(activity, placement, null)
                Log.e("YonaBabyAds", "NATIVE_REQUEST_EXCEPTION placement=$placement ${error.javaClass.simpleName}: ${error.message}")
            }
        }
        onDispose { /* The Activity owns the cached ad, not this tab. */ }
    }
    val ad = loaded ?: return
    // Spacing keeps the ad card visually separated from neighbouring tappable cards.
    AndroidView(
        modifier = modifier.fillMaxWidth().padding(vertical = 12.dp),
        factory = { host ->
            val view = android.view.LayoutInflater.from(host).inflate(R.layout.ad_native, null) as NativeAdView
            bind(view, ad)
            view
        },
        update = { view -> bind(view, ad) },
    )
}

private fun bind(view: NativeAdView, ad: NativeAd) {
    val headline = view.findViewById<TextView>(R.id.ad_headline)
    val body = view.findViewById<TextView>(R.id.ad_body)
    headline.text = ad.headline
    body.text = ad.body
    view.headlineView = headline
    view.bodyView = body
    view.setNativeAd(ad)
}
