package com.yonababy.app

import com.yonababy.core.watchface.localization.localized

import android.app.Activity
import android.app.Application
import android.app.NotificationChannel
import android.app.NotificationManager
import android.os.Bundle
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.ime
import androidx.compose.ui.platform.LocalDensity
import com.yonababy.app.analytics.Analytics
import com.yonababy.app.feature.ads.AdsRuntime
import com.yonababy.app.logging.CrashLogger
import com.yonababy.app.logging.CrashlyticsDebugGate
import com.yonababy.app.logging.CrashSignals
import com.yonababy.app.logging.FirebaseCrashReporter
import dagger.hilt.android.HiltAndroidApp
import javax.inject.Inject

@HiltAndroidApp
class YonababyApplication : Application() {
    @Inject lateinit var ads: AdsRuntime
    @Inject lateinit var crashes: CrashLogger
    @Inject lateinit var crashReporter: FirebaseCrashReporter
    @Inject lateinit var analytics: Analytics

    var resumedActivities: Int = 0
        private set

    private var startedActivities: Int = 0

    val inForeground: Boolean
        get() = resumedActivities > 0

    override fun onCreate() {
        super.onCreate()
        CrashlyticsDebugGate.apply(this)
        runCatching { crashReporter.install() }
            .onFailure { CrashSignals.startup("reporter") }
        crashes.install()
        analytics.collectionEnabled.value
        runCatching { ads.prepare() }
        registerActivityLifecycleCallbacks(object : ActivityLifecycleCallbacks {
            override fun onActivityResumed(activity: Activity) {
                resumedActivities += 1
            }

            override fun onActivityPaused(activity: Activity) {
                resumedActivities = (resumedActivities - 1).coerceAtLeast(0)
            }

            override fun onActivityCreated(activity: Activity, savedInstanceState: Bundle?) = Unit
            override fun onActivityStarted(activity: Activity) {
                if (startedActivities == 0) {
                    ads.onForeground(activity)
                }
                startedActivities += 1
            }

            override fun onActivityStopped(activity: Activity) {
                startedActivities = (startedActivities - 1).coerceAtLeast(0)
                if (startedActivities == 0) {
                    ads.onBackground()
                }
            }
            override fun onActivitySaveInstanceState(activity: Activity, outState: Bundle) = Unit
            override fun onActivityDestroyed(activity: Activity) = Unit
        })
        val manager = getSystemService(NotificationManager::class.java)
        manager.createNotificationChannel(
            NotificationChannel("NUR_DEFAULT", getString(R.string.notifications), NotificationManager.IMPORTANCE_DEFAULT),
        )
        manager.createNotificationChannel(
            NotificationChannel("NUR_ALERTS_V2", localized("loc_yonababyapplication_yonababy_bildirimleri"), NotificationManager.IMPORTANCE_HIGH),
        )
        manager.createNotificationChannel(
            NotificationChannel("NUR_HIGH_PRIORITY", getString(R.string.important_notifications), NotificationManager.IMPORTANCE_HIGH),
        )
    }
}
