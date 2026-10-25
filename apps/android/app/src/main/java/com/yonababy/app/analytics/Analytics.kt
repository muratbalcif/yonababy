package com.yonababy.app.analytics

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

interface Analytics {
    val collectionEnabled: StateFlow<Boolean>

    fun setCollectionEnabled(enabled: Boolean)

    fun screen(name: String, screenClass: String)

    fun track(event: AnalyticsEvent)

    fun setAccountKind(kind: String?)
}

object NoOpAnalytics : Analytics {
    override val collectionEnabled: StateFlow<Boolean> = MutableStateFlow(false)

    override fun setCollectionEnabled(enabled: Boolean) = Unit

    override fun screen(name: String, screenClass: String) = Unit

    override fun track(event: AnalyticsEvent) = Unit

    override fun setAccountKind(kind: String?) = Unit
}
