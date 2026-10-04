package com.yonababy.app.navigation

import androidx.activity.compose.BackHandler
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import com.yonababy.app.feature.auth.CredentialsScreen
import com.yonababy.app.feature.auth.DeletionScreen
import com.yonababy.app.feature.auth.ForgotScreen
import com.yonababy.app.feature.auth.GuestScreen
import com.yonababy.app.feature.auth.IntroScreen
import com.yonababy.app.feature.auth.LinkScreen
import com.yonababy.app.feature.auth.WelcomeScreen
import com.yonababy.app.feature.content.ContentHubScreen
import com.yonababy.app.feature.couple.CoupleScreen
import com.yonababy.app.feature.couple.CoupleViewModel
import com.yonababy.app.feature.daily.DailyScreen
import com.yonababy.app.feature.forum.ForumScreen
import com.yonababy.app.feature.forum.ForumViewModel
import com.yonababy.app.feature.home.HomeScreen
import com.yonababy.app.feature.home.HomeViewModel
import com.yonababy.app.feature.journal.JournalScreen
import com.yonababy.app.feature.journal.JournalViewModel
import com.yonababy.app.feature.pregnancy.PregnancyDatesScreen
import com.yonababy.app.feature.pregnancy.PregnancyHubScreen
import com.yonababy.app.feature.pregnancy.SetupScreen
import com.yonababy.app.feature.pregnancy.navigation.PregnancyDestination
import com.yonababy.app.feature.profile.ProfileEditScreen
import com.yonababy.app.feature.profile.ProfileHubScreen
import com.yonababy.app.feature.reminder.ReminderScreen
import com.yonababy.app.feature.reminder.ReminderViewModel
import com.yonababy.app.feature.settings.AboutScreen
import com.yonababy.app.feature.settings.AccountScreen
import com.yonababy.app.feature.settings.AppPreferencesScreen
import com.yonababy.app.feature.settings.NotificationSettingsScreen
import com.yonababy.app.feature.settings.PasswordChangeScreen
import com.yonababy.app.feature.settings.PasswordResetRequestScreen
import com.yonababy.app.feature.settings.PrivacyScreen
import com.yonababy.app.feature.settings.SettingsHomeScreen
import com.yonababy.app.feature.settings.SupportScreen
import com.yonababy.app.feature.spirit.SpiritScreen
import com.yonababy.app.feature.spirit.SpiritViewModel
import com.yonababy.app.ui.AppBottomBar
import com.yonababy.app.ui.AppViewModel
import com.yonababy.app.ui.Clay
import com.yonababy.app.ui.Cream
import com.yonababy.app.ui.Route
import com.yonababy.app.ui.ScreenToolbar
import com.yonababy.app.ui.UiState
import com.yonababy.app.ui.YonababyTheme
import com.yonababy.app.ui.mainTab
import com.yonababy.app.ui.routeTitle
import com.yonababy.app.ui.shellBackTarget
import com.yonababy.app.ui.showsShellToolbar

@Composable
fun AppNavHost(
    state: UiState,
    model: AppViewModel,
    journalModel: JournalViewModel,
    reminderModel: ReminderViewModel,
    coupleModel: CoupleViewModel,
    forumModel: ForumViewModel,
    spiritModel: SpiritViewModel,
    homeModel: HomeViewModel,
) {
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
                        ShellRoutes(state, model, journalModel, reminderModel, coupleModel, forumModel, spiritModel, homeModel)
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
    spiritModel: SpiritViewModel,
    homeModel: HomeViewModel,
) {
    when (state.route) {
        Route.Home -> HomeScreen(
            state,
            homeModel,
            onOpenWeek = model::openWeek,
            onEditDate = model::openDate,
            onRegister = model::openRegister,
            onAskClose = model::askClose,
            onClose = model::closePregnancy,
            onCancelClose = model::cancelClose,
            onRelease = model::releaseSession,
            onSpirit = { spiritModel.openAt("hub"); model.openSpirit() },
            onSpiritDaily = { spiritModel.openAt("daily"); model.openSpirit() },
            onSpiritPrayers = { spiritModel.openAt("place:dua"); model.openSpirit() },
            onOpenDaily = model::openDaily,
            onJournal = model::openJournal,
            onForum = model::openForum,
            onReminders = model::openReminders,
            onNotifications = model::openNotifications,
        )
        Route.Pregnancy -> {
            val page = pregnancyState(state)
            if (page != null) {
                val week = page.week
                PregnancyDestination(
                    state = page,
                    onBack = model::backWithinShell,
                    onPrevious = { model.changeWeek(week - 1) },
                    onNext = { model.changeWeek(week + 1) },
                    onRetry = model::retryWeek,
                    onOpenCurrent = model::changeWeek,
                )
            }
        }
           // PregnancyHubScreen(state, model::openWeek, model::openDate)
        Route.Content -> ContentHubScreen(
            state,
            model::openSpirit,
            model::openDaily,
            model::openJournal,
            model::openWeek,
            model::openProfile,
            model::openNotifications,
            model::openDate,
        )
        Route.Spirit -> SpiritScreen(
            spiritModel,
            state.preferences.spirit,
            state.pregnancy?.week,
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
            model::openNotifications,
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
        is Route.Week -> {
            val page = pregnancyState(state)
            if (page != null) {
                val week = page.week
                PregnancyDestination(
                    state = page,
                    onBack = model::backWithinShell,
                    onPrevious = { model.changeWeek(week - 1) },
                    onNext = { model.changeWeek(week + 1) },
                    onRetry = model::retryWeek,
                    onOpenCurrent = model::changeWeek,
                )
            }
        }
        else -> Unit
    }
}
