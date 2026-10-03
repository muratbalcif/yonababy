package com.yonababy.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.hilt.navigation.compose.hiltViewModel
import com.yonababy.app.ui.AboutScreen
import com.yonababy.app.ui.AccountScreen
import com.yonababy.app.ui.AppBottomBar
import com.yonababy.app.ui.AppPreferencesScreen
import com.yonababy.app.ui.AppViewModel
import com.yonababy.app.ui.Clay
import com.yonababy.app.ui.ContentHubScreen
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
import com.yonababy.app.ui.NotificationSettingsScreen
import com.yonababy.app.ui.PasswordChangeScreen
import com.yonababy.app.ui.PasswordResetRequestScreen
import com.yonababy.app.ui.PregnancyDatesScreen
import com.yonababy.app.ui.PregnancyHubScreen
import com.yonababy.app.ui.PrivacyScreen
import com.yonababy.app.ui.ProfileEditScreen
import com.yonababy.app.ui.ProfileHubScreen
import com.yonababy.app.ui.SettingsHomeScreen
import com.yonababy.app.ui.SetupScreen
import com.yonababy.app.ui.SupportScreen
import com.yonababy.app.ui.SpiritScreen
import com.yonababy.app.ui.HomeScreen
import com.yonababy.app.ui.JournalScreen
import com.yonababy.app.ui.JournalViewModel
import com.yonababy.app.ui.ReminderScreen
import com.yonababy.app.ui.ReminderViewModel
import com.yonababy.app.ui.Route
import com.yonababy.app.ui.UiState
import com.yonababy.app.ui.WeekScreen
import com.yonababy.app.ui.mainTab
import com.yonababy.app.ui.routeTitle
import com.yonababy.app.ui.ScreenToolbar
import com.yonababy.app.ui.shellBackTarget
import com.yonababy.app.ui.showsShellToolbar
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
            YonababyTheme {
                Surface(modifier = Modifier.fillMaxSize(), color = Cream) {
                    val tab = state.route.mainTab()
                    if (tab == null) {
                        Box(Modifier.fillMaxSize().safeDrawingPadding()) {
                            AuthRoutes(state, model)
                        }
                    } else {
                        val toolbar = showsShellToolbar(state.route)
                        Scaffold(
                            containerColor = Cream,
                            contentWindowInsets = if (toolbar) {
                                WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal + WindowInsetsSides.Bottom)
                            } else {
                                WindowInsets.safeDrawing
                            },
                            topBar = {
                                if (toolbar) {
                                    ScreenToolbar(
                                        routeTitle(state.route),
                                        shellBackTarget(state.route)?.let { { model.backWithinShell() } },
                                    )
                                }
                            },
                            bottomBar = { AppBottomBar(tab, model::openTab) },
                        ) { innerPadding ->
                            BackHandler(enabled = shellBackTarget(state.route) != null) {
                                model.backWithinShell()
                            }
                            Box(Modifier.fillMaxSize().padding(innerPadding)) {
                                ShellRoutes(state, model, journalModel, reminderModel, coupleModel, forumModel)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AuthRoutes(state: UiState, model: AppViewModel) {
    Box(Modifier.fillMaxSize()) {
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
                            else -> Unit
                        }
    }
}

@Composable
private fun ShellRoutes(
    state: UiState,
    model: AppViewModel,
    journalModel: JournalViewModel,
    reminderModel: ReminderViewModel,
    coupleModel: CoupleViewModel,
    forumModel: ForumViewModel,
) {
    when (state.route) {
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
        Route.Pregnancy -> PregnancyHubScreen(state, model::openWeek, model::openDate)
        Route.Content -> ContentHubScreen(state, model::openSpirit, model::openDaily, model::openJournal)
        Route.Spirit -> SpiritScreen(
            state.preferences.spirit,
            state.pregnancy?.week,
            state.spiritItems,
            state.spiritDaily,
            state.spiritFavorites,
            state.spiritHistory,
            model::toggleSpiritFavorite,
            model::openContent,
        )
        Route.Daily -> DailyScreen(state.dailyFocus ?: state.dailyItem, state.dailyNotice)
        Route.Journal -> JournalScreen(journalModel, state.role == "guest", model::openContent)
        Route.Reminders -> ReminderScreen(
            reminderModel,
            state.role == "guest",
            state.dailyNotify,
            state.dailyTime,
            model::openProfile,
            model::openProfile,
        )
        Route.Couple -> CoupleScreen(
            coupleModel,
            state.userId,
            { model.openRegisterReturning(Route.Couple) },
            model::changeWeek,
            model::openSpirit,
        )
        Route.Forum -> ForumScreen(
            forumModel,
            state.role == "guest",
            state.userId,
            model::openHome,
            model::openRegisterForForum,
            model::openLoginForForum,
        )
        Route.Profile -> ProfileHubScreen(
            state,
            model::openProfileEdit,
            model::openPregnancyDates,
            model::openSettings,
            model::openCouple,
            { model.openRegisterReturning(Route.Profile) },
            { model.openLoginReturning(Route.Profile) },
        )
        Route.ProfileEdit -> ProfileEditScreen(state, model::saveProfile)
        Route.PregnancyDates -> PregnancyDatesScreen(state, model::savePregnancyDates)
        Route.Settings -> SettingsHomeScreen(
            model::openAccount,
            model::openNotifications,
            model::openAppPreferences,
            model::openPrivacy,
            model::openSupport,
            model::openAbout,
        )
        Route.Account -> AccountScreen(
            state,
            { model.openLoginReturning(Route.Account) },
            { model.openRegisterReturning(Route.Account) },
            model::openPassword,
            model::openPasswordReset,
            model::openDeletion,
            model::releaseSession,
        )
        Route.Password -> PasswordChangeScreen(state, model::changePassword)
        Route.PasswordReset -> PasswordResetRequestScreen(state, model::requestOwnPasswordReset)
        Route.Notifications -> NotificationSettingsScreen(
            state,
            model::saveDailyNotification,
            model::saveDailyCategory,
            model::openReminders,
        )
        Route.AppPreferences -> AppPreferencesScreen(state, model::saveContentPreference)
        Route.Privacy -> PrivacyScreen(state.role == "guest", model::openDeletion)
        Route.Support -> SupportScreen()
        Route.About -> AboutScreen()
        Route.Deletion -> DeletionScreen(state, model::requestDeletion, model::cancelDeletion)
        Route.Link -> LinkScreen()
        is Route.Week -> WeekScreen(
            state,
            onPrevious = { model.changeWeek((state.route as Route.Week).week - 1) },
            onNext = { model.changeWeek((state.route as Route.Week).week + 1) },
            onRetry = model::retryWeek,
            onOpenCurrent = model::changeWeek,
        )
        else -> Unit
    }
}
