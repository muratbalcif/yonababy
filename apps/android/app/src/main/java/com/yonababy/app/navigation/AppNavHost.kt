package com.yonababy.app.navigation

import androidx.activity.compose.BackHandler
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import com.yonababy.app.logging.AppLogs
import com.yonababy.app.logging.LogTags
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import android.app.Activity
import com.yonababy.app.feature.ads.AdsController
import dagger.hilt.android.EntryPointAccessors
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import com.yonababy.app.feature.ads.page.BannerAd
import com.yonababy.app.feature.auth.page.CredentialsScreen
import com.yonababy.app.feature.auth.page.DeletionScreen
import com.yonababy.app.feature.auth.page.ForgotScreen
import com.yonababy.app.feature.auth.page.GuestScreen
import com.yonababy.app.feature.auth.page.IntroScreen
import com.yonababy.app.feature.auth.page.LinkScreen
import com.yonababy.app.feature.auth.page.WelcomeScreen
import com.yonababy.app.feature.couple.page.CoupleScreen
import com.yonababy.app.feature.couple.viewmodel.CoupleViewModel
import com.yonababy.app.feature.daily.page.DailyScreen
import com.yonababy.app.feature.dhikr.presentation.DhikrRoute
import com.yonababy.app.feature.daily.page.ReadingsScreen
import com.yonababy.app.feature.forum.page.ForumScreen
import com.yonababy.app.feature.forum.viewmodel.ForumViewModel
import com.yonababy.app.feature.babyname.page.BabyNameScreen
import com.yonababy.app.feature.babyname.viewmodel.BabyNameViewModel
import com.yonababy.app.feature.home.presentation.HomeRoute
import com.yonababy.app.feature.journal.presentation.JournalRoute
import com.yonababy.app.feature.journal.viewmodel.JournalViewModel
import com.yonababy.app.feature.pregnancy.page.PregnancyDatesScreen
import com.yonababy.app.feature.pregnancy.page.SetupScreen
import com.yonababy.app.feature.pregnancy.navigation.PregnancyDestination
import com.yonababy.app.feature.profile.page.ProfileEditScreen
import com.yonababy.app.feature.profile.page.ProfileHubScreen
import com.yonababy.app.feature.reminder.page.ReminderScreen
import com.yonababy.app.feature.reminder.viewmodel.ReminderViewModel
import com.yonababy.app.feature.settings.page.AboutScreen
import com.yonababy.app.feature.settings.page.AccountScreen
import com.yonababy.app.feature.settings.page.AppPreferencesScreen
import com.yonababy.app.BuildConfig
import com.yonababy.app.feature.notification.model.ForegroundNotices
import com.yonababy.app.feature.notification.model.NotificationTarget
import com.yonababy.app.feature.notification.model.TrayNotices
import com.yonababy.app.feature.notification.model.parseNotificationLink
import com.yonababy.app.feature.notification.page.InAppNoticeBanner
import com.yonababy.app.feature.notification.page.NoticeOfferScreen
import com.yonababy.app.feature.notification.page.NotificationInboxScreen
import com.yonababy.app.feature.notification.page.NotificationTypeSwitches
import com.yonababy.app.feature.notification.viewmodel.NotificationViewModel
import com.yonababy.app.feature.settings.page.NotificationSettingsScreen
import com.yonababy.app.feature.settings.page.PasswordChangeScreen
import com.yonababy.app.feature.settings.page.PasswordResetRequestScreen
import com.yonababy.app.feature.settings.page.PrivacyScreen
import com.yonababy.app.feature.settings.page.SettingsHomeScreen
import com.yonababy.app.feature.settings.page.SupportScreen
import com.yonababy.app.feature.spirit.page.SpiritScreen
import com.yonababy.app.feature.spirit.viewmodel.SpiritViewModel
import com.yonababy.app.ui.AppBottomBar
import com.yonababy.app.viewmodel.AppViewModel
import com.yonababy.app.ui.Clay
import com.yonababy.app.ui.Cream
import com.yonababy.app.ui.MutedInk
import com.yonababy.app.ui.keyboardOverlap
import com.yonababy.app.ui.Route
import com.yonababy.app.ui.ScreenToolbar
import com.yonababy.app.state.UiState
import com.yonababy.app.ui.YonababyTheme
import com.yonababy.app.ui.mainTab
import com.yonababy.app.ui.routeTitle
import com.yonababy.app.ui.shellBackTarget
import com.yonababy.app.ui.showsShellToolbar

