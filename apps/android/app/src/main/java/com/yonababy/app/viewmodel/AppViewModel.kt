package com.yonababy.app.viewmodel

import com.yonababy.core.watchface.localization.localized

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.yonababy.app.analytics.Analytics
import com.yonababy.app.analytics.AnalyticsEvent
import com.yonababy.app.analytics.NoOpAnalytics
import com.yonababy.app.analytics.analyticsReason
import com.yonababy.app.api.ApiException
import com.yonababy.app.api.AuthSession
import com.yonababy.app.api.UserGlance
import com.yonababy.app.feature.auth.domain.repository.AuthRepository
import com.yonababy.app.feature.auth.model.CredentialGateway
import com.yonababy.app.feature.auth.presentation.CredentialFlows
import com.yonababy.app.feature.auth.presentation.EmailOutcome
import com.yonababy.app.feature.auth.presentation.GoogleOutcome
import com.yonababy.app.feature.auth.model.FieldErrors
import com.yonababy.app.feature.auth.model.accountAction
import com.yonababy.app.feature.auth.model.authFailureMessage
import com.yonababy.app.feature.auth.model.credentialFieldErrors
import com.yonababy.app.feature.auth.model.passwordChangeError
import com.yonababy.app.feature.auth.model.registrationFieldErrors
import com.yonababy.app.feature.notification.domain.DeviceNotifications
import com.yonababy.app.feature.notification.domain.repository.NotificationRepository
import com.yonababy.app.feature.notification.model.choiceAfterOpeningOsSettings
import com.yonababy.app.feature.notification.model.registerPushToken
import com.yonababy.app.feature.notification.model.showNoticeOffer
import com.yonababy.app.feature.profile.domain.repository.UserRepository
import com.yonababy.app.feature.profile.model.joinProfileName
import com.yonababy.app.feature.profile.model.profileNameError
import com.yonababy.app.session.SessionState
import com.yonababy.app.session.ShellSignal
import com.yonababy.app.session.ShellState
import com.yonababy.app.session.SessionManager
import com.yonababy.app.session.launchOnShell
import com.yonababy.app.session.rememberUser
import com.yonababy.app.state.UiState
import com.yonababy.app.ui.MainTab
import com.yonababy.app.ui.Route
import com.yonababy.app.ui.loadsDailyCatalog
import com.yonababy.app.ui.mainTab
import com.yonababy.app.ui.shellBackTarget
import com.yonababy.app.ui.tabRoot
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

