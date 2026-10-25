package com.yonababy.app.analytics

interface AnalyticsSink {
    fun setCollectionEnabled(enabled: Boolean)

    fun logEvent(name: String, params: Map<String, String>)

    fun setUserProperty(name: String, value: String?)
}
