package com.yonababy.app.logging

import android.content.Context
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.google.firebase.crashlytics.FirebaseCrashlytics

private const val SEND = "crashlytics_debug_send"

object CrashlyticsDebugGate {
    fun apply(context: Context) {
        val prefs = context.getSharedPreferences("yonababy_crash", Context.MODE_PRIVATE)
        if (!prefs.getBoolean(SEND, false)) return
        prefs.edit().putBoolean(SEND, false).apply()
        FirebaseCrashlytics.getInstance().isCrashlyticsCollectionEnabled = true
    }
}

private fun arm(context: Context, nextLaunch: Boolean) {
    if (nextLaunch) {
        context.getSharedPreferences("yonababy_crash", Context.MODE_PRIVATE)
            .edit()
            .putBoolean(SEND, true)
            .apply()
    }
    FirebaseCrashlytics.getInstance().isCrashlyticsCollectionEnabled = true
}

@Composable
fun CrashlyticsDebugSection() {
    val context = LocalContext.current
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        TextButton(onClick = {
            arm(context, nextLaunch = false)
            CrashSignals.reporter.log("crashlytics_test")
            CrashSignals.reporter.recordException(IllegalStateException("crashlytics_test"))
        }) {
            Text("Test hatası gönder")
        }
        TextButton(onClick = {
            arm(context, nextLaunch = true)
            throw RuntimeException("yonababy_crashlytics_test_crash")
        }) {
            Text("Test çökmesi")
        }
    }
}