@HiltViewModel
class AppViewModel @Inject constructor(
    private val sessions: SessionManager,
    private val auth: AuthRepository,
    private val users: UserRepository,
    private val notices: NotificationRepository,
    private val deviceNotifications: DeviceNotifications,
    private val shell: ShellState,
    private val credentials: CredentialGateway = CredentialGateway.Unavailable,
    private val analytics: Analytics = NoOpAnalytics,
) : ViewModel() {
    private val flows = CredentialFlows(sessions, credentials)
    private var pendingToken: String? = null
    private val stateFlow get() = shell.flow
    val state: StateFlow<UiState> = shell.state
    private var pendingSetup = false
    private var returnRoute: Route? = null
    private var inboxBack: Route? = null
    private var remindersFromHome = false
    private var sawSession = false

    init {
        viewModelScope.launch {
            shell.signals.collect { signal ->
                if (signal == ShellSignal.ArriveHome) {
                    arriveHome()
                }
            }
        }
        viewModelScope.launch {
            sessions.state.collect { session ->
                val signedIn = session !is SessionState.LoggedOut
                if (sawSession && !signedIn) {
                    returnRoute = null
                    dropHomeGate()
                    if (sessions.consumeVoluntary()) {
                        stateFlow.value = signedOutLogin()
                    } else if (stateFlow.value.route != Route.Welcome) {
                        stateFlow.value = UiState(route = Route.Welcome, error = localized("loc_appviewmodel_oturum_yenilenemedi"))
                    }
                }
                sawSession = signedIn
            }
        }
        restore()
    }

    fun requestDaily(id: String? = null) {
        shell.signal(ShellSignal.RequestDaily(id))
    }

    fun openIntro() = move(Route.Intro)
    fun openGuest() = move(Route.Guest)
    fun openLogin() = move(Route.Login)
    fun openRegister() {
        analytics.track(AnalyticsEvent.SignUpStarted)
        move(Route.Register)
    }
    fun openForgot() = move(Route.Forgot)
    fun openDate() = move(Route.Date)
    fun openHome() {
        returnRoute = null
        move(Route.Home)
    }

    fun openContent() = move(Route.Content)

    fun openHospitalBag(spiritReturn: String? = null) {
        val current = stateFlow.value
        val origin = if (current.route == Route.HospitalBag) current.bagOrigin ?: Route.Home else current.route
        stateFlow.update { it.copy(route = Route.HospitalBag, bagOrigin = origin, bagReturn = spiritReturn, error = null) }
    }

    fun openPrenatal() {
        val current = stateFlow.value
        val origin = if (current.route == Route.Prenatal) current.prenatalOrigin ?: Route.Home else current.route
        stateFlow.update { it.copy(route = Route.Prenatal, prenatalOrigin = origin, error = null) }
    }

    fun openGuide(slug: String? = null) {
        val current = stateFlow.value
        val origin = if (current.route == Route.Guide) current.guideOrigin ?: Route.Home else current.route
        stateFlow.update { it.copy(route = Route.Guide, guideOrigin = origin, guideSlug = slug, error = null) }
    }

    fun openTab(tab: MainTab) {
        val state = stateFlow.value
        val next = tabRoot(state.route, tab, state.dailyOrigin, state.bagOrigin, state.prenatalOrigin, state.guideOrigin, state.journalOrigin) ?: return
        shell.dailyBack = null
        stateFlow.update { it.copy(dailyOrigin = null, journalOrigin = null, bagOrigin = null, bagReturn = null, prenatalOrigin = null, guideOrigin = null, guideSlug = null) }
        when (next) {
            Route.Home -> openHome()
            Route.Pregnancy -> shell.signal(ShellSignal.OpenPregnancy)
            Route.Content -> openContent()
            Route.Forum -> openForum()
            Route.Profile -> openProfile()
            else -> move(next)
        }
    }

    fun backWithinShell() {
        if (stateFlow.value.route == Route.Journal) {
            val origin = stateFlow.value.journalOrigin ?: Route.Home
            stateFlow.update { it.copy(journalOrigin = null) }
            if (origin == Route.Home) openHome() else move(origin)
            return
        }
        if (stateFlow.value.route == Route.Guide) {
            val origin = stateFlow.value.guideOrigin ?: Route.Home
            stateFlow.update { it.copy(guideOrigin = null, guideSlug = null) }
            when (origin) {
                Route.Home -> openHome()
                Route.Profile -> openProfile()
                Route.Pregnancy -> shell.signal(com.yonababy.app.session.ShellSignal.OpenPregnancy)
                Route.Content, Route.Spirit -> openSpirit()
                else -> move(origin)
            }
            return
        }
        if (stateFlow.value.route == Route.Prenatal) {
            val origin = stateFlow.value.prenatalOrigin ?: Route.Home
            stateFlow.update { it.copy(prenatalOrigin = null) }
            when (origin) {
                Route.Home -> openHome()
                Route.Profile -> openProfile()
                Route.Pregnancy -> shell.signal(com.yonababy.app.session.ShellSignal.OpenPregnancy)
                else -> move(origin)
            }
            return
        }
        if (stateFlow.value.route == Route.HospitalBag) {
            val origin = stateFlow.value.bagOrigin ?: Route.Home
            val spirit = stateFlow.value.bagReturn
            stateFlow.update { it.copy(bagOrigin = null, bagReturn = null) }
            if (!spirit.isNullOrBlank()) {
                com.yonababy.app.navigation.LaunchInbox.spiritStart = spirit
                com.yonababy.app.navigation.LaunchInbox.publish()
            }
            when (origin) {
                Route.Home -> openHome()
                Route.Profile -> openProfile()
                Route.Spirit, Route.Content -> openSpirit()
                else -> move(origin)
            }
            return
        }
        if (stateFlow.value.route == Route.Inbox) {
            val back = inboxBack ?: Route.Home
            inboxBack = null
            if (back == Route.Home) openHome() else move(back)
            return
        }
        if (stateFlow.value.route == Route.Reminders && remindersFromHome) {
            remindersFromHome = false
            openHome()
            return
        }
        if (stateFlow.value.route == Route.Daily) {
            val listed = stateFlow.value.dailyOrigin ?: shell.dailyBack
            shell.dailyBack = null
            stateFlow.update { it.copy(dailyOrigin = null) }
            val target = listed ?: shellBackTarget(Route.Daily) ?: return
            when (target) {
                Route.Home -> openHome()
                Route.Content -> openContent()
                Route.Profile -> openProfile()
                Route.Pregnancy -> openHome()
                else -> move(target)
            }
            return
        }
        shell.dailyBack = null
        val target = shellBackTarget(stateFlow.value.route) ?: return
        when (target) {
            Route.Home -> openHome()
            Route.Pregnancy -> openHome()
            Route.Content -> openContent()
            Route.Profile -> openProfile()
            else -> move(target)
        }
    }

    fun openJournal() = stateFlow.update { current ->
        val origin = if (current.route == Route.Journal) current.journalOrigin ?: Route.Home else current.route
        current.copy(route = Route.Journal, journalOrigin = origin, error = null)
    }
    fun openBabyName() = move(Route.BabyName)
    fun openReminders() {
        val current = stateFlow.value.route
        if (current != Route.Reminders) remindersFromHome = current == Route.Home
        stateFlow.update { it.copy(route = Route.Reminders, error = null) }
    }
    fun openCouple() = stateFlow.update { it.copy(route = Route.Couple, error = null) }
    fun openForum() = stateFlow.update { it.copy(route = Route.Forum, error = null) }

    fun openRegisterReturning(route: Route) {
        returnRoute = route
        analytics.track(AnalyticsEvent.SignUpStarted)
        move(Route.Register)
    }

    fun openLoginReturning(route: Route) {
        returnRoute = route
        move(Route.Login)
    }

    fun openRegisterForForum() = openRegisterReturning(Route.Forum)
    fun openLoginForForum() = openLoginReturning(Route.Forum)

    fun openProfile() = move(Route.Profile)
    fun openProfileEdit() = move(Route.ProfileEdit)
    fun openPregnancyDates() {
        if (stateFlow.value.pregnancy?.status == "born") openStory() else move(Route.PregnancyDates)
    }

    fun openStory() = move(Route.Story)
    fun openSettings() = move(Route.Settings)
    fun openAccount() = move(Route.Account)
    fun openPassword() = move(Route.Password)
    fun openPasswordReset() = move(Route.PasswordReset)
    fun openNotifications() = move(Route.Notifications)

    fun openInbox() {
        val current = stateFlow.value.route
        if (current != Route.Inbox) {
            inboxBack = if (current == Route.Notifications || current == Route.Settings) current else Route.Home
        }
        move(Route.Inbox)
    }

    fun openLinkedWeek(week: Int) {
        shell.signal(ShellSignal.ShowWeek(week, force = true))
    }

    fun openAppPreferences() = move(Route.AppPreferences)
    fun openPrivacy() = move(Route.Privacy)
    fun openSupport() = move(Route.Support)
    fun openAbout() = move(Route.About)
    fun openDeletion() = move(Route.Deletion)
    fun openLink() = move(Route.Link)
    fun openSpirit() = move(Route.Spirit)
    fun openDhikr() = move(Route.Dhikr)

    fun backToWelcome() {
        val back = returnRoute
        if (back != null && sessions.hasSession()) {
            returnRoute = null
            move(back)
            return
        }
        returnRoute = null
        if (!sessions.hasSession() && sessions.hasEntered()) {
            if (stateFlow.value.route != Route.Login) {
                move(Route.Login)
            }
            return
        }
        move(Route.Welcome)
    }

    fun continueAsGuest() = launchOnShell(shell, sessions) {
        try {
            val created = sessions.continueAsGuest()
            rememberUser(shell, sessions, created.toGlance())
            analytics.track(AnalyticsEvent.GuestContinued)
            openAfterSession(setupWhenEmpty = true)
        } catch (error: ApiException) {
            analytics.track(AnalyticsEvent.FlowFailed("guest", analyticsReason(error.status)))
            throw error
        }
    }

    fun submitCredentials(
        login: Boolean,
        given: String,
        family: String,
        email: String,
        password: String,
        again: String,
    ) {
        val fields = if (login) {
            credentialFieldErrors(email, password)
        } else {
            registrationFieldErrors(given, family, email, password, again)
        }
        if (fields.given != null || fields.family != null || fields.email != null || fields.password != null || fields.passwordAgain != null) {
            stateFlow.update { it.copy(fields = fields) }
            return
        }
        val displayName = joinProfileName(given, family)
        launchOnShell(shell, sessions) {
            val current = stateFlow.value
            val upgrading = !login && accountAction(current.role, sessions.hasSession()) == "upgrade"
            try {
                val outcome = if (login) {
                    flows.emailLogin(email, password)
                } else {
                    flows.emailRegister(email, password, displayName, upgrading)
                }
                if (outcome is EmailOutcome.NeedRegistration) {
                    pendingToken = outcome.idToken
                    stateFlow.update {
                        it.copy(
                            route = Route.Register,
                            googlePending = true,
                            draftEmail = outcome.email,
                            error = null,
                            notice = localized("loc_appviewmodel_hesabini_tamamlamak_icin_adini_yaz"),
                            fields = FieldErrors(),
                        )
                    }
                    return@launchOnShell
                }
                val sessionUser = (outcome as EmailOutcome.Session).session
                if (outcome.notice != null) {
                    stateFlow.update { it.copy(notice = outcome.notice) }
                }
                rememberUser(shell, sessions, sessionUser.toGlance())
                try {
                    rememberUser(shell, sessions, users.profile())
                } catch (error: ApiException) {
                    if (error.status == 401 && !sessions.hasSession()) {
                        throw error
                    }
                }
                if (login) {
                    analytics.track(AnalyticsEvent.LoginCompleted)
                } else {
                    analytics.track(AnalyticsEvent.SignUpCompleted(if (upgrading) "upgrade" else "register"))
                }
                openAfterSession(setupWhenEmpty = !login)
            } catch (error: ApiException) {
                val flow = if (login) "login" else "sign_up"
                analytics.track(AnalyticsEvent.FlowFailed(flow, analyticsReason(error.status)))
                throw error
            }
        }
    }

    fun changePassword(current: String, next: String, again: String) {
        val nameError = passwordChangeError(current, next, again)
        if (nameError != null) {
            stateFlow.update { it.copy(error = nameError) }
            return
        }
        launchOnShell(shell, sessions) {
            sessions.changePassword(current, next)
            rememberUser(shell, sessions, users.profile())
            stateFlow.update {
                it.copy(
                    route = Route.Account,
                    notice = localized("loc_appviewmodel_parola_guncellendi_bu_cihazdaki_oturum_yenilendi"),
                    error = null,
                )
            }
        }
    }

    fun requestOwnPasswordReset() {
        val email = stateFlow.value.email
        if (email.isNullOrBlank()) {
            stateFlow.update { it.copy(error = localized("email_not_registered")) }
            return
        }
        requestPasswordReset(email)
    }

    fun continueWithGoogle(register: Boolean, given: String, family: String) {
        if (stateFlow.value.busy) return
        stateFlow.update { it.copy(busy = true, error = null) }
        viewModelScope.launch {
            try {
                val upgrading = register && accountAction(stateFlow.value.role, sessions.hasSession()) == "upgrade"
                when (val outcome = flows.google(joinProfileName(given, family).ifBlank { null }, upgrading)) {
                    GoogleOutcome.Cancelled -> stateFlow.update { it.copy(error = null) }
                    is GoogleOutcome.Failed -> stateFlow.update { it.copy(error = outcome.message) }
                    is GoogleOutcome.NeedRegistration -> holdGoogle(outcome.idToken, outcome.email)
                    is GoogleOutcome.Session -> acceptSession(outcome.session, setupWhenEmpty = outcome.isNewUser || register)
                }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: ApiException) {
                stateFlow.update { it.copy(error = error.message ?: localized("loc_appviewmodel_google_ile_giris_tamamlanamadi")) }
            } catch (error: Exception) {
                stateFlow.update { it.copy(error = localized("loc_appviewmodel_google_ile_giris_tamamlanamadi_tekrar_deneyin")) }
            } finally {
                stateFlow.update { it.copy(busy = false) }
            }
        }
    }

    fun completeGoogleRegistration(given: String, family: String) {
        if (stateFlow.value.busy) return
        val nameError = profileNameError(given, family)
        val fields = FieldErrors(
            given = when {
                given.trim().isEmpty() -> localized("loc_appviewmodel_adini_yaz")
                nameError != null -> nameError
                else -> null
            },
            family = if (family.trim().isEmpty()) localized("loc_appviewmodel_soyadini_yaz") else null,
        )
        if (fields.given != null || fields.family != null) {
            stateFlow.update { it.copy(fields = fields) }
            return
        }
        val token = pendingToken
        if (token.isNullOrBlank()) {
            stateFlow.update { it.copy(error = localized("loc_appviewmodel_google_oturumu_sona_erdi_google_ile_yeniden_giris_yapin"), googlePending = false) }
            return
        }
        stateFlow.update { it.copy(busy = true, error = null, fields = FieldErrors()) }
        viewModelScope.launch {
            try {
                val upgrading = accountAction(stateFlow.value.role, sessions.hasSession()) == "upgrade"
                val session = flows.complete(token, joinProfileName(given, family), upgrading)
                pendingToken = null
                acceptSession(session, setupWhenEmpty = true)
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: ApiException) {
                stateFlow.update { it.copy(error = error.message ?: localized("loc_appviewmodel_google_kaydi_tamamlanamadi")) }
            } catch (error: Exception) {
                stateFlow.update { it.copy(error = localized("loc_appviewmodel_google_kaydi_tamamlanamadi_tekrar_deneyin")) }
            } finally {
                stateFlow.update { it.copy(busy = false) }
            }
        }
    }

    fun resendVerification() = launchOnShell(shell, sessions) {
        val result = flows.verify()
        val failed = result.first == 0 || result.first >= 400
        stateFlow.update {
            it.copy(error = if (failed) result.second else null, notice = if (failed) null else result.second)
        }
    }

    fun linkGoogleAccount() = launchOnShell(shell, sessions) {
        when (val outcome = flows.linkGoogle()) {
            GoogleOutcome.Cancelled -> stateFlow.update { it.copy(error = null) }
            is GoogleOutcome.Failed -> stateFlow.update { it.copy(error = outcome.message) }
            is GoogleOutcome.NeedRegistration -> stateFlow.update { it.copy(error = localized("loc_appviewmodel_hesaplar_birlestirilmedi")) }
            is GoogleOutcome.Session -> {
                rememberUser(shell, sessions, outcome.session.toGlance())
                runCatching { rememberUser(shell, sessions, users.profile()) }
                stateFlow.update { it.copy(notice = localized("loc_appviewmodel_google_hesabi_baglandi"), error = null, hasGoogle = true) }
            }
        }
    }

    fun requestPasswordReset(email: String) = launchOnShell(shell, sessions) {
        val result = flows.reset(email)
        val failed = result.first == 0 || result.first >= 400
        stateFlow.update {
            it.copy(
                error = if (failed) result.second else null,
                notice = if (failed) null else result.second,
            )
        }
    }

    fun askClose() = stateFlow.update { it.copy(confirmClose = true, error = null) }
    fun cancelClose() = stateFlow.update { it.copy(confirmClose = false) }

    fun retrySession() {
        stateFlow.update { it.copy(weekEpoch = it.weekEpoch + 1) }
        restore()
    }

    fun askRelease() = stateFlow.update { it.copy(confirmRelease = true) }
    fun cancelRelease() = stateFlow.update { it.copy(confirmRelease = false) }

    fun releaseSession() {
        viewModelScope.launch {
            stateFlow.update { it.copy(busy = true, error = null, notice = null) }
            try {
                sessions.logout()
            } catch (error: CancellationException) {
                throw error
            } catch (_: Exception) {
            } finally {
                returnRoute = null
                dropHomeGate()
                if (!sessions.hasSession()) {
                    stateFlow.value = signedOutLogin()
                }
            }
        }
    }

    fun noticeAsked(): Boolean {
        val choice = notices.noticeChoice()
        return choice == "asked" || choice == "allow"
    }

    fun markNoticeAsked() {
        notices.saveNoticeChoice(choiceAfterOpeningOsSettings(notices.noticeChoice()))
    }

    fun skipNotices() {
        notices.saveNoticeChoice("skip")
        if (stateFlow.value.route == Route.NoticePrompt) {
            openHome()
        }
    }

    fun denyNotices() {
        notices.saveNoticeChoice("asked")
        if (stateFlow.value.route == Route.NoticePrompt) {
            openHome()
        }
    }

    fun allowNotices() {
        notices.saveNoticeChoice("allow")
        syncPushToken(reportFailure = true)
        if (stateFlow.value.route == Route.NoticePrompt) {
            openHome()
        }
        viewModelScope.launch {
            try {
                notices.saveNotificationTypes(true, null)
            } catch (error: CancellationException) {
                throw error
            } catch (error: ApiException) {
                stateFlow.update {
                    it.copy(error = authFailureMessage(error.status, error.message ?: ""))
                }
            }
        }
    }

    fun syncNoticeAccess() {
        val choice = notices.noticeChoice()
        if (choice != "allow" && choice != "asked") {
            return
        }
        if (!noticesEnabled()) {
            return
        }
        notices.saveNoticeChoice("allow")
        syncPushToken(reportFailure = false)
    }

    private fun restore() {
        if (!sessions.hasSession()) {
            stateFlow.value = if (sessions.hasEntered()) signedOutLogin() else UiState(route = Route.Welcome)
            return
        }
        sessions.markEntered()
        launchOnShell(shell, sessions) {
            try {
                rememberUser(shell, sessions, users.profile())
                openAfterSession(setupWhenEmpty = stateFlow.value.role == "guest")
            } catch (error: ApiException) {
                if (error.status == null) {
                    stateFlow.update {
                        it.copy(route = Route.Held, error = localized("loc_appviewmodel_baglanti_kurulamadi_kayitli_oturum_silinmedi"))
                    }
                } else {
                    sessions.clear()
                    stateFlow.value = UiState(
                        route = Route.Welcome,
                        error = authFailureMessage(error.status, error.message ?: ""),
                    )
                }
            }
        }
    }

    private suspend fun openAfterSession(setupWhenEmpty: Boolean) {
        pendingSetup = setupWhenEmpty
        val gate = kotlinx.coroutines.CompletableDeferred<Boolean>()
        shell.homeGate = gate
        stateFlow.update { it.copy(awaitingHome = true) }
        val needsDate = gate.await()
        if (!sessions.hasSession()) {
            return
        }
        val resume = returnRoute
        val pending = shell.pendingDaily
        shell.pendingDaily = false
        val focusId = shell.pendingDailyId
        shell.pendingDailyId = null
        val route = when {
            needsDate && pendingSetup -> Route.Date
            pending -> Route.Daily
            resume != null -> resume.also { returnRoute = null }
            else -> nextHomeRoute()
        }
        stateFlow.update { it.copy(route = route, error = null) }
        syncNoticeAccess()
        if (loadsDailyCatalog(route)) {
            shell.signal(ShellSignal.RefreshDaily(if (route == Route.Daily) focusId else null))
        }
    }

    private fun arriveHome() {
        val resume = returnRoute
        returnRoute = null
        stateFlow.update { it.copy(route = resume ?: nextHomeRoute()) }
    }

    private fun nextHomeRoute(): Route {
        val enabled = noticesEnabled()
        val choice = notices.noticeChoice()
        if (enabled && choice != "skip" && choice != "allow") {
            notices.saveNoticeChoice("allow")
            syncPushToken(reportFailure = false)
        }
        return if (showNoticeOffer(notices.noticeChoice(), enabled)) Route.NoticePrompt else Route.Home
    }

    private fun noticesEnabled(): Boolean = deviceNotifications.enabled()

    private fun syncPushToken(reportFailure: Boolean) {
        if (notices.noticeChoice() != "allow" || !noticesEnabled()) {
            return
        }
        registerPushToken(viewModelScope, notices::registerStoredPushToken) { message ->
            if (reportFailure) {
                stateFlow.update { it.copy(notice = message) }
            }
        }
    }

    private suspend fun acceptSession(sessionUser: AuthSession, setupWhenEmpty: Boolean) {
        rememberUser(shell, sessions, sessionUser.toGlance())
        try {
            rememberUser(shell, sessions, users.profile())
        } catch (error: ApiException) {
            if (error.status == 401 && !sessions.hasSession()) {
                throw error
            }
        }
        openAfterSession(setupWhenEmpty = setupWhenEmpty)
    }

    private fun holdGoogle(idToken: String, email: String) {
        pendingToken = idToken
        stateFlow.update {
            it.copy(
                route = Route.Register,
                googlePending = true,
                draftEmail = email,
                error = null,
                notice = localized("loc_appviewmodel_hesabini_tamamlamak_icin_adini_yaz"),
                fields = FieldErrors(),
            )
        }
    }

    private fun signedOutLogin() = UiState(route = Route.Login, setupComplete = true)

    private fun dropHomeGate() {
        val gate = shell.homeGate
        if (gate != null && !gate.isCompleted) {
            gate.cancel()
        }
        shell.homeGate = null
    }

    private fun move(route: Route) {
        pendingToken = null
        stateFlow.update {
            it.copy(
                route = route,
                error = null,
                notice = null,
                fields = FieldErrors(),
                confirmRelease = false,
                googlePending = false,
                draftEmail = "",
            )
        }
    }
}

private fun AuthSession.toGlance(): UserGlance = UserGlance(
    userId = userId,
    email = null,
    displayName = displayName,
    status = status,
    emailVerified = null,
    hasPassword = false,
    hasGoogle = false,
    deletion = null,
)
