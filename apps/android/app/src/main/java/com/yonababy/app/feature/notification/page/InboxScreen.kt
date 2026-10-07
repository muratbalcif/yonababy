package com.yonababy.app.feature.notification.page

import android.Manifest
import android.content.Intent
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.core.app.NotificationManagerCompat
import com.yonababy.app.feature.notification.model.nextNoticeStep
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.yonababy.app.feature.notification.viewmodel.NotificationViewModel
import com.yonababy.app.ui.ErrorRed
import com.yonababy.app.ui.Ink
import com.yonababy.app.ui.MutedInk
import com.yonababy.app.ui.SecondaryButton

private val switches = listOf(
    "push" to "Bildirimler",
    "WEEKLY_PREGNANCY" to "Haftalık gebelik",
    "SPIRITUAL" to "Manevi yolculuk",
    "CARE" to "Bakım",
    "FORUM_REPLY" to "Forum cevapları",
    "FORUM_MENTION" to "Bahsetmeler",
    "FORUM_FOLLOWING" to "Takip edilen konular",
    "FORUM_LIKE" to "Beğeniler",
    "SUBSCRIPTION" to "Abonelik",
    "SYSTEM" to "Sistem",
)

@Composable
fun NotificationInboxScreen(model: NotificationViewModel, onOpen: (String) -> Boolean) {
    val state by model.state.collectAsState()
    LaunchedEffect(Unit) { model.open() }
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            SecondaryButton("Tümü") { model.showUnread(false) }
            SecondaryButton("Okunmamış") { model.showUnread(true) }
        }
        SecondaryButton("Tümünü okundu işaretle") { model.markAll() }
        if (state.loading) {
            Text("Yükleniyor.", color = MutedInk, fontSize = 16.sp)
        }
        if (state.items.isEmpty() && !state.loading) {
            Text("Bildirim yok.", color = MutedInk, fontSize = 16.sp)
        }
        state.items.forEach { item ->
            Column(
                Modifier.fillMaxWidth().clickable { model.markRead(item.id, onOpen) }.padding(vertical = 8.dp),
            ) {
                Text(item.title, color = Ink, fontSize = 16.sp, fontWeight = if (item.isRead) FontWeight.Normal else FontWeight.SemiBold)
                Text(item.body, color = MutedInk, fontSize = 15.sp, lineHeight = 22.sp)
                Text(item.createdAt, color = MutedInk, fontSize = 13.sp)
            }
        }
        state.error?.let { Text(it, color = ErrorRed, fontSize = 16.sp) }
    }
}

@Composable
fun NotificationTypeSwitches(model: NotificationViewModel, onGranted: () -> Unit) {
    val state by model.state.collectAsState()
    val context = LocalContext.current
    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) {
            onGranted()
            model.setType("push", true)
        } else {
            model.markNoticeAsked()
        }
    }
    LaunchedEffect(Unit) { model.open() }
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("Güvenlik ve hesap bildirimleri açık kalır.", color = MutedInk, fontSize = 14.sp, lineHeight = 20.sp)
        switches.forEach { (type, label) ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text(label, color = MutedInk, fontSize = 16.sp, modifier = Modifier.weight(1f))
                Switch(checked = state.types[type] == true, onCheckedChange = { checked ->
                    if (type != "push" || !checked) {
                        model.setType(type, checked)
                        return@Switch
                    }
                    when (nextNoticeStep(Build.VERSION.SDK_INT >= 33, NotificationManagerCompat.from(context).areNotificationsEnabled(), model.noticeAsked())) {
                        "ask" -> {
                            model.markNoticeAsked()
                            permission.launch(Manifest.permission.POST_NOTIFICATIONS)
                        }
                        "settings" -> {
                            model.markNoticeAsked()
                            model.setType("push", true)
                            context.startActivity(Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
                                putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
                            })
                        }
                        else -> {
                            onGranted()
                            model.setType("push", true)
                        }
                    }
                })
            }
        }
    }
}
