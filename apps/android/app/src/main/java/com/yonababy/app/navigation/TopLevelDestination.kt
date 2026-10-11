package com.yonababy.app.navigation

import com.yonababy.app.ui.Route

enum class TopLevelDestination(val label: String) {
    Home("Ana Sayfa"),
    Pregnancy("Bebeğim"),
    Content("Manevi"),
    Community("Topluluk"),
    Profile("Profil"),
}

fun Route.mainTab(): TopLevelDestination? = when (this) {
    Route.Home, Route.Readings, Route.Story -> TopLevelDestination.Home
    Route.Pregnancy, Route.BabyName, is Route.Week -> TopLevelDestination.Pregnancy
    Route.Content, Route.Spirit, Route.Dhikr, Route.Daily, Route.Journal -> TopLevelDestination.Content
    Route.HospitalBag, Route.Prenatal -> null
    Route.Forum -> TopLevelDestination.Community
    Route.Profile, Route.ProfileEdit, Route.PregnancyDates, Route.Settings, Route.Account,
    Route.Password, Route.PasswordReset, Route.Notifications, Route.Inbox, Route.AppPreferences,
    Route.Privacy, Route.Support, Route.About, Route.Deletion, Route.Link,
    Route.Reminders, Route.Couple -> TopLevelDestination.Profile
    else -> null
}

fun activeTab(route: Route, dailyOrigin: Route? = null, bagOrigin: Route? = null, prenatalOrigin: Route? = null): TopLevelDestination? {
    if (route == Route.Daily) return dailyOrigin?.mainTab() ?: TopLevelDestination.Content
    if (route == Route.HospitalBag) return bagOrigin?.mainTab() ?: TopLevelDestination.Home
    if (route == Route.Prenatal) return prenatalOrigin?.mainTab() ?: TopLevelDestination.Home
    return route.mainTab()
}

fun tabRoot(current: Route, tab: TopLevelDestination, dailyOrigin: Route? = null, bagOrigin: Route? = null, prenatalOrigin: Route? = null): Route? {
    if (activeTab(current, dailyOrigin, bagOrigin, prenatalOrigin) == tab) return null
    return when (tab) {
        TopLevelDestination.Home -> Route.Home
        TopLevelDestination.Pregnancy -> Route.Pregnancy
        TopLevelDestination.Content -> Route.Content
        TopLevelDestination.Community -> Route.Forum
        TopLevelDestination.Profile -> Route.Profile
    }
}

fun routeMemoryKey(route: Route): String = when (route) {
    is Route.Week -> "week:${route.week}"
    else -> route::class.simpleName ?: route.toString()
}

fun shellBackTarget(route: Route): Route? = when (route) {
    Route.Pregnancy, Route.Content, Route.Spirit, Route.Profile, Route.Readings, Route.Story -> Route.Home
    is Route.Week, Route.BabyName -> Route.Home
    Route.Daily, Route.Journal -> Route.Content
    Route.Dhikr -> Route.Spirit
    Route.Settings, Route.ProfileEdit, Route.PregnancyDates -> Route.Profile
    Route.Inbox -> Route.Notifications
    Route.Account, Route.Notifications, Route.AppPreferences, Route.Privacy,
    Route.Support, Route.About -> Route.Settings
    Route.Password, Route.PasswordReset, Route.Deletion, Route.Link -> Route.Account
    Route.Reminders -> Route.Notifications
    Route.Couple -> Route.Profile
    else -> null
}
