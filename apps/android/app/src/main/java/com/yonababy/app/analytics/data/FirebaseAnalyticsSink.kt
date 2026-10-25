package com.yonababy.app.analytics.data

import android.content.Context
import android.os.Bundle
import com.google.firebase.analytics.FirebaseAnalytics
import com.yonababy.app.analytics.AnalyticsSink
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class FirebaseAnalyticsSink @Inject constructor(
    @ApplicationContext context: Context,
) : AnalyticsSink {
    private val firebase = FirebaseAnalytics.getInstance(context)

    override fun setCollectionEnabled(enabled: Boolean) {
        firebase.setAnalyticsCollectionEnabled(enabled)
    }

    override fun logEvent(name: String, params: Map<String, String>) {
        val bundle = Bundle()
        params.forEach { (key, value) -> bundle.putString(key, value) }
        firebase.logEvent(name, bundle)
    }

    override fun setUserProperty(name: String, value: String?) {
        firebase.setUserProperty(name, value)
    }
}
