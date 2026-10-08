package com.yonababy.app

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.yonababy.app.feature.notification.model.TrayNotices
import com.yonababy.app.feature.notification.model.noticeLink
import com.yonababy.app.navigation.AppNavHost
import com.yonababy.app.navigation.LaunchInbox
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        capture(intent)
        setContent {
            AppNavHost()
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        capture(intent)
    }

    private fun capture(intent: Intent) {
        val link = noticeLink(
            intent.data?.toString(),
            intent.getStringExtra("deepLink"),
            intent.getStringExtra("notificationLink"),
        )
        if (link != null) {
            TrayNotices.hold(link, intent.getStringExtra("notificationId"))
        }
        val dailyId = intent.getStringExtra("dailyId")
        if (!dailyId.isNullOrBlank()) {
            LaunchInbox.dailyId = dailyId
            intent.removeExtra("dailyId")
        }
        val reminderId = intent.getStringExtra("reminderId")
        if (!reminderId.isNullOrBlank()) {
            LaunchInbox.reminderId = reminderId
            intent.removeExtra("reminderId")
        }
        val forumTopicId = intent.getStringExtra("forumTopicId")
        if (!forumTopicId.isNullOrBlank()) {
            LaunchInbox.forumTopicId = forumTopicId
        }
        if (link != null || !dailyId.isNullOrBlank() || !reminderId.isNullOrBlank() || !forumTopicId.isNullOrBlank()) {
            LaunchInbox.publish()
        }
    }
}
