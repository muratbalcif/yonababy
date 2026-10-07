package com.yonababy.app

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.hilt.navigation.compose.hiltViewModel
import com.yonababy.app.navigation.AppNavHost
import com.yonababy.app.feature.couple.viewmodel.CoupleViewModel
import com.yonababy.app.feature.forum.viewmodel.ForumViewModel
import com.yonababy.app.feature.babyname.viewmodel.BabyNameViewModel
import com.yonababy.app.feature.home.viewmodel.HomeViewModel
import com.yonababy.app.feature.journal.viewmodel.JournalViewModel
import com.yonababy.app.feature.notification.model.TrayNotices
import com.yonababy.app.feature.notification.model.noticeLink
import com.yonababy.app.feature.reminder.viewmodel.ReminderViewModel
import com.yonababy.app.feature.spirit.viewmodel.SpiritViewModel
import com.yonababy.app.viewmodel.AppViewModel
import com.yonababy.app.ui.Route
import com.yonababy.app.ui.mainTab
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        captureNotice(intent)
        setContent {
            val model: AppViewModel = hiltViewModel()
            val journalModel: JournalViewModel = hiltViewModel()
            val reminderModel: ReminderViewModel = hiltViewModel()
            val coupleModel: CoupleViewModel = hiltViewModel()
            val forumModel: ForumViewModel = hiltViewModel()
            val spiritModel: SpiritViewModel = hiltViewModel()
            val homeModel: HomeViewModel = hiltViewModel()
            val babyNameModel: BabyNameViewModel = hiltViewModel()
            val state by model.state.collectAsState()
            var forumTopicHandled by remember { mutableStateOf(false) }
            LaunchedEffect(Unit) {
                val dailyId = intent.getStringExtra("dailyId")
                if (!dailyId.isNullOrBlank()) {
                    model.requestDaily(dailyId)
                }
                val reminderId = intent.getStringExtra("reminderId")
                if (!reminderId.isNullOrBlank()) {
                    model.openReminders()
                    reminderModel.focus(reminderId)
                }
            }
            LaunchedEffect(state.route) {
                if (forumTopicHandled || state.route.mainTab() == null) return@LaunchedEffect
                val forumTopicId = intent.getStringExtra("forumTopicId")?.takeIf { it.isNotBlank() } ?: return@LaunchedEffect
                forumTopicHandled = true
                intent.removeExtra("forumTopicId")
                forumModel.requestTopic(forumTopicId)
                if (state.route != Route.Forum) model.openForum()
            }
            AppNavHost(state, model, journalModel, reminderModel, coupleModel, forumModel, spiritModel, homeModel, babyNameModel)
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        captureNotice(intent)
    }

    private fun captureNotice(intent: Intent) {
        val link = noticeLink(
            intent.data?.toString(),
            intent.getStringExtra("deepLink"),
            intent.getStringExtra("notificationLink"),
        ) ?: return
        TrayNotices.hold(link, intent.getStringExtra("notificationId"))
    }
}
