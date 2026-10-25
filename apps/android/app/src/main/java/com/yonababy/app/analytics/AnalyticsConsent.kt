package com.yonababy.app.analytics

interface AnalyticsConsent {
    fun read(): Boolean

    fun write(enabled: Boolean)
}