@Composable
fun AppNavHost() {
    val model: AppViewModel = hiltViewModel()
    val journalModel: JournalViewModel = hiltViewModel()
    val reminderModel: ReminderViewModel = hiltViewModel()
    val coupleModel: CoupleViewModel = hiltViewModel()
    val forumModel: ForumViewModel = hiltViewModel()
    val spiritModel: SpiritViewModel = hiltViewModel()
    val babyNameModel: BabyNameViewModel = hiltViewModel()
    val state by model.state.collectAsStateWithLifecycle()
    LaunchCoordinator()
    YonababyTheme {
        val notes: NotificationViewModel = hiltViewModel()
        val activity = LocalContext.current as? Activity
        val ads = rememberAds()
        val imePx = WindowInsets.ime.getBottom(LocalDensity.current)
        val keyboard = imePx > 0
        LaunchedEffect(imePx) {
            if (BuildConfig.DEBUG) {
                AppLogs.current.debug(LogTags.NAVIGATION, if (imePx > 0) "keyboard show height=$imePx" else "keyboard hide")
            }
        }
        val gate by ads.eligibility.collectAsStateWithLifecycle()
        LaunchedEffect(activity) { ads.attach(activity) }
        LaunchedEffect(state.userId) { ads.noteAccount(state.userId) }
        LaunchedEffect(state.route == Route.Loading) {
            if (state.route != Route.Loading) ads.onNavigationReady()
        }
        val owner = LocalLifecycleOwner.current
        LaunchedEffect(owner, state.route.mainTab() != null) {
            if (state.route.mainTab() == null) {
                return@LaunchedEffect
            }
            owner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                notes.refreshUnread()
                model.syncNoticeAccess()
            }
        }
        val banner by ForegroundNotices.current.collectAsStateWithLifecycle()
        val pending by TrayNotices.current.collectAsStateWithLifecycle()
        LaunchedEffect(pending, state.route) {
            val open = pending ?: return@LaunchedEffect
            if (state.route.mainTab() == null) {
                return@LaunchedEffect
            }
            TrayNotices.consume()
            if (!openNotice(open.link, model, forumModel, spiritModel)) {
                TrayNotices.hold(open.link, open.notificationId)
            } else {
                open.notificationId?.let {
                    ForegroundNotices.drop(it)
                    notes.acknowledge(it)
                }
            }
        }
        Box(Modifier.fillMaxSize()) {
        Surface(modifier = Modifier.fillMaxSize(), color = Cream) {
            val tab = state.route.mainTab()
            if (tab == null) {
                Column(Modifier.fillMaxSize().safeDrawingPadding()) {
                    Box(Modifier.weight(1f)) {
                        AuthRoutes(state, model)
                    }
                    if (!keyboard) BannerAd()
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
                                actions = {
                                    if (state.route == Route.Inbox) {
                                        IconButton(onClick = model::openNotifications) {
                                            Icon(
                                                Icons.Outlined.Settings,
                                                contentDescription = "Bildirim ayarları",
                                                tint = MutedInk,
                                            )
                                        }
                                    }
                                },
                            )
                        }
                    },
                    bottomBar = {
                        Column(Modifier.navigationBarsPadding()) {
                            AppBottomBar(tab, model::openTab)
                            if (!keyboard) BannerAd()
                        }
                    },
                ) { innerPadding ->
                    BackHandler(enabled = shellBackTarget(state.route) != null) {
                        model.backWithinShell()
                    }
                    val occupiedPx = with(LocalDensity.current) {
                        innerPadding.calculateBottomPadding().roundToPx()
                    }
                    val lift = with(LocalDensity.current) {
                        keyboardOverlap(imePx, occupiedPx).toDp()
                    }
                    Box(
                        Modifier
                            .fillMaxSize()
                            .padding(innerPadding)
                            .consumeWindowInsets(innerPadding)
                            .padding(bottom = lift)
                            .consumeWindowInsets(WindowInsets.ime),
                    ) {
                        val pages = rememberSaveableStateHolder()
                        pages.SaveableStateProvider(routeMemoryKey(state.route)) {
                            ShellRoutes(
                                state,
                                model,
                                journalModel,
                                reminderModel,
                                coupleModel,
                                forumModel,
                                spiritModel,
                                babyNameModel,
                                adsOn = gate.allows(premium = false),
                                onWatchReward = {
                                    ads.showRewarded(activity, forumModel::completeReward, forumModel::cancelReward, forumModel::rewardFailed)
                                },
                                onAdChoices = if (gate.privacyOptions) {
                                    { ads.showPrivacyOptions(activity) }
                                } else {
                                    null
                                },
                            )
                        }
                    }
                }
            }
        }
        banner?.let { item ->
            InAppNoticeBanner(
                item,
                onOpen = {
                    ForegroundNotices.dismiss()
                    if (!openNotice(item.link, model, forumModel, spiritModel)) {
                        TrayNotices.hold(item.link, item.notificationId)
                    } else if (item.notificationId != null) {
                        notes.acknowledge(item.notificationId)
                    }
                },
                onDismiss = { ForegroundNotices.dismiss() },
                aboveBar = state.route.mainTab() != null,
                lift = if (gate.allows(premium = false) && !keyboard) 56.dp else 0.dp,
                modifier = Modifier.align(Alignment.BottomCenter),
            )
        }
        }
    }
}

