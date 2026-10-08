package com.yonababy.app

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.yonababy.app.feature.auth.data.ForegroundActivity
import com.yonababy.app.feature.notification.model.NoticeBoard
import com.yonababy.app.feature.notification.model.noticeLink
import com.yonababy.app.navigation.AppNavHost
import com.yonababy.app.navigation.LaunchInbox
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    @Inject lateinit var notices: NoticeBoard
    @Inject lateinit var foreground: ForegroundActivity

    override fun onStart() {
        super.onStart()
        foreground.current = this
    }

    override fun onStop() {
        if (foreground.current === this) {
            foreground.current = null
        }
        super.onStop()
    }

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
            notices.hold(link, intent.getStringExtra("notificationId"))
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
