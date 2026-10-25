package com.yonababy.app.analytics

import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

@Singleton
class AnalyticsManager @Inject constructor(
    private val sink: AnalyticsSink,
    private val consent: AnalyticsConsent,
) : Analytics {
    private val enabled = MutableStateFlow(false)
    override val collectionEnabled: StateFlow<Boolean> = enabled

    init {
        val allowed = runCatching { consent.read() }.getOrDefault(false)
        enabled.value = allowed
        runCatching { sink.setCollectionEnabled(allowed) }
    }

    override fun setCollectionEnabled(enabled: Boolean) {
        runCatching { consent.write(enabled) }
        this.enabled.value = enabled
        runCatching { sink.setCollectionEnabled(enabled) }
    }

    override fun screen(name: String, screenClass: String) {
        log("screen_view", mapOf("screen_name" to name, "screen_class" to screenClass))
    }

    override fun track(event: AnalyticsEvent) {
        log(event.name, event.params)
    }

    override fun setAccountKind(kind: String?) {
        val value = when (kind) {
            "guest", "member" -> kind
            else -> null
        }
        if (!enabled.value) {
            return
        }
        runCatching { sink.setUserProperty("account_kind", value) }
    }

    private fun log(name: String, params: Map<String, String>) {
        if (!enabled.value) {
            return
        }
        val event = analyticsEventName(name) ?: return
        runCatching { sink.logEvent(event, analyticsParams(params)) }
    }
}
