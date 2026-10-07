package com.yonababy.app.feature.ads.page

import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import com.google.android.gms.ads.AdListener
import com.google.android.gms.ads.AdLoader
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.AdSize
import com.google.android.gms.ads.AdView
import com.google.android.gms.ads.LoadAdError
import com.google.android.gms.ads.nativead.NativeAd
import com.google.android.gms.ads.nativead.NativeAdView
import com.yonababy.app.R
import com.yonababy.app.feature.ads.AdsRuntime
import com.yonababy.app.feature.ads.adsLog
import com.yonababy.app.feature.ads.model.AdsConfig
import com.yonababy.app.feature.ads.model.AdUnits

class CardCounter {
    var shown: Int = 0
}

@Composable
fun CountedCard(counter: CardCounter, placement: String, content: @Composable () -> Unit) {
    content()
    counter.shown += 1
    val position = if (placement == "spiritual") AdsConfig.spiritualNativePosition else AdsConfig.homeNativePosition
    if (counter.shown == position) {
        NativeAd(placement)
    }
}

@Composable
private fun adsOpen(): Boolean {
    val runtime = AdsRuntime.current ?: return false
    val gate by runtime.eligibility.collectAsState()
    return gate.allows(premium = false)
}

@Composable
fun BannerAd(modifier: Modifier = Modifier) {
    if (!adsOpen()) {
        return
    }
    AndroidView(
        modifier = modifier.fillMaxWidth(),
        factory = { context ->
            AdView(context).apply {
                visibility = View.GONE
                layoutParams = ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0)
                val width = (context.resources.displayMetrics.widthPixels / context.resources.displayMetrics.density).toInt()
                setAdSize(AdSize.getCurrentOrientationAnchoredAdaptiveBannerAdSize(context, width.coerceAtLeast(320)))
                adUnitId = AdUnits.banner()
                adListener = object : AdListener() {
                    override fun onAdLoaded() {
                        visibility = View.VISIBLE
                        layoutParams = ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
                        adsLog("BANNER_LOADED")
                    }

                    override fun onAdFailedToLoad(error: LoadAdError) {
                        visibility = View.GONE
                        adsLog("BANNER_FAILED")
                    }
                }
                try {
                    loadAd(AdRequest.Builder().build())
                } catch (error: RuntimeException) {
                    adsLog("BANNER_FAILED")
                }
            }
        },
        onRelease = { view -> view.destroy() },
    )
}

@Composable
fun NativeAd(placement: String, modifier: Modifier = Modifier) {
    if (!adsOpen() || placement.isBlank()) {
        return
    }
    val context = LocalContext.current
    var loaded by remember(placement) { mutableStateOf<NativeAd?>(null) }
    DisposableEffect(placement) {
        var current: NativeAd? = null
        val loader = AdLoader.Builder(context, AdUnits.native())
            .forNativeAd { ad ->
                current?.destroy()
                current = ad
                loaded = ad
                adsLog("NATIVE_LOADED")
            }
            .withAdListener(object : AdListener() {
                override fun onAdFailedToLoad(error: LoadAdError) {
                    adsLog("NATIVE_FAILED")
                }
            })
            .build()
        try {
            loader.loadAd(AdRequest.Builder().build())
        } catch (error: RuntimeException) {
            adsLog("NATIVE_FAILED")
        }
        onDispose {
            current?.destroy()
            loaded = null
        }
    }
    val ad = loaded ?: return
    AndroidView(
        modifier = modifier.fillMaxWidth(),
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
