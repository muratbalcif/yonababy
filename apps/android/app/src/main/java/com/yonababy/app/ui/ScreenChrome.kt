package com.yonababy.app.ui

import androidx.compose.runtime.Composable
import com.yonababy.core.designsystem.component.MenuRow as DesignMenuRow
import com.yonababy.core.designsystem.component.ScreenToolbar as DesignScreenToolbar

fun routeTitle(route: Route): String = when (route) {
    Route.Home -> "yonababy"
    Route.Pregnancy -> "Gebelik"
    is Route.Week -> "${route.week}. hafta"
    Route.Content -> "İçerikler"
    Route.Spirit -> "Manevi yolculuk"
    Route.Dhikr -> "Zikirmatik"
    Route.Daily -> "Günün içeriği"
    Route.Readings -> "Günün İçerikleri"
    Route.Journal -> "Anı defteri"
    Route.HospitalBag -> "Doğum Çantam"
    Route.Guide -> "Gebelik Rehberi"
    Route.Prenatal -> "Tahlil ve Kontrollerim"
    Route.Story -> "Benim Hamilelik Hikâyem"
    Route.Forum -> "Topluluk"
    Route.Profile -> "Profil"
    Route.ProfileEdit -> "Profili düzenle"
    Route.PregnancyDates -> "Gebelik bilgileri"
    Route.Settings -> "Ayarlar"
    Route.Account -> "Hesap ve güvenlik"
    Route.Password -> "Parola değiştir"
    Route.PasswordReset -> "Parola sıfırlama"
    Route.Notifications -> "Bildirimler"
    Route.Inbox -> "Bildirimler"
    Route.AppPreferences -> "Uygulama tercihleri"
    Route.Privacy -> "Gizlilik"
    Route.Support -> "Yardım ve destek"
    Route.About -> "Hakkında"
    Route.Deletion -> "Hesap silme"
    Route.Link -> "Hesap bağlama"
    Route.Reminders -> "Hatırlatmalar"
    Route.Couple -> "Eş paylaşımı"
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
