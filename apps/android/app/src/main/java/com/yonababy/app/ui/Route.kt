package com.yonababy.app.ui

sealed interface Route {
    data object Loading : Route
    data object Welcome : Route
    data object Held : Route
    data object Intro : Route
    data object Guest : Route
    data object Login : Route
    data object Register : Route
    data object Forgot : Route
    data object Date : Route
    data object NoticePrompt : Route
    data object Home : Route
    data object Pregnancy : Route
    data object BabyName : Route
    data object Content : Route
    data object Profile : Route
    data object ProfileEdit : Route
    data object PregnancyDates : Route
    data object Settings : Route
    data object Account : Route
    data object Password : Route
    data object PasswordReset : Route
    data object Notifications : Route
    data object Inbox : Route
    data object AppPreferences : Route
    data object Privacy : Route
    data object Support : Route
    data object About : Route
    data object Deletion : Route
    data object Link : Route
    data object Spirit : Route
    data object Dhikr : Route
    data object Daily : Route
    data object Readings : Route
    data object Journal : Route
    data object HospitalBag : Route
    data object Prenatal : Route
    data object Guide : Route
    data object Story : Route
    data object Reminders : Route
    data object Couple : Route
    data object Forum : Route
    data class Week(val week: Int) : Route
}

fun loadsDailyCatalog(route: Route): Boolean = route == Route.Daily || route == Route.Readings
