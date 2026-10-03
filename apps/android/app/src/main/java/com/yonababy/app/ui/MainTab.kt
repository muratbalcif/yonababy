package com.yonababy.app.ui

enum class MainTab(val label: String) {
    Home("Ana Sayfa"),
    Pregnancy("Gebelik"),
    Content("İçerikler"),
    Community("Topluluk"),
    Profile("Profil"),
}

fun Route.mainTab(): MainTab? = when (this) {
    Route.Home -> MainTab.Home
    Route.Pregnancy, is Route.Week -> MainTab.Pregnancy
    Route.Content, Route.Spirit, Route.Daily, Route.Journal -> MainTab.Content
    Route.Forum -> MainTab.Community
    Route.Profile, Route.ProfileEdit, Route.PregnancyDates, Route.Settings, Route.Account, Route.Password, Route.PasswordReset,
    Route.Notifications, Route.AppPreferences, Route.Privacy, Route.Support, Route.About,
    Route.Deletion, Route.Link, Route.Reminders, Route.Couple -> MainTab.Profile
    else -> null
}

fun tabRoot(current: Route, tab: MainTab): Route? {
    if (current.mainTab() == tab) return null
    return when (tab) {
        MainTab.Home -> Route.Home
        MainTab.Pregnancy -> Route.Pregnancy
        MainTab.Content -> Route.Content
        MainTab.Community -> Route.Forum
        MainTab.Profile -> Route.Profile
    }
}

fun shellBackTarget(route: Route): Route? = when (route) {
    Route.Pregnancy, Route.Content, Route.Profile -> Route.Home
    is Route.Week -> Route.Pregnancy
    Route.Spirit, Route.Daily, Route.Journal -> Route.Content
    Route.Settings, Route.ProfileEdit, Route.PregnancyDates -> Route.Profile
    Route.Account, Route.Notifications, Route.AppPreferences, Route.Privacy, Route.Support, Route.About -> Route.Settings
    Route.Password, Route.PasswordReset, Route.Deletion, Route.Link -> Route.Account
    Route.Link -> Route.Account
    Route.Reminders -> Route.Notifications
    Route.Couple -> Route.Profile
    else -> null
}
