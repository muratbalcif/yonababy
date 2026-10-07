package com.yonababy.app.feature.notification.page

import android.Manifest
import android.content.Intent
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.app.NotificationManagerCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.yonababy.app.feature.notification.model.nextNoticeStep
import com.yonababy.app.feature.notification.model.resumeRegistersDevice
import com.yonababy.app.ui.Ink
import com.yonababy.app.ui.MutedInk
import com.yonababy.app.ui.PrimaryButton
import com.yonababy.app.ui.SecondaryButton

@Composable
fun NoticeOfferScreen(onAllow: () -> Unit, onSkip: () -> Unit, onDenied: () -> Unit, onMarkAsked: () -> Unit) {
    val context = LocalContext.current
    val alreadyOn = NotificationManagerCompat.from(context).areNotificationsEnabled()
    var sentToSettings by remember { mutableStateOf(false) }
    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) onAllow() else onDenied()
    }
    val owner = LocalLifecycleOwner.current
    DisposableEffect(owner, sentToSettings) {
        if (!sentToSettings) {
            return@DisposableEffect onDispose {}
        }
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME && resumeRegistersDevice(true, NotificationManagerCompat.from(context).areNotificationsEnabled())) {
                onAllow()
            }
        }
        owner.lifecycle.addObserver(observer)
        if (resumeRegistersDevice(true, NotificationManagerCompat.from(context).areNotificationsEnabled())) {
            onAllow()
        }
        onDispose { owner.lifecycle.removeObserver(observer) }
    }
    LaunchedEffect(alreadyOn) {
        if (alreadyOn) onAllow()
    }
    if (alreadyOn) return
    Column(
        Modifier.fillMaxSize().safeDrawingPadding().padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Text("Bildirimlerle yolculuğunu takip et", color = Ink, fontSize = 28.sp, lineHeight = 34.sp, fontWeight = FontWeight.SemiBold)
        Text(
            "NUR sana bebeğinin haftalık gelişimini, günlük manevi içerikleri, forumdaki cevapları ve günlük gebelik içeriklerini zamanında hatırlatabilir.",
            color = MutedInk,
            fontSize = 16.sp,
            lineHeight = 24.sp,
        )
        PrimaryButton("Bildirimleri Aç") {
            val step = nextNoticeStep(
                runtimePermission = Build.VERSION.SDK_INT >= 33,
                enabled = NotificationManagerCompat.from(context).areNotificationsEnabled(),
                asked = false,
            )
            when (step) {
                "ask" -> {
                    onMarkAsked()
                    permission.launch(Manifest.permission.POST_NOTIFICATIONS)
                }
                "settings" -> {
                    onMarkAsked()
                    sentToSettings = true
                    context.startActivity(Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
                        putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
                    })
                }
                else -> onAllow()
            }
        }
        SecondaryButton("Şimdilik Değil", onClick = onSkip)
    }
}

@Composable
fun NoticeOsNote(asked: Boolean) {
    val context = LocalContext.current
    var enabled by remember { mutableStateOf(NotificationManagerCompat.from(context).areNotificationsEnabled()) }
    val owner = LocalLifecycleOwner.current
    DisposableEffect(owner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                enabled = NotificationManagerCompat.from(context).areNotificationsEnabled()
            }
        }
        owner.lifecycle.addObserver(observer)
        onDispose { owner.lifecycle.removeObserver(observer) }
    }
    val step = nextNoticeStep(Build.VERSION.SDK_INT >= 33, enabled, asked)
    if (step != "settings") {
        return
    }
    Text(
        "Bildirim izni kapalı. NUR'dan bildirim alabilmek için cihaz ayarlarından bildirimleri açmalısın.",
        color = MutedInk,
        fontSize = 15.sp,
        lineHeight = 22.sp,
    )
    SecondaryButton("Ayarları Aç") {
        val intent = Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
            putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
        }
        context.startActivity(intent)
    }
}
