package com.yonababy.app.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

fun routeTitle(route: Route): String = when (route) {
    Route.Home -> "yonababy"
    Route.Pregnancy -> "Gebelik"
    is Route.Week -> "${route.week}. hafta"
    Route.Content -> "İçerikler"
    Route.Spirit -> "Manevi yolculuk"
    Route.Daily -> "Günün içeriği"
    Route.Journal -> "Anı defteri"
    Route.Forum -> "Topluluk"
    Route.Profile -> "Profil"
    Route.ProfileEdit -> "Profili düzenle"
    Route.PregnancyDates -> "Gebelik bilgileri"
    Route.Settings -> "Ayarlar"
    Route.Account -> "Hesap ve güvenlik"
    Route.Password -> "Parola değiştir"
    Route.PasswordReset -> "Parola sıfırlama"
    Route.Notifications -> "Bildirimler"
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
    Route.Home, Route.Spirit, Route.Journal, Route.Forum, Route.Reminders -> false
    else -> route.mainTab() != null
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ScreenToolbar(title: String, onBack: (() -> Unit)? = null, inset: Boolean = true) {
    TopAppBar(
        title = {
            Text(
                title,
                color = Ink,
                fontSize = 20.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        },
        navigationIcon = {
            if (onBack != null) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Geri", tint = DeepFuchsia)
                }
            }
        },
        windowInsets = if (inset) TopAppBarDefaults.windowInsets else WindowInsets(0, 0, 0, 0),
        colors = TopAppBarDefaults.topAppBarColors(
            containerColor = Cream,
            titleContentColor = Ink,
            navigationIconContentColor = DeepFuchsia,
        ),
    )
}

@Composable
fun MenuRow(label: String, enabled: Boolean = true, onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        enabled = enabled,
        shape = RoundedCornerShape(16.dp),
        color = White,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            Modifier.padding(horizontal = 16.dp, vertical = 16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(label, color = if (enabled) Ink else MutedInk, fontSize = 16.sp)
            Text("›", color = DeepFuchsia, fontSize = 22.sp)
        }
    }
}
