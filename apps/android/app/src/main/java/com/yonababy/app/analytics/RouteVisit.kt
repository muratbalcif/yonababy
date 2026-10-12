package com.yonababy.app.analytics

import com.yonababy.app.feature.notification.model.NotificationTarget
import com.yonababy.app.ui.Route

data class RouteVisit(
    val key: String,
    val name: String,
    val screenClass: String,
    val events: List<AnalyticsEvent> = emptyList(),
)

fun routeVisit(route: Route): RouteVisit? = when (route) {
    Route.Loading -> null
    Route.Welcome -> visit("welcome", "Welcome")
    Route.Held -> visit("held", "Held")
    Route.Intro -> visit("intro", "Intro", AnalyticsEvent.OnboardingStarted)
    Route.Guest -> visit("guest", "Guest")
    Route.Login -> visit("login", "Login")
    Route.Register -> visit("register", "Register")
    Route.Forgot -> visit("forgot", "Forgot")
    Route.Date -> visit("pregnancy_setup", "PregnancySetup")
    Route.NoticePrompt -> visit("notice_prompt", "NoticePrompt")
    Route.Home -> visit("home", "Home", AnalyticsEvent.HomeViewed)
    Route.Pregnancy -> visit("pregnancy", "Pregnancy")
    Route.BabyName -> visit("baby_name", "BabyName")
    Route.Content -> visit("content", "Content", AnalyticsEvent.SpiritualJourneyOpened)
    Route.Spirit -> visit("spirit", "Spirit", AnalyticsEvent.SpiritualJourneyOpened)
    Route.Dhikr -> visit("dhikr", "Dhikr")
    Route.Daily -> visit("daily", "Daily", AnalyticsEvent.DailyContentViewed)
    Route.Readings -> visit("readings", "Readings")
    Route.Journal -> visit("journal", "Journal")
    Route.HospitalBag -> visit("hospital_bag", "HospitalBag")
    Route.Prenatal -> visit("prenatal_tests", "PrenatalTests")
    Route.Guide -> visit("pregnancy_guide", "PregnancyGuide")
    Route.Story -> visit("story", "Story")
    Route.Reminders -> visit("reminders", "Reminders")
    Route.Couple -> visit("couple", "Couple")
    Route.Forum -> visit("forum", "Forum", AnalyticsEvent.CommunityOpened)
    Route.Profile -> visit("profile", "Profile")
    Route.ProfileEdit -> visit("profile_edit", "ProfileEdit")
    Route.PregnancyDates -> visit("pregnancy_dates", "PregnancyDates")
    Route.Settings -> visit("settings", "Settings")
    Route.Account -> visit("account", "Account")
    Route.Password -> visit("password", "Password")
    Route.PasswordReset -> visit("password_reset", "PasswordReset")
    Route.Notifications -> visit("notifications", "Notifications")
    Route.Inbox -> visit("inbox", "Inbox")
    Route.AppPreferences -> visit("preferences", "Preferences")
    Route.Privacy -> visit("privacy", "Privacy")
    Route.Support -> visit("support", "Support")
    Route.About -> visit("about", "About")
    Route.Deletion -> visit("deletion", "Deletion")
    Route.Link -> visit("link", "Link")
    is Route.Week -> RouteVisit(
        key = "week:${route.week}",
        name = "week",
        screenClass = "Week",
        events = listOf(AnalyticsEvent.PregnancyWeekViewed),
    )
}

fun notificationTargetName(target: NotificationTarget?): String = when (target) {
    null -> "unknown"
    NotificationTarget.Home, is NotificationTarget.Care -> "home"
    is NotificationTarget.Daily -> "daily"
    is NotificationTarget.Week -> "week"
    is NotificationTarget.Spirit -> "spirit"
    is NotificationTarget.Forum -> "forum"
    NotificationTarget.Inbox -> "inbox"
    NotificationTarget.Subscription -> "subscription"
    NotificationTarget.Profile -> "profile"
    NotificationTarget.Security -> "account"
    NotificationTarget.Couple -> "couple"
}

private fun visit(name: String, screenClass: String, vararg events: AnalyticsEvent): RouteVisit {
    return RouteVisit(name, name, screenClass, events.toList())
}
