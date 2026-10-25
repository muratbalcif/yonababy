package com.yonababy.app.feature.notification.page

import androidx.compose.ui.res.stringResource
import com.yonababy.app.R
import com.yonababy.core.designsystem.theme.BodyLarge
import com.yonababy.core.designsystem.theme.BodySmall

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
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.core.app.NotificationManagerCompat
import com.yonababy.app.feature.notification.model.nextNoticeStep
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.yonababy.app.feature.notification.presentation.NotificationActions
import com.yonababy.app.feature.notification.state.NotificationCenterState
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
    "SPOUSE_INVITE_REMINDER" to "Eş hatırlatması",
)

@Composable
fun NotificationTypeSwitches(state: NotificationCenterState, actions: NotificationActions, onGranted: () -> Unit) {
    val context = LocalContext.current
    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) {
            onGranted()
            actions.setType("push", true)
        } else {
            actions.markNoticeAsked()
        }
    }
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(stringResource(R.string.safety_account_notifications_stay), style = BodySmall, color = MutedInk)
        switches.forEach { (type, label) ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text(label, style = BodyLarge, color = MutedInk, modifier = Modifier.weight(1f))
                Switch(checked = state.types[type] != false, colors = SwitchDefaults.colors(
                    checkedThumbColor = Color.White,
                    checkedTrackColor = Color(0xFF8C306D),
                    uncheckedThumbColor =Color(0x838C306D),
                    uncheckedTrackColor = Color(0xFFE8E2E5)
                ),onCheckedChange = { checked ->
                    if (type != "push" || !checked) {
                        actions.setType(type, checked)
                        return@Switch
                    }
                    when (nextNoticeStep(Build.VERSION.SDK_INT >= 33, NotificationManagerCompat.from(context).areNotificationsEnabled(), actions.noticeAsked())) {
                        "ask" -> {
                            actions.markNoticeAsked()
                            permission.launch(Manifest.permission.POST_NOTIFICATIONS)
                        }
                        "settings" -> {
                            actions.markNoticeAsked()
                            actions.setType("push", true)
                            context.startActivity(Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
                                putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
                            })
                        }
                        else -> {
                            onGranted()
                            actions.setType("push", true)
                        }
                    }
                })
            }
        }
    }
}
