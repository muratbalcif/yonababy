package com.yonababy.app.ui

import com.yonababy.core.watchface.localization.localized

import androidx.compose.runtime.Composable
import com.yonababy.core.designsystem.component.MenuRow as DesignMenuRow
import com.yonababy.core.designsystem.component.ScreenToolbar as DesignScreenToolbar

fun routeTitle(route: Route): String = when (route) {
    Route.Home -> "yonababy"
    Route.Pregnancy -> localized("loc_screenchrome_gebelik")
    is Route.Week -> localized("loc_screenchrome_hafta", route.week)
    Route.Content -> localized("loc_screenchrome_icerikler")
    Route.Spirit -> localized("spiritual_journey_label")
    Route.Dhikr -> localized("dhikr_counter")
    Route.Daily -> localized("todays_reading")
    Route.Readings -> localized("readings_today")
    Route.Journal -> localized("memory_book")
    Route.HospitalBag -> localized("hospital_bag_title")
    Route.Guide -> localized("guide_title")
    Route.Prenatal -> localized("prenatal_title")
    Route.Story -> localized("loc_screenchrome_benim_hamilelik_hikayem")
    Route.Forum -> localized("community")
    Route.Profile -> localized("loc_screenchrome_profil")
    Route.ProfileEdit -> localized("edit_profile")
    Route.PregnancyDates -> localized("loc_screenchrome_gebelik_bilgileri")
    Route.Settings -> localized("settings")
    Route.Account -> localized("account_security")
    Route.Password -> localized("change_password")
    Route.PasswordReset -> localized("password_reset")
    Route.Notifications -> localized("notifications")
    Route.Inbox -> localized("notifications")
    Route.AppPreferences -> localized("app_preferences")
    Route.Privacy -> localized("privacy")
    Route.Support -> localized("help_support")
    Route.About -> localized("about")
    Route.Deletion -> localized("loc_screenchrome_hesap_silme")
    Route.Link -> localized("loc_screenchrome_hesap_baglama")
    Route.Reminders -> localized("reminders")
    Route.Couple -> localized("loc_screenchrome_es_paylasimi")
    else -> ""
}

fun showsShellToolbar(route: Route): Boolean = when (route) {
    Route.Home, Route.Content, is Route.Week, Route.Spirit, Route.Dhikr, Route.Journal, Route.Story, Route.Forum, Route.Reminders, Route.BabyName, Route.Readings, Route.Inbox, Route.Daily, Route.HospitalBag, Route.Prenatal, Route.Guide -> false
    else -> route.mainTab() != null
}

@Composable
fun ScreenToolbar(
    title: String,
    onBack: (() -> Unit)? = null,
    inset: Boolean = true,
    actions: @Composable () -> Unit = {},
) = DesignScreenToolbar(title, onBack, inset, actions)

@Composable
fun MenuRow(label: String, enabled: Boolean = true, onClick: () -> Unit) =
    DesignMenuRow(label, enabled, onClick)
