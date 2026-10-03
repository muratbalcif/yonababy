package com.yonababy.app.ui

import com.yonababy.app.navigation.TopLevelDestination
import com.yonababy.app.navigation.mainTab as destinationTab
import com.yonababy.app.navigation.shellBackTarget as destinationBack
import com.yonababy.app.navigation.tabRoot as destinationRoot

typealias MainTab = TopLevelDestination

fun Route.mainTab(): MainTab? = destinationTab()

fun tabRoot(current: Route, tab: MainTab): Route? = destinationRoot(current, tab)

fun shellBackTarget(route: Route): Route? = destinationBack(route)
