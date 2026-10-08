package com.yonababy.app.analytics

import com.yonababy.app.ui.Route
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class RouteAnalytics @Inject constructor(
    private val analytics: Analytics,
) {
    private var lastKey: String? = null

    fun onRoute(route: Route) {
        val visit = routeVisit(route) ?: return
        if (visit.key == lastKey) {
            return
        }
        lastKey = visit.key
        runCatching {
            analytics.screen(visit.name, visit.screenClass)
            visit.events.forEach { analytics.track(it) }
        }
    }
}
