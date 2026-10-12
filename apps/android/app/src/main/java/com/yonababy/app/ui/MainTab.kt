package com.yonababy.app.ui

import com.yonababy.app.navigation.TopLevelDestination
import com.yonababy.app.navigation.activeTab as destinationActiveTab
import com.yonababy.app.navigation.mainTab as destinationTab
import com.yonababy.app.navigation.shellBackTarget as destinationBack
import com.yonababy.app.navigation.tabRoot as destinationRoot

typealias MainTab = TopLevelDestination

fun Route.mainTab(): MainTab? = destinationTab()

fun activeTab(route: Route, dailyOrigin: Route? = null, bagOrigin: Route? = null, prenatalOrigin: Route? = null, guideOrigin: Route? = null): MainTab? = destinationActiveTab(route, dailyOrigin, bagOrigin, prenatalOrigin, guideOrigin)

fun tabRoot(current: Route, tab: MainTab, dailyOrigin: Route? = null, bagOrigin: Route? = null, prenatalOrigin: Route? = null, guideOrigin: Route? = null): Route? = destinationRoot(current, tab, dailyOrigin, bagOrigin, prenatalOrigin, guideOrigin)

fun shellBackTarget(route: Route): Route? = destinationBack(route)
