package com.yonababy.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Surface
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.hilt.navigation.compose.hiltViewModel
import com.yonababy.app.ui.AppViewModel
import com.yonababy.app.ui.Clay
import com.yonababy.app.ui.Cream
import com.yonababy.app.ui.CoupleScreen
import com.yonababy.app.ui.CoupleViewModel
import com.yonababy.app.ui.CredentialsScreen
import com.yonababy.app.ui.DailyScreen
import com.yonababy.app.ui.DeletionScreen
import com.yonababy.app.ui.ForgotScreen
import com.yonababy.app.ui.ForumScreen
import com.yonababy.app.ui.ForumViewModel
import com.yonababy.app.ui.GuestScreen
import com.yonababy.app.ui.IntroScreen
import com.yonababy.app.ui.LinkScreen
import com.yonababy.app.ui.ProfileScreen
import com.yonababy.app.ui.SetupScreen
import com.yonababy.app.ui.SpiritScreen
import com.yonababy.app.ui.HomeScreen
import com.yonababy.app.ui.JournalScreen
import com.yonababy.app.ui.JournalViewModel
import com.yonababy.app.ui.ReminderScreen
import com.yonababy.app.ui.ReminderViewModel
import com.yonababy.app.ui.Route
import com.yonababy.app.ui.WeekScreen
import com.yonababy.app.ui.WelcomeScreen
import com.yonababy.app.ui.YonababyTheme
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val model: AppViewModel = hiltViewModel()
            val journalModel: JournalViewModel = hiltViewModel()
            val reminderModel: ReminderViewModel = hiltViewModel()
            val coupleModel: CoupleViewModel = hiltViewModel()
            val forumModel: ForumViewModel = hiltViewModel()
            val state by model.state.collectAsState()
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
            YonababyTheme {
                Surface(modifier = Modifier.fillMaxSize(), color = Cream) {
                    Box(Modifier.fillMaxSize().safeDrawingPadding()) {
                        when (state.route) {
                            Route.Loading -> CircularProgressIndicator(Modifier.align(Alignment.Center), color = Clay)
                            Route.Welcome, Route.Held -> WelcomeScreen(
                                state,
                                onIntro = model::openIntro,
                                onStartGuest = model::openGuest,
                                onLogin = model::openLogin,
                                onRetry = model::retrySession,
                                onAskRelease = model::askRelease,
                                onRelease = model::releaseSession,
                                onCancelRelease = model::cancelRelease,
                            )
                            Route.Intro -> IntroScreen(onGuest = model::openGuest, onRegister = model::openRegister)
                            Route.Guest -> GuestScreen(state, onBack = model::backToWelcome, onContinue = model::continueAsGuest)
                            Route.Login -> CredentialsScreen(true, state, model::backToWelcome, { email, password -> model.submitCredentials(true, email, password) }, model::openForgot, model::openRegister, model::openGuest)
                            Route.Register -> CredentialsScreen(false, state, model::backToWelcome, { email, password -> model.submitCredentials(false, email, password) }, model::openForgot, model::openLogin, model::openGuest)
                            Route.Forgot -> ForgotScreen(state, model::requestPasswordReset, model::openLogin)
                            Route.Date -> SetupScreen(state, model::saveOnboarding)
                            Route.Home -> HomeScreen(
                                state,
                                onOpenWeek = model::openWeek,
                                onEditDate = model::openDate,
                                onProfile = model::openProfile,
                                onRegister = model::openRegister,
                                onAskClose = model::askClose,
                                onClose = model::closePregnancy,
                                onCancelClose = model::cancelClose,
                                onRelease = model::releaseSession,
                                onSpirit = model::openSpirit,
                                onOpenDaily = model::openDaily,
                                onJournal = model::openJournal,
                                onForum = model::openForum,
                            )
                            Route.Spirit -> SpiritScreen(
                                state.preferences.spirit,
                                state.pregnancy?.week,
                                state.spiritItems,
                                state.spiritDaily,
                                state.spiritFavorites,
                                state.spiritHistory,
                                model::toggleSpiritFavorite,
                                model::openHome,
                            )
                            Route.Daily -> DailyScreen(state.dailyFocus ?: state.dailyItem, state.dailyNotice, model::openHome)
                            Route.Journal -> JournalScreen(journalModel, state.role == "guest", model::openHome)
                            Route.Reminders -> ReminderScreen(reminderModel, state.role == "guest", state.dailyNotify, state.dailyTime, model::openProfile, model::openHome)
                            Route.Couple -> CoupleScreen(coupleModel, state.userId, model::openRegister, model::changeWeek, model::openSpirit, model::openProfile)
                            Route.Forum -> ForumScreen(forumModel, state.role == "guest", state.userId, model::openHome, model::openRegisterForForum, model::openLoginForForum)
                            Route.Profile -> ProfileScreen(state, model::saveProfile, model::openRegister, model::openLink, model::openDeletion, model::releaseSession, model::openHome, model::saveDailyNotification, model::saveDailyCategory, model::openReminders, model::openCouple)
                            Route.Deletion -> DeletionScreen(state, model::requestDeletion, model::cancelDeletion, model::openProfile)
                            Route.Link -> LinkScreen(model::openProfile)
                            is Route.Week -> WeekScreen(
                                state,
                                onBack = model::openHome,
                                onPrevious = { model.changeWeek((state.route as Route.Week).week - 1) },
                                onNext = { model.changeWeek((state.route as Route.Week).week + 1) },
                                onRetry = model::retryWeek,
                                onOpenCurrent = model::changeWeek,
                            )
                        }
                    }
                }
            }
        }
    }
}
