package com.yonababy.app.analytics

import com.yonababy.app.feature.notification.model.NotificationTarget
import com.yonababy.app.ui.Route
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AnalyticsTest {
    @Test
    fun screenViewIsEmittedOnceUntilTheRouteChanges() {
        val recorded = RecordingAnalytics()
        val routes = RouteAnalytics(recorded)
        routes.onRoute(Route.Home)
        routes.onRoute(Route.Home)
        assertEquals(listOf("home"), recorded.screens.map { it.first })
        assertEquals(listOf("home_viewed"), recorded.events.map { it.name })
    }

    @Test
    fun guestJourneyKeepsEventOrderWithoutASecondScreenView() {
        val recorded = RecordingAnalytics()
        val routes = RouteAnalytics(recorded)
        routes.onRoute(Route.Welcome)
        routes.onRoute(Route.Welcome)
        routes.onRoute(Route.Intro)
        routes.onRoute(Route.Guest)
        routes.onRoute(Route.Home)
        assertEquals(
            listOf("screen_view", "screen_view", "onboarding_started", "screen_view", "screen_view", "home_viewed"),
            recorded.order,
        )
    }

    @Test
    fun weekViewsDoNotSendTheWeekNumber() {
        val recorded = RecordingAnalytics()
        val routes = RouteAnalytics(recorded)
        routes.onRoute(Route.Week(4))
        routes.onRoute(Route.Week(4))
        routes.onRoute(Route.Week(12))
        assertEquals(listOf("week", "week"), recorded.screens.map { it.first })
        assertTrue(recorded.events.all { it.name == "pregnancy_week_viewed" && it.params.isEmpty() })
        assertFalse(recorded.order.joinToString().contains("4"))
        assertFalse(recorded.order.joinToString().contains("12"))
    }

    @Test
    fun collectionStaysOffUntilConsentAndDropsSensitiveParams() {
        val sink = RecordingSink()
        val consent = MemoryConsent()
        val manager = AnalyticsManager(sink, consent)
        manager.track(AnalyticsEvent.HomeViewed)
        manager.screen("home", "Home")
        assertTrue(sink.events.isEmpty())
        manager.setCollectionEnabled(true)
        manager.track(AnalyticsEvent.HomeViewed)
        manager.track(AnalyticsEvent.FlowFailed("login", "offline"))
        assertEquals(listOf("home_viewed", "flow_failed"), sink.events.map { it.first })
        assertEquals(
            mapOf("flow" to "login"),
            analyticsParams(mapOf("flow" to "login", "email" to "ada@example.com", "query" to "secret")),
        )
        assertTrue(consent.read())
        manager.setCollectionEnabled(false)
        manager.track(AnalyticsEvent.LoginCompleted)
        assertEquals(2, sink.events.size)
    }

    @Test
    fun notificationTargetOmitsIdsAndAccountKindStaysAnonymous() {
        assertEquals("forum", notificationTargetName(NotificationTarget.Forum("topic-id", "reply-id")))
        assertEquals("week", notificationTargetName(NotificationTarget.Week(20)))
        assertEquals("guest", accountKind("guest"))
        assertEquals("member", accountKind("active"))
        assertEquals(null, accountKind(""))
    }
}

private class RecordingAnalytics : Analytics {
    override val collectionEnabled: StateFlow<Boolean> = MutableStateFlow(true)
    val screens = mutableListOf<Pair<String, String>>()
    val events = mutableListOf<AnalyticsEvent>()
    val order = mutableListOf<String>()

    override fun setCollectionEnabled(enabled: Boolean) = Unit

    override fun screen(name: String, screenClass: String) {
        screens += name to screenClass
        order += "screen_view"
    }

    override fun track(event: AnalyticsEvent) {
        events += event
        order += event.name
    }

    override fun setAccountKind(kind: String?) = Unit
}

private class RecordingSink : AnalyticsSink {
    val events = mutableListOf<Pair<String, Map<String, String>>>()
    override fun setCollectionEnabled(enabled: Boolean) = Unit
    override fun logEvent(name: String, params: Map<String, String>) {
        events += name to params
    }
    override fun setUserProperty(name: String, value: String?) = Unit
}

private class MemoryConsent : AnalyticsConsent {
    private var enabled = false
    override fun read(): Boolean = enabled
    override fun write(enabled: Boolean) {
        this.enabled = enabled
    }
}
