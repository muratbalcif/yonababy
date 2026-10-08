package com.yonababy.app.analytics.data

import android.content.Context
import com.yonababy.app.analytics.AnalyticsConsent
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class PreferencesAnalyticsConsent @Inject constructor(
    @ApplicationContext context: Context,
) : AnalyticsConsent {
    private val prefs = context.getSharedPreferences("yonababy.analytics", Context.MODE_PRIVATE)

    override fun read(): Boolean = prefs.getBoolean("enabled", false)

    override fun write(enabled: Boolean) {
        prefs.edit().putBoolean("enabled", enabled).apply()
    }
}
