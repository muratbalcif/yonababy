package com.yonababy.app.navigation

import com.yonababy.core.watchface.localization.localized

import androidx.activity.compose.BackHandler
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import com.yonababy.app.logging.AppLogger
import com.yonababy.app.logging.LogTags
import com.yonababy.app.logging.rememberAppLogger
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
import androidx.compose.ui.res.stringResource
import com.yonababy.app.R
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import android.app.Activity
import com.yonababy.app.analytics.Analytics
import com.yonababy.app.analytics.AnalyticsEvent
import com.yonababy.app.analytics.RouteAnalytics
import com.yonababy.app.analytics.accountKind
import com.yonababy.app.analytics.notificationTargetName
import com.yonababy.app.feature.ads.AdsController
import dagger.hilt.android.EntryPointAccessors
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import com.yonababy.app.feature.ads.page.BannerAd
import com.yonababy.app.feature.ads.page.LocalAdsOpen
import com.yonababy.app.feature.ads.page.LocalAdsSettings
import com.yonababy.app.feature.auth.page.CredentialsScreen
import com.yonababy.app.feature.auth.page.ForgotScreen
import com.yonababy.app.feature.auth.page.GuestScreen
import com.yonababy.app.feature.auth.page.IntroScreen
import com.yonababy.app.feature.auth.page.LinkScreen
import com.yonababy.app.feature.auth.page.WelcomeScreen
import com.yonababy.app.feature.couple.presentation.CoupleRoute
import com.yonababy.app.feature.daily.page.DailyScreen
import com.yonababy.app.feature.daily.presentation.ReadingsRoute
import com.yonababy.app.feature.dhikr.presentation.DhikrRoute
import com.yonababy.app.feature.forum.presentation.ForumRoute
import com.yonababy.app.feature.babyname.presentation.BabyNameRoute
import com.yonababy.app.feature.birth.page.StoryRoute
import com.yonababy.app.feature.home.presentation.HomeRoute
import com.yonababy.app.feature.journal.presentation.JournalRoute
import com.yonababy.app.feature.pregnancy.presentation.ContentPreferencesRoute
import com.yonababy.app.feature.pregnancy.presentation.PregnancyDatesRoute
import com.yonababy.app.feature.pregnancy.presentation.SetupRoute
import com.yonababy.app.feature.pregnancy.presentation.WeekRoute
import com.yonababy.app.feature.profile.presentation.AccountRoute
import com.yonababy.app.feature.profile.presentation.DeletionRoute
import com.yonababy.app.feature.profile.presentation.ProfileEditRoute
import com.yonababy.app.feature.profile.presentation.ProfileHomeRoute
import com.yonababy.app.feature.reminder.presentation.ReminderRoute
import com.yonababy.app.feature.settings.page.AboutScreen
import com.yonababy.app.BuildConfig
import com.yonababy.app.feature.notification.model.NotificationTarget
import com.yonababy.app.feature.notification.model.parseNotificationLink
import com.yonababy.app.feature.notification.presentation.NotificationChrome
import com.yonababy.app.feature.notification.page.NoticeOfferScreen
import com.yonababy.app.feature.notification.presentation.InboxRoute
import com.yonababy.app.feature.notification.presentation.NotificationSettingsRoute
import com.yonababy.app.feature.settings.page.PasswordChangeScreen
import com.yonababy.app.feature.settings.page.PasswordResetRequestScreen
import com.yonababy.app.feature.settings.page.PrivacyScreen
import com.yonababy.app.feature.settings.page.SettingsHomeScreen
import com.yonababy.app.feature.settings.page.SupportScreen
import com.yonababy.app.feature.spirit.presentation.SpiritRoute
import com.yonababy.app.ui.AppBottomBar
import com.yonababy.app.viewmodel.AppViewModel
import com.yonababy.app.ui.Clay
import com.yonababy.app.ui.Cream
import com.yonababy.app.ui.keyboardOverlap
import com.yonababy.app.ui.Route
import com.yonababy.app.ui.ScreenToolbar
import com.yonababy.app.state.UiState
import com.yonababy.app.ui.YonababyTheme
import com.yonababy.app.ui.MainTab
import com.yonababy.app.ui.activeTab
import com.yonababy.app.ui.mainTab
import com.yonababy.app.ui.routeTitle
import com.yonababy.app.ui.shellBackTarget
import com.yonababy.app.ui.showsShellToolbar

