package com.yonababy.app.feature.notification.page

import android.Manifest
import android.content.Intent
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.RequiresApi
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.yonababy.app.feature.notification.viewmodel.NotificationViewModel
import com.yonababy.app.ui.MutedInk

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