@Composable
private fun AuthRoutes(state: UiState, model: AppViewModel) {
    val pages = rememberSaveableStateHolder()
    Box(Modifier.fillMaxSize()) {
        pages.SaveableStateProvider(routeMemoryKey(state.route)) {
            when (state.route) {
                Route.Loading -> Box(Modifier.fillMaxSize()) {
                    CircularProgressIndicator(Modifier.align(Alignment.Center), color = Clay)
                }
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
                Route.Guest -> {
                    BackHandler(onBack = model::backToWelcome)
                    GuestScreen(state, onBack = model::backToWelcome, onContinue = model::continueAsGuest)
                }
                Route.Login -> {
                    BackHandler(onBack = model::backToWelcome)
                    CredentialsScreen(true, state, model::backToWelcome, { _, _, email, password, _ -> model.submitCredentials(true, "", "", email, password, "") }, model::openForgot, model::openRegister, model::openGuest)
                }
                Route.Register -> {
                    BackHandler(onBack = model::backToWelcome)
                    CredentialsScreen(false, state, model::backToWelcome, { given, family, email, password, again -> model.submitCredentials(false, given, family, email, password, again) }, model::openForgot, model::openLogin, model::openGuest)
                }
                Route.Forgot -> {
                    BackHandler(onBack = model::openLogin)
                    ForgotScreen(state, model::requestPasswordReset, model::openLogin)
                }
                Route.Date -> SetupScreen(state, model::saveOnboarding)
                Route.NoticePrompt -> NoticeOfferScreen(
                    onAllow = model::allowNotices,
                    onSkip = model::skipNotices,
                    onDenied = model::denyNotices,
                    onMarkAsked = model::markNoticeAsked,
                )
                else -> Unit
            }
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
    babyNameModel: BabyNameViewModel,
    adsOn: Boolean,
    onWatchReward: () -> Unit,
    onAdChoices: (() -> Unit)?,
) {
    when (state.route) {
        Route.Home, Route.Pregnancy -> HomeRoute(
            state,
            onOpenWeek = model::openWeek,
            onEditDate = model::openDate,
            onRegister = model::openRegister,
            onAskClose = model::askClose,
            onClose = model::closePregnancy,
            onCancelClose = model::cancelClose,
            onRelease = model::releaseSession,
            onSpirit = { spiritModel.openAt("hub"); model.openSpirit() },
            onBirth = { spiritModel.openAt("birth"); model.openSpirit() },
            onSpiritDaily = { spiritModel.openAt("daily"); model.openSpirit() },
            onSpiritPrayers = { spiritModel.openAt("place:dua"); model.openSpirit() },
            onJournal = { journalModel.startCreate(); model.openJournal() },
            onOpenLatest = { entry -> journalModel.open(entry); model.openJournal() },
            onSpiritItem = { id -> spiritModel.openAt("item:$id"); model.openSpirit() },
            onRetryDevelopment = model::reloadHomeDevelopment,
            onNotifications = model::openInbox,
            onBabyName = model::openBabyName,
        )
        Route.BabyName -> BabyNameScreen(
            babyNameModel,
            state.pregnancy?.babyName,
            model::backWithinShell,
            model::applyBabyName,
        )
        Route.Content, Route.Spirit -> SpiritScreen(
            spiritModel,
            state.preferences.spirit,
            state.pregnancy?.week,
            state.pregnancy?.day,
            state.preferences.journal,
            model::openHome,
            model::openJournal,
            model::openDhikr,
        )
        Route.Dhikr -> DhikrRoute(state.userId, model::backWithinShell)
        Route.Daily -> DailyScreen(state.dailyFocus ?: state.dailyItem, state.dailyNotice)
        Route.Readings -> ReadingsScreen(state.dailyReadings, state.dailyNotice, model::openListedReading)
        Route.Journal -> JournalRoute(state.role == "guest", state.pregnancy?.babyName, model::openContent)
        Route.Reminders -> ReminderScreen(
            reminderModel,
            state.role == "guest",
            state.dailyNotify,
            state.dailyTime,
            model::openProfile,
            model::backWithinShell,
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
            adsOn = adsOn,
            onWatchReward = onWatchReward,
        )
        Route.Profile -> ProfileHubScreen(
            state,
            model::openProfileEdit,
            model::openPregnancyDates,
            model::openSettings,
            model::openCouple,
            { model.openRegisterReturning(Route.Profile) },
            { model.openLoginReturning(Route.Profile) },
            onSupport = {model.openSupport()}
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
        Route.Notifications -> {
            val notes: NotificationViewModel = hiltViewModel()
            val noteState by notes.state.collectAsStateWithLifecycle()
            NotificationSettingsScreen(
                state,
                model::saveDailyNotification,
                model::saveDailyCategory,
                model::openReminders,
                model::openInbox,
                noteState.unreadCount,
                model::noticeAsked,
                model::markNoticeAsked,
                savingToken = noteState.savingToken,
                tokenNote = noteState.tokenNote,
                tokenError = noteState.error,
                onSaveToken = notes::saveDeviceToken,
            ) { NotificationTypeSwitches(notes, model::allowNotices) }
        }
        Route.Inbox -> {
            val notes: NotificationViewModel = hiltViewModel()
            NotificationInboxScreen(notes) { link -> openNotice(link, model, forumModel, spiritModel) }
        }
        Route.AppPreferences -> AppPreferencesScreen(state, model::saveContentPreference)
        Route.Privacy -> PrivacyScreen(state.role == "guest", model::openDeletion, onAdChoices)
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

internal fun openNotice(
    link: String,
    model: AppViewModel,
    forumModel: ForumViewModel,
    spiritModel: com.yonababy.app.feature.spirit.viewmodel.SpiritViewModel? = null,
): Boolean {
    if (model.state.value.route.mainTab() == null) {
        return false
    }
    when (val target = parseNotificationLink(link)) {
        null -> {
            if (BuildConfig.DEBUG) {
                AppLogs.current.warn(LogTags.NAVIGATION, "invalid deeplink")
            }
            model.openHome()
        }
        NotificationTarget.Home, is NotificationTarget.Care -> model.openHome()
        is NotificationTarget.Daily -> model.requestDaily(target.id)
        is NotificationTarget.Week -> model.openLinkedWeek(target.week)
        is NotificationTarget.Spirit -> {
            if (target.id.contains('-') && spiritModel != null) {
                spiritModel.openAt("item:${target.id}")
            }
            model.openSpirit()
        }
        is NotificationTarget.Forum -> {
            forumModel.requestTopic(target.id)
            model.openForum()
        }
        NotificationTarget.Inbox -> model.openInbox()
        NotificationTarget.Subscription, NotificationTarget.Profile -> model.openProfile()
        NotificationTarget.Security -> model.openAccount()
    }
    return true
}

@EntryPoint
@InstallIn(SingletonComponent::class)
interface AdsEntryPoint {
    fun ads(): AdsController
}

@Composable
private fun rememberAds(): AdsController {
    val context = LocalContext.current.applicationContext
    return remember(context) {
        EntryPointAccessors.fromApplication(context, AdsEntryPoint::class.java).ads()
    }
}