@Composable
fun AppNavHost() {
    val model: AppViewModel = hiltViewModel()
    val state by model.state.collectAsStateWithLifecycle()
    LaunchCoordinator()
    YonababyTheme {
        val activity = LocalContext.current as? Activity
        val ads = rememberAds()
        val logger = rememberAppLogger()
        val analytics = rememberAnalytics()
        val routes = rememberRouteAnalytics()
        val measurement by analytics.collectionEnabled.collectAsStateWithLifecycle()
        val imePx = WindowInsets.ime.getBottom(LocalDensity.current)
        val keyboard = imePx > 0
        LaunchedEffect(imePx) {
            if (BuildConfig.DEBUG) {
                logger.debug(LogTags.NAVIGATION, if (imePx > 0) "keyboard show height=$imePx" else "keyboard hide")
            }
        }
        val gate by ads.eligibility.collectAsStateWithLifecycle()
        val adsOpen = gate.allows(premium = false)
        LaunchedEffect(activity) { ads.attach(activity) }
        LaunchedEffect(state.userId) { ads.noteAccount(state.userId) }
        LaunchedEffect(state.route == Route.Loading) {
            if (state.route != Route.Loading) ads.onNavigationReady()
        }
        LaunchedEffect(state.route) { routes.onRoute(state.route) }
        LaunchedEffect(state.role) { analytics.setAccountKind(accountKind(state.role)) }
        CompositionLocalProvider(LocalAdsOpen provides adsOpen, LocalAdsSettings provides gate.settings) {
        NotificationChrome(
            route = state.route,
            adsOpen = adsOpen,
            keyboard = keyboard,
            onOpenLink = { openNotice(it, model, logger, analytics) },
            onShellVisible = model::syncNoticeAccess,
        ) {
        Surface(modifier = Modifier.fillMaxSize(), color = Cream) {
            val tab = activeTab(state.route, state.dailyOrigin, state.bagOrigin, state.prenatalOrigin, state.guideOrigin, state.journalOrigin)
            if (tab == null) {
                Column(Modifier.fillMaxSize().safeDrawingPadding()) {
                    Box(Modifier.weight(1f)) {
                        AuthRoutes(state, model)
                    }
                  //  if (!keyboard) BannerAd()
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
                                    if (state.route == Route.Profile) {
                                        IconButton(onClick = model::openSettings) {
                                            Icon(Icons.Outlined.Settings, contentDescription = stringResource(R.string.settings))
                                        }
                                    }
                                },
                            )
                        }
                    },
                    bottomBar = {
                        Column(Modifier.navigationBarsPadding()) {
                            AppBottomBar(tab, model::openTab)
                            //if (!keyboard) BannerAd()
                        }
                    },
                ) { innerPadding ->
                    BackHandler(enabled = shellBackTarget(state.route) != null || state.route == Route.Prenatal || state.route == Route.HospitalBag || state.route == Route.Guide) {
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
                                logger,
                                adsOn = adsOpen,
                                measurement = measurement,
                                onMeasurement = analytics::setCollectionEnabled,
                                analytics = analytics,
                                playReward = { onReward, onDismiss, onUnavailable ->
                                    ads.showRewarded(activity, onReward, onDismiss, onUnavailable)
                                },
                                playPhoto = { customData, done ->
                                    ads.showPhotoReward(activity, customData, { done(true) }, { done(false) }, { done(false) })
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
                    onStartGuest = model::continueAsGuest,
                    onLogin = model::openLogin,
                    onRetry = model::retrySession,
                    onAskRelease = model::askRelease,
                    onRelease = model::releaseSession,
                    onCancelRelease = model::cancelRelease,
                )
                Route.Intro -> IntroScreen(onGuest = model::continueAsGuest, onRegister = model::openRegister, busy = state.busy, error = state.error)
                Route.Guest -> {
                    BackHandler(onBack = model::backToWelcome)
                    GuestScreen(state, onBack = model::backToWelcome, onContinue = model::continueAsGuest)
                }
                Route.Login -> {
                    if (!(state.setupComplete && state.userId.isBlank())) {
                        BackHandler(onBack = model::backToWelcome)
                    }
                    CredentialsScreen(true, state, model::backToWelcome, { _, _, email, password, _ -> model.submitCredentials(true, "", "", email, password, "") }, model::openForgot, model::openRegister, model::openGuest, { _, _ -> model.continueWithGoogle(false, "", "") }, model::completeGoogleRegistration)
                }
                Route.Register -> {
                    BackHandler(onBack = model::backToWelcome)
                    CredentialsScreen(false, state, model::backToWelcome, { given, family, email, password, again -> model.submitCredentials(false, given, family, email, password, again) }, model::openForgot, model::openLogin, model::openGuest, { given, family -> model.continueWithGoogle(true, given, family) }, model::completeGoogleRegistration)
                }
                Route.Forgot -> {
                    BackHandler(onBack = model::openLogin)
                    ForgotScreen(state, model::requestPasswordReset, model::openLogin)
                }
                Route.Date -> SetupRoute(state)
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
    logger: AppLogger,
    adsOn: Boolean,
    measurement: Boolean,
    onMeasurement: (Boolean) -> Unit,
    analytics: Analytics,
    playReward: (onReward: () -> Unit, onDismiss: () -> Unit, onUnavailable: () -> Unit) -> Unit,
    playPhoto: (String, (Boolean) -> Unit) -> Unit,
    onAdChoices: (() -> Unit)?,
) {
    when (state.route) {
        Route.Home, Route.Pregnancy -> HomeRoute(
            state,
            onEditDate = model::openDate,
            onRegister = model::openRegister,
            onAskClose = model::askClose,
            onCancelClose = model::cancelClose,
            onRelease = model::releaseSession,
            onSpirit = { LaunchInbox.spiritStart = "hub"; LaunchInbox.publish(); model.openSpirit() },
            onBirth = { LaunchInbox.spiritStart = "birth"; LaunchInbox.publish(); model.openSpirit() },
            onSpiritDaily = { LaunchInbox.spiritStart = "daily"; LaunchInbox.publish(); model.openSpirit() },
            onSpiritPrayers = { LaunchInbox.spiritStart = "place:dua"; LaunchInbox.publish(); model.openSpirit() },
            onJournal = { LaunchInbox.showJournalList(); model.openJournal() },
            onOpenJournal = {
                LaunchInbox.showJournalList()
                model.openJournal()
            },
            onOpenLatest = { entry -> LaunchInbox.journalEntry = entry; LaunchInbox.publish(); model.openJournal() },
            onSpiritItem = { id -> LaunchInbox.spiritStart = "item:$id"; LaunchInbox.publish(); model.openSpirit() },
            onNotifications = model::openInbox,
            onBabyName = model::openBabyName,
            onForum = model::openForum,
            onOpenStory = model::openStory,
            onProfile = model::openProfile,
            onReminders = model::openReminders,
            onHospitalBag = { model.openHospitalBag() },
            onPrenatal = { model.openPrenatal() },
            onGuide = { model.openGuide(it) },
            onBabyDevelop = { model.openTab(MainTab.Pregnancy) },
        )
        Route.Story -> StoryRoute(state, model::backWithinShell) { entry ->
            LaunchInbox.journalEntry = entry
            LaunchInbox.publish()
            model.openJournal()
        }
        Route.BabyName -> BabyNameRoute(
            state.pregnancy?.babyName,
            model::backWithinShell,
        )
        Route.Content, Route.Spirit -> SpiritRoute(
            state.preferences.spirit,
            state.userId,
            state.pregnancy?.week,
            state.pregnancy?.day,
            model::openHome,
            model::openDhikr,
            onHospitalBag = { model.openHospitalBag("birth") },
            born = state.pregnancy?.status == "born",
            onNotifications = model::openInbox,
            onProfile = model::openProfile,
        )
        Route.Dhikr -> DhikrRoute(state.userId, model::backWithinShell)
        Route.Daily -> DailyScreen(
            if (state.dailyMissing) null else state.dailyFocus ?: state.dailyItem,
            if (state.dailyMissing) localized("loc_appnavhost_bu_icerik_artik_yayinda_degil") else state.dailyNotice,
            model::backWithinShell,
        )
        Route.Readings -> ReadingsRoute(state.dailyReadings, state.dailyDate, state.dailyNotice, model::backWithinShell)
        Route.Journal -> JournalRoute(state.userId, state.role == "guest", state.pregnancy?.babyName, model::backWithinShell, playPhoto)
        Route.HospitalBag -> com.yonababy.app.feature.hospitalbag.presentation.HospitalBagRoute(model::backWithinShell) { model.openGuide("dogum-oncesi-hekim-gorusmesi") }
        Route.Prenatal -> com.yonababy.app.feature.prenatal.presentation.PrenatalRoute(model::backWithinShell) { model.openGuide(it) }
        Route.Guide -> com.yonababy.app.feature.guide.presentation.GuideRoute(state.guideSlug, model::backWithinShell)
        Route.Reminders -> ReminderRoute(
            state.role == "guest",
            state.dailyNotify,
            state.dailyTime,
            model::openProfile,
            model::backWithinShell,
        )
        Route.Couple -> CoupleRoute(
            state.userId,
            { model.openRegisterReturning(Route.Couple) },
            model::openSpirit,
        )
        Route.Forum -> ForumRoute(
            state.role == "guest",
            state.userId,
            adsOn,
            model::openHome,
            model::openRegisterForForum,
            model::openLoginForForum,
            model::openNotifications,
            model::openProfile,
            playReward,
        )
        Route.Profile -> ProfileHomeRoute(
            state,
            model::openProfileEdit,
            model::openPregnancyDates,
            model::openSettings,
            model::openCouple,
            { model.openRegisterReturning(Route.Profile) },
            { model.openLoginReturning(Route.Profile) },
            onSupport = { model.openSupport() },
            onSignOut = model::releaseSession,
            onStory = model::openStory,
            onJournal = model::openJournal,
            onFavorites = {
                LaunchInbox.spiritStart = "favorites"
                LaunchInbox.publish()
                model.openSpirit()
            },
            onBabyName = model::openBabyName,
            onNotifications = model::openNotifications,
            onPrivacy = model::openPrivacy,
            onDeletion = model::openDeletion,
            onHospitalBag = { model.openHospitalBag() },
            onPrenatal = { model.openPrenatal() },
            onOpenForum = model::openForum,
        )
        Route.ProfileEdit -> ProfileEditRoute(state)
        Route.PregnancyDates -> PregnancyDatesRoute(state)
        Route.Settings -> SettingsHomeScreen(
            state,
            model::openAccount,
            model::openNotifications,
            model::openAppPreferences,
            model::openPrivacy,
            model::openSupport,
            model::openAbout,
            onCouple = model::openCouple,
            onPregnancy = model::openPregnancyDates,
            onStory = model::openStory,
            onHospitalBag = { model.openHospitalBag() },
            onPrenatal = { model.openPrenatal() },
            onBabyName = model::openBabyName,
            onJournal = model::openJournal,
            onFavorites = {
                LaunchInbox.spiritStart = "favorites"
                LaunchInbox.publish()
                model.openSpirit()
            },
            onEdit = model::openProfileEdit,
            onDeletion = model::openDeletion,
            onCommunity = { tab ->
                LaunchInbox.communityTab = tab
                model.openProfile()
            },
        )
        Route.Account -> AccountRoute(
            state,
            { model.openLoginReturning(Route.Account) },
            { model.openRegisterReturning(Route.Account) },
            model::openPassword,
            model::openPasswordReset,
            model::openDeletion,
            model::releaseSession,
            model::resendVerification,
            model::linkGoogleAccount,
        )
        Route.Password -> PasswordChangeScreen(state, model::changePassword)
        Route.PasswordReset -> PasswordResetRequestScreen(state, model::requestOwnPasswordReset)
        Route.Notifications -> NotificationSettingsRoute(
            state,
            model::openReminders,
            model::openInbox,
            model::allowNotices,
        )
        Route.Inbox -> InboxRoute(
            onBack = model::backWithinShell,
            onSettings = model::openNotifications,
        ) { link -> openNotice(link, model, logger, analytics) }
        Route.AppPreferences -> ContentPreferencesRoute(state)
        Route.Privacy -> PrivacyScreen(
            state.role == "guest",
            model::openDeletion,
            onAdChoices,
            measurement,
            onMeasurement,
        )
        Route.Support -> SupportScreen()
        Route.About -> AboutScreen()
        Route.Deletion -> DeletionRoute(state)
        Route.Link -> LinkScreen()
        is Route.Week -> WeekRoute(state, model::openJournal, model::openBabyName) { model.openGuide(it) }
        else -> Unit
    }
}

internal fun openNotice(
    link: String,
    model: AppViewModel,
    logger: AppLogger,
    analytics: Analytics,
): Boolean {
    if (model.state.value.route.mainTab() == null) {
        return false
    }
    val target = parseNotificationLink(link)
    analytics.track(AnalyticsEvent.NotificationOpened(notificationTargetName(target)))
    when (target) {
        null -> {
            if (BuildConfig.DEBUG) {
                logger.warn(LogTags.NAVIGATION, "invalid deeplink")
            }
            model.openHome()
        }
        NotificationTarget.Home, is NotificationTarget.Care -> model.openHome()
        is NotificationTarget.Daily -> model.requestDaily(target.id)
        is NotificationTarget.Week -> model.openLinkedWeek(target.week)
        is NotificationTarget.Spirit -> {
            if (target.id.contains('-')) {
                LaunchInbox.spiritStart = "item:${target.id}"
                LaunchInbox.publish()
            }
            model.openSpirit()
        }
        is NotificationTarget.Forum -> {
            LaunchInbox.forumTopicId = target.id
            LaunchInbox.forumReplyId = target.replyId
            LaunchInbox.publish()
            model.openForum()
        }
        NotificationTarget.Inbox -> model.openInbox()
        NotificationTarget.Subscription, NotificationTarget.Profile -> model.openProfile()
        NotificationTarget.Security -> model.openAccount()
        NotificationTarget.Couple -> model.openCouple()
    }
    return true
}

@EntryPoint
@InstallIn(SingletonComponent::class)
interface AdsEntryPoint {
    fun ads(): AdsController
}

@EntryPoint
@InstallIn(SingletonComponent::class)
interface AnalyticsEntryPoint {
    fun analytics(): Analytics

    fun routeAnalytics(): RouteAnalytics
}

@Composable
private fun rememberAnalytics(): Analytics {
    val context = LocalContext.current.applicationContext
    return remember(context) {
        EntryPointAccessors.fromApplication(context, AnalyticsEntryPoint::class.java).analytics()
    }
}

@Composable
private fun rememberRouteAnalytics(): RouteAnalytics {
    val context = LocalContext.current.applicationContext
    return remember(context) {
        EntryPointAccessors.fromApplication(context, AnalyticsEntryPoint::class.java).routeAnalytics()
    }
}

@Composable
private fun rememberAds(): AdsController {
    val context = LocalContext.current.applicationContext
    return remember(context) {
        EntryPointAccessors.fromApplication(context, AdsEntryPoint::class.java).ads()
    }
}
