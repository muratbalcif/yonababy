package com.yonababy.app.navigation

import com.yonababy.core.watchface.localization.localized

import com.yonababy.app.ui.Route

enum class TopLevelDestination(private val labelKey: String) {
    Home("loc_topleveldestination_ana_sayfa"),
    Pregnancy("my_baby"),
    Content("loc_topleveldestination_manevi"),
    Community("community"),
    Profile("loc_screenchrome_profil");

    val label: String get() = localized(labelKey)
}

fun Route.mainTab(): TopLevelDestination? = when (this) {
    Route.Home, Route.Readings, Route.Story, Route.Journal -> TopLevelDestination.Home
    Route.Pregnancy, Route.BabyName, is Route.Week -> TopLevelDestination.Pregnancy
    Route.Content, Route.Spirit, Route.Dhikr, Route.Daily -> TopLevelDestination.Content
    Route.HospitalBag, Route.Prenatal, Route.Guide -> null
    Route.Forum -> TopLevelDestination.Community
    Route.Profile, Route.ProfileEdit, Route.PregnancyDates, Route.Settings, Route.Account,
    Route.Password, Route.PasswordReset, Route.Notifications, Route.Inbox, Route.AppPreferences,
    Route.Privacy, Route.Support, Route.About, Route.Deletion, Route.Link,
    Route.Reminders, Route.Couple -> TopLevelDestination.Profile
    else -> null
}

fun activeTab(route: Route, dailyOrigin: Route? = null, bagOrigin: Route? = null, prenatalOrigin: Route? = null, guideOrigin: Route? = null, journalOrigin: Route? = null): TopLevelDestination? {
    if (route == Route.Journal) return journalOrigin?.mainTab() ?: TopLevelDestination.Home
    if (route == Route.Daily) return dailyOrigin?.mainTab() ?: TopLevelDestination.Content
    if (route == Route.HospitalBag) return bagOrigin?.mainTab() ?: TopLevelDestination.Home
    if (route == Route.Prenatal) return prenatalOrigin?.mainTab() ?: TopLevelDestination.Home
    if (route == Route.Guide) return tabOf(guideOrigin, bagOrigin, prenatalOrigin)
    return route.mainTab()
}

private fun tabOf(origin: Route?, bagOrigin: Route?, prenatalOrigin: Route?): TopLevelDestination {
    return when (origin) {
        Route.Prenatal -> prenatalOrigin?.mainTab() ?: TopLevelDestination.Home
        Route.HospitalBag -> bagOrigin?.mainTab() ?: TopLevelDestination.Home
        null -> TopLevelDestination.Home
        else -> origin.mainTab() ?: TopLevelDestination.Home
    }
}

fun tabRoot(current: Route, tab: TopLevelDestination, dailyOrigin: Route? = null, bagOrigin: Route? = null, prenatalOrigin: Route? = null, guideOrigin: Route? = null, journalOrigin: Route? = null): Route? {
    if (activeTab(current, dailyOrigin, bagOrigin, prenatalOrigin, guideOrigin, journalOrigin) == tab) return null
    return when (tab) {
        TopLevelDestination.Home -> Route.Home
        TopLevelDestination.Pregnancy -> Route.Pregnancy
        TopLevelDestination.Content -> Route.Content
        TopLevelDestination.Community -> Route.Forum
        TopLevelDestination.Profile -> Route.Profile
    }
}

fun routeMemoryKey(route: Route): String = when (route) {
    // Haftalar tek sayfadır; sekme seçimi ve geçişler hafta değişince kaybolmaz.
    is Route.Week -> "week"
    else -> route::class.simpleName ?: route.toString()
}

fun shellBackTarget(route: Route): Route? = when (route) {
    Route.Pregnancy, Route.Content, Route.Spirit, Route.Profile, Route.Readings, Route.Story -> Route.Home
    is Route.Week, Route.BabyName -> Route.Home
    Route.Daily -> Route.Content
    Route.Journal -> Route.Home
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
