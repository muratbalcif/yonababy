package com.yonababy.app.feature.ads

import android.util.Log
import com.yonababy.app.BuildConfig

fun adsLog(event: String) {
    if (BuildConfig.DEBUG) {
        Log.i("ADS", event)
    }
}
