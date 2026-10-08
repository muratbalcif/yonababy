package com.yonababy.app.viewmodel

import androidx.lifecycle.ViewModel
import com.yonababy.app.feature.notification.model.choiceAfterOpeningOsSettings
import com.yonababy.app.feature.notification.model.registerPushToken
import com.yonababy.app.feature.notification.model.showNoticeOffer
import androidx.lifecycle.viewModelScope
import com.yonababy.app.api.ApiException
import com.yonababy.app.api.UserGlance
import com.yonababy.app.feature.auth.model.accountAction
import com.yonababy.app.feature.auth.model.authFailureMessage
import com.yonababy.app.feature.auth.model.closeFailureMessage
import com.yonababy.app.feature.auth.model.credentialFieldErrors
import com.yonababy.app.feature.auth.model.registrationFieldErrors
import com.yonababy.app.feature.profile.model.joinProfileName
import com.yonababy.app.feature.profile.model.pregnancyDateError
import com.yonababy.app.feature.profile.model.profileNameError
import com.yonababy.app.feature.auth.model.passwordChangeError
import com.yonababy.app.feature.auth.model.FieldErrors
import com.yonababy.app.feature.daily.DailyReminder
import com.yonababy.app.feature.daily.domain.repository.DailyRepository
import com.yonababy.app.feature.auth.domain.repository.AuthRepository
import com.yonababy.app.feature.notification.domain.DeviceNotifications
import com.yonababy.app.feature.notification.domain.repository.NotificationRepository
import com.yonababy.app.feature.pregnancy.domain.repository.PregnancyRepository
import com.yonababy.app.feature.profile.domain.repository.UserRepository
import com.yonababy.app.session.SessionManager
import com.yonababy.app.feature.pregnancy.model.ContentPreferences
import com.yonababy.app.feature.pregnancy.model.PregnancySnapshot
import com.yonababy.app.feature.pregnancy.model.WeekContent
import com.yonababy.app.feature.pregnancy.model.sizeCard
import com.yonababy.app.feature.pregnancy.model.WeekFailure
import com.yonababy.app.feature.pregnancy.model.WeekPayload
import com.yonababy.app.feature.pregnancy.WeekSession
import com.yonababy.app.feature.pregnancy.offlineWeekPayload
import com.yonababy.app.ui.MainTab
import com.yonababy.app.ui.Route
import com.yonababy.app.ui.loadsDailyCatalog
import com.yonababy.app.ui.mainTab
import com.yonababy.app.ui.shellBackTarget
import com.yonababy.app.ui.tabRoot
import com.yonababy.app.state.UiState
import com.yonababy.app.state.WeekUi
import kotlinx.coroutines.CancellationException
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class AppViewModel @Inject constructor(
    private val sessions: SessionManager,
    private val auth: AuthRepository,
    private val users: UserRepository,
    private val pregnancyRepo: PregnancyRepository,
    private val daily: DailyRepository,
    private val notices: NotificationRepository,
    private val deviceNotifications: DeviceNotifications,
    private val dailyReminder: DailyReminder,
) : ViewModel() {
    private val stateFlow = MutableStateFlow(UiState())
    val state: StateFlow<UiState> = stateFlow
    private val weekSession = WeekSession()
    private var pendingDaily = false
    private var pendingDailyId: String? = null
    private var dailyBack: Route? = null
    private var returnRoute: Route? = null
    private var inboxBack: Route? = null

    fun requestDaily(id: String? = null) {
        val current = stateFlow.value
        if (current.route == Route.Daily && !id.isNullOrBlank() && current.dailyFocus?.id == id) {
            viewModelScope.launch { openPendingDaily(id) }
            return
        }
        pendingDaily = true
        pendingDailyId = id
        if (current.route.mainTab() != null) {
            viewModelScope.launch { openPendingDaily() }
        }
    }

    private suspend fun openPendingDaily(sameId: String? = null) {
        val id = sameId ?: pendingDailyId
        pendingDaily = false
        pendingDailyId = null
        val focus = if (id.isNullOrBlank()) {
            null
        } else {
            try {
                daily.dailyById(id)
            } catch (_: ApiException) {
                null
            }
        }
        stateFlow.update { it.copy(route = Route.Daily, dailyFocus = focus) }
    }

    init {
        restore()
    }

    fun openIntro() = move(Route.Intro)
    fun openGuest() = move(Route.Guest)
    fun openLogin() = move(Route.Login)
    fun openRegister() = move(Route.Register)
    fun openForgot() = move(Route.Forgot)
    fun openDate() = move(Route.Date)
    fun openHome() {
        returnRoute = null
        move(Route.Home)
    }

    fun reloadHomeDevelopment() {
        val pregnancy = stateFlow.value.pregnancy
        val preferences = stateFlow.value.preferences
        viewModelScope.launch {
            val note = homeNote(pregnancy, preferences)
            stateFlow.update {
                it.copy(
                    homeNote = note.text,
                    homeArticle = note.article,
                    homeSizeLine = note.sizeLine,
                    homeLength = note.lengthLine,
                    homeWeight = note.weightLine,
                    homeComparison = note.comparisonName,
                )
            }
        }
    }

    fun openPregnancy() {
        val week = stateFlow.value.pregnancy?.week
        if (week == null) openBabyName() else showWeek(week)
    }

    fun openContent() = move(Route.Content)

    fun openTab(tab: MainTab) {
        dailyBack = null
        val next = tabRoot(stateFlow.value.route, tab) ?: return
        when (next) {
            Route.Home -> openHome()
            Route.Pregnancy -> openPregnancy()
            Route.Content -> openContent()
            Route.Forum -> openForum()
            Route.Profile -> openProfile()
            else -> move(next)
        }
    }

    fun backWithinShell() {
        if (stateFlow.value.route == Route.Inbox) {
            val back = inboxBack ?: Route.Home
            inboxBack = null
            if (back == Route.Home) openHome() else move(back)
            return
        }
        val listed = dailyBack
        if (stateFlow.value.route == Route.Daily && listed != null) {
            dailyBack = null
            move(listed)
            return
        }
        dailyBack = null
        val target = shellBackTarget(stateFlow.value.route) ?: return
        when (target) {
            Route.Home -> openHome()
            Route.Pregnancy -> openHome()
            Route.Content -> openContent()
            Route.Profile -> openProfile()
            else -> move(target)
        }
    }

    fun openDaily() {
        dailyBack = null
        stateFlow.update { it.copy(route = Route.Daily, dailyFocus = null, error = null) }
        viewModelScope.launch { refreshDaily() }
    }

    fun openReadings() {
        dailyBack = null
        move(Route.Readings)
        viewModelScope.launch { refreshDaily() }
    }

    fun openListedReading(id: String) {
        dailyBack = Route.Readings
        viewModelScope.launch {
            val focus = try {
                daily.dailyById(id)
            } catch (_: ApiException) {
                null
            }
            stateFlow.update { it.copy(route = Route.Daily, dailyFocus = focus, error = null) }
        }
    }

    fun openJournal() = stateFlow.update { it.copy(route = Route.Journal, error = null) }

    fun openBabyName() = move(Route.BabyName)

    fun applyBabyName(saved: PregnancySnapshot) {
        pregnancyRepo.saveOnboarding(saved, stateFlow.value.preferences)
        stateFlow.update { it.copy(pregnancy = saved, error = null) }
        openHome()
    }

    fun openReminders() = stateFlow.update { it.copy(route = Route.Reminders, error = null) }

    fun openCouple() = stateFlow.update { it.copy(route = Route.Couple, error = null) }

    fun openForum() = stateFlow.update { it.copy(route = Route.Forum, error = null) }

    fun openRegisterReturning(route: Route) {
        returnRoute = route
        move(Route.Register)
    }

    fun openLoginReturning(route: Route) {
        returnRoute = route
        move(Route.Login)
    }

    fun openRegisterForForum() = openRegisterReturning(Route.Forum)

    fun openLoginForForum() = openLoginReturning(Route.Forum)

    fun saveDailyNotification(enabled: Boolean, time: String) = launchBusy {
        val saved = notices.saveDailyNotification(enabled, time)
        val notice = if (saved.enabled) daily.dailyNotice().item else null
        dailyReminder.sync(saved.enabled, saved.time, notice)
        stateFlow.update { it.copy(dailyNotify = saved.enabled, dailyTime = saved.time ?: time) }
    }

    fun saveDailyCategory(category: String, enabled: Boolean) = launchBusy {
        val saved = daily.saveDailyCategories(mapOf(category to enabled))
        stateFlow.update { it.copy(dailyCategories = saved, error = null) }
    }

    fun openProfile() = move(Route.Profile)
    fun openProfileEdit() = move(Route.ProfileEdit)
    fun openPregnancyDates() = move(Route.PregnancyDates)
    fun openSettings() = move(Route.Settings)
    fun openAccount() {
        move(Route.Account)
        if (!sessions.hasSession()) {
            return
        }
        viewModelScope.launch {
            try {
                remember(users.profile())
            } catch (error: ApiException) {
                if (error.status == 401 && !sessions.hasSession()) {
                    weekSession.invalidate()
                    stateFlow.value = UiState(route = Route.Welcome, error = "Oturum yenilenemedi.")
                }
            }
        }
    }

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
        showWeek(week, true)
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
        if (back != null) {
            returnRoute = null
            move(back)
            return
        }
        move(Route.Welcome)
    }

    fun continueAsGuest() = launchBusy {
        val created = sessions.continueAsGuest()
        remember(created.toGlance())
        openAfterSession(setupWhenEmpty = true)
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
        launchBusy {
            val current = stateFlow.value
            val sessionUser = if (login) {
                sessions.login(email, password)
            } else if (accountAction(current.role, sessions.hasSession()) == "upgrade") {
                sessions.upgrade(email, password, displayName)
            } else {
                sessions.register(email, password, displayName)
            }
            remember(sessionUser.toGlance())
            try {
                remember(users.profile())
            } catch (error: ApiException) {
                if (error.status == 401 && !sessions.hasSession()) {
                    throw error
                }
            }
            openAfterSession(setupWhenEmpty = !login)
        }
    }

    fun changePassword(current: String, next: String, again: String) {
        val nameError = passwordChangeError(current, next, again)
        if (nameError != null) {
            stateFlow.update { it.copy(error = nameError) }
            return
        }
        launchBusy {
            sessions.changePassword(current, next)
            remember(users.profile())
            stateFlow.update {
                it.copy(
                    route = Route.Account,
                    notice = "Parola güncellendi. Bu cihazdaki oturum yenilendi.",
                    error = null
                )
            }
        }
    }

    fun requestOwnPasswordReset() {
        val email = stateFlow.value.email
        if (email.isNullOrBlank()) {
            stateFlow.update { it.copy(error = "E-posta kayıtlı değil") }
            return
        }
        requestPasswordReset(email)
    }

    fun requestPasswordReset(email: String) = launchBusy {
        val result = auth.requestPasswordReset(email)
        val failed = result.first == 0 || result.first >= 400
        stateFlow.update {
            it.copy(
                error = if (failed) result.second else null,
                notice = if (failed) null else result.second
            )
        }
    }

    fun saveOnboarding(kind: String, date: String, preferences: ContentPreferences) {
        val dateError = pregnancyDateError(date)
        if (dateError != null) {
            stateFlow.update { it.copy(error = dateError) }
            return
        }
        launchBusy {
            val saved = pregnancyRepo.savePregnancy(kind, date)
            val stored = pregnancyRepo.savePreferences(preferences)
            pregnancyRepo.saveOnboarding(saved, stored)
            val note = homeNote(saved, stored)
            stateFlow.update {
                it.copy(
                    pregnancy = saved,
                    preferences = stored,
                    route = returnRoute.also { returnRoute = null } ?: nextHomeRoute(),
                    homeNote = note.text,
                    homeArticle = note.article,
                    homeSizeLine = note.sizeLine,
                    homeLength = note.lengthLine,
                    homeWeight = note.weightLine,
                    homeComparison = note.comparisonName,
                    error = null,
                )
            }
        }
    }

    fun closePregnancy() = launchBusy {
        try {
            pregnancyRepo.closePregnancy()
            val guest = stateFlow.value.role == "guest"
            stateFlow.update {
                it.copy(
                    pregnancy = null,
                    confirmClose = false,
                    notice = if (guest) null else "Gebelik kaydı kapatıldı.",
                    homeNote = null,
                    homeArticle = null,
                    homeSizeLine = null,
                    homeLength = null,
                    homeWeight = null,
                    homeComparison = null,
                )
            }
        } catch (error: ApiException) {
            stateFlow.update {
                it.copy(
                    error = closeFailureMessage(
                        error.status,
                        error.message ?: "İşlem tamamlanamadı."
                    )
                )
            }
        }
    }

    fun saveProfile(given: String, family: String) {
        val nameError = profileNameError(given, family)
        if (nameError != null) {
            stateFlow.update { it.copy(error = nameError) }
            return
        }
        launchBusy {
            remember(users.updateProfile(joinProfileName(given, family)))
            stateFlow.update {
                it.copy(
                    route = Route.Profile,
                    notice = "Profil kaydedildi.",
                    error = null
                )
            }
        }
    }

    fun savePregnancyDates(kind: String, date: String) {
        val dateError = pregnancyDateError(date)
        if (kind != "lastPeriod" && kind != "due") {
            stateFlow.update { it.copy(error = "Tarih türü geçersiz.") }
            return
        }
        if (dateError != null) {
            stateFlow.update { it.copy(error = dateError) }
            return
        }
        launchBusy {
            val saved = pregnancyRepo.savePregnancy(kind, date)
            val note = homeNote(saved, stateFlow.value.preferences)
            stateFlow.update {
                it.copy(
                    pregnancy = saved,
                    notice = "Gebelik tarihi kaydedildi.",
                    homeNote = note.text,
                    homeArticle = note.article,
                    homeSizeLine = note.sizeLine,
                    homeLength = note.lengthLine,
                    homeWeight = note.weightLine,
                    homeComparison = note.comparisonName,
                    error = null,
                )
            }
            refreshDaily()
        }
    }

    fun saveContentPreference(field: String, enabled: Boolean) = launchBusy {
        val current = stateFlow.value.preferences
        val next = when (field) {
            "growth" -> current.copy(growth = enabled)
            "spirit" -> current.copy(spirit = enabled)
            "care" -> current.copy(care = enabled)
            "journal" -> current.copy(journal = enabled)
            else -> return@launchBusy
        }
        val saved = pregnancyRepo.savePreferences(next)
        stateFlow.update { it.copy(preferences = saved, error = null) }
    }

    fun requestDeletion() = launchBusy {
        val deletion = users.requestDeletion()
        stateFlow.update { it.copy(deletion = deletion) }
    }

    fun cancelDeletion() = launchBusy {
        val deletion = users.cancelDeletion()
        stateFlow.update { it.copy(deletion = deletion) }
    }

    fun askClose() = stateFlow.update { it.copy(confirmClose = true, error = null) }
    fun cancelClose() = stateFlow.update { it.copy(confirmClose = false) }

    fun openWeek() {
        val week = stateFlow.value.pregnancy?.week ?: return
        showWeek(week)
    }

    fun changeWeek(next: Int) {
        if (next !in 0..41) return
        showWeek(next)
    }

    fun retryWeek() {
        val week = (stateFlow.value.route as? Route.Week)?.week ?: return
        showWeek(week, force = true)
    }

    fun retrySession() {
        weekSession.invalidate()
        restore()
    }

    fun askRelease() = stateFlow.update { it.copy(confirmRelease = true) }
    fun cancelRelease() = stateFlow.update { it.copy(confirmRelease = false) }

    fun releaseSession() {
        viewModelScope.launch {
            stateFlow.update { it.copy(busy = true, error = null, notice = null) }
            try {
                sessions.logout()
            } finally {
                returnRoute = null
                weekSession.invalidate()
                stateFlow.value = UiState(route = Route.Welcome)
            }
        }
    }

    private fun restore() {
        if (!sessions.hasSession()) {
            weekSession.invalidate()
            stateFlow.value = UiState(route = Route.Welcome)
            return
        }
        launchBusy {
            try {
                remember(users.profile())
                openAfterSession(setupWhenEmpty = stateFlow.value.role == "guest")
            } catch (error: ApiException) {
                if (error.status == null) {
                    stateFlow.update {
                        it.copy(
                            route = Route.Held,
                            error = "Bağlantı kurulamadı. Kayıtlı oturum silinmedi."
                        )
                    }
                } else {
                    sessions.clear()
                    weekSession.invalidate()
                    stateFlow.value = UiState(
                        route = Route.Welcome,
                        error = authFailureMessage(error.status, error.message ?: "")
                    )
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
        viewModelScope.launch {
            try {
                notices.saveNotificationTypes(true, null)
            } catch (_: Exception) {
            }
        }
        if (stateFlow.value.route == Route.NoticePrompt) {
            openHome()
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

    private suspend fun openAfterSession(setupWhenEmpty: Boolean) {
        val loaded = loadHome()
        val resume = returnRoute
        val needsDate = loaded.first == null && setupWhenEmpty
        val route = when {
            needsDate -> Route.Date
            pendingDaily -> Route.Daily.also { pendingDaily = false }
            resume != null -> resume.also { returnRoute = null }
            else -> nextHomeRoute()
        }
        val note = homeNote(loaded.first, loaded.second)
        stateFlow.update {
            it.copy(
                pregnancy = loaded.first,
                preferences = loaded.second,
                route = route,
                homeNote = note.text,
                homeArticle = note.article,
                homeSizeLine = note.sizeLine,
                homeLength = note.lengthLine,
                homeWeight = note.weightLine,
                homeComparison = note.comparisonName,
                error = null,
            )
        }
        if (loadsDailyCatalog(route)) {
            refreshDaily()
        }
        syncNoticeAccess()
        val focusId = pendingDailyId
        pendingDailyId = null
        if (route == Route.Daily && !focusId.isNullOrBlank()) {
            val focus = try {
                daily.dailyById(focusId)
            } catch (_: ApiException) {
                null
            }
            stateFlow.update { it.copy(dailyFocus = focus) }
        }
    }

    private suspend fun refreshDaily() {
        try {
            val page = daily.daily()
            val pref = notices.dailyNotification()
            val categories = daily.dailyCategories()
            val notice = if (pref.enabled) daily.dailyNotice().item else null
            dailyReminder.sync(pref.enabled, pref.time, notice)
            stateFlow.update {
                it.copy(
                    dailyItem = page.item,
                    dailyReadings = page.readings,
                    dailyDate = page.date,
                    dailyNotice = null,
                    dailyNotify = pref.enabled,
                    dailyTime = pref.time ?: it.dailyTime,
                    dailyCategories = categories,
                )
            }
        } catch (error: ApiException) {
            stateFlow.update {
                it.copy(dailyNotice = if (error.status == null) "Bağlantı yok. Bugünün içeriği alınamadı." else error.message)
            }
        }
    }

    private suspend fun homeNote(
        pregnancy: PregnancySnapshot?,
        preferences: ContentPreferences
    ): HomeNote {
        val week = pregnancy?.week
        if (week == null || pregnancy.day == null) {
            return HomeNote("Haftalık not, gebelik tarihi eklendiğinde hazırlanacak.", null)
        }
        if (!preferences.growth) {
            return HomeNote("Gebelik gelişimi kapalı.", null)
        }
        return try {
            noteFrom(fetchWeek(week, force = false))
        } catch (error: CancellationException) {
            throw error
        } catch (error: ApiException) {
            val cached = pregnancyRepo.readWeek(week)
            val text = if (error.status == null) {
                if (cached == null) {
                    "Bağlantı yok. Bu haftanın notu için bağlantı gerekir."
                } else {
                    "Bağlantı yok. Son kaydedilen not gösteriliyor."
                }
            } else if (cached == null) {
                "Gelişim notu alınamadı."
            } else {
                "Gelişim notu alınamadı. Son kaydedilen not gösteriliyor."
            }
            HomeNote(text, cached)
        }
    }

    private suspend fun loadHome(): Pair<PregnancySnapshot?, ContentPreferences> {
        return try {
            val pregnancy = pregnancyRepo.pregnancy()
            val preferences = pregnancyRepo.preferences()
            if (pregnancy != null) {
                pregnancyRepo.saveOnboarding(pregnancy, preferences)
            }
            pregnancy to preferences
        } catch (error: ApiException) {
            if (error.status != null) throw error
            pregnancyRepo.readOnboarding() ?: (null to ContentPreferences())
        }
    }

    private fun showWeek(week: Int, force: Boolean = false) {
        val known = if (force) null else weekSession.cached(week)
        if (known != null) {
            stateFlow.update {
                it.copy(
                    route = Route.Week(week),
                    week = WeekUi(week, loading = false, failure = null, payload = known),
                    error = null
                )
            }
            return
        }
        stateFlow.update {
            it.copy(
                route = Route.Week(week),
                week = WeekUi(week, loading = true, failure = null, payload = null),
                error = null
            )
        }
        viewModelScope.launch {
            val loaded = try {
                val payload = fetchWeek(week, force)
                WeekUi(week, loading = false, failure = null, payload = payload)
            } catch (error: CancellationException) {
                return@launch
            } catch (error: ApiException) {
                val failure = if (error.status == null) WeekFailure.Offline else WeekFailure.Error
                val cached = pregnancyRepo.readWeek(week)
                val payload = cached?.let { offlineWeekPayload(week, it) }
                WeekUi(
                    week,
                    loading = false,
                    failure = failure,
                    payload = payload,
                    cached = cached != null
                )
            }
            stateFlow.update { current ->
                if ((current.route as? Route.Week)?.week != week) current else current.copy(week = loaded)
            }
        }
    }

    private suspend fun fetchWeek(week: Int, force: Boolean): WeekPayload {
        if (!force) {
            weekSession.cached(week)?.let { return it }
            weekSession.current(week)?.let { return it.await() }
        }
        val ticket = weekSession.begin(week, force)
        return try {
            val payload = pregnancyRepo.week(week)
            if (!weekSession.complete(ticket, payload)) {
                weekSession.current(week)?.await()
                    ?: weekSession.cached(week)
                    ?: throw CancellationException()
            } else {
                val content = payload.content
                if (content == null) pregnancyRepo.clearWeek(payload.week) else pregnancyRepo.saveWeek(
                    payload.week,
                    content
                )
                payload
            }
        } catch (error: CancellationException) {
            throw error
        } catch (error: Exception) {
            weekSession.fail(ticket, error)
            throw error
        }
    }

    private fun noteFrom(payload: WeekPayload): HomeNote {
        val card = sizeCard(payload)
        return HomeNote(
            payload.content?.summary
                ?: "Bu hafta için yayımlanmış bir gelişim notu yok. Kaynağı olmayan metin gösterilmez.",
            payload.content,
            card?.comparisonLine,
            card?.lengthLine,
            card?.weightLine,
            payload.size?.comparisonName?.takeIf { card != null },
        )
    }

    private fun remember(user: UserGlance) {
        sessions.remember(user)
        val storedName = user.displayName?.trim()?.ifBlank { null }
        val name = storedName ?: "Misafir"
        val guest = user.status == "guest"
        stateFlow.update {
            it.copy(
                userId = user.userId.ifBlank { it.userId },
                role = user.status.ifBlank { it.role },
                email = if (guest) null else user.email ?: it.email,
                emailVerified = if (guest) null else user.emailVerified ?: it.emailVerified,
                hasPassword = if (guest) false else user.hasPassword,
                hasGoogle = if (guest) false else user.hasGoogle,
                displayName = storedName,
                name = name,
                deletion = user.deletion ?: it.deletion,
            )
        }
    }

    private fun move(route: Route) {
        stateFlow.update {
            it.copy(
                route = route,
                error = null,
                notice = null,
                fields = FieldErrors(),
                confirmRelease = false
            )
        }
    }

    private fun launchBusy(block: suspend () -> Unit) {
        if (stateFlow.value.busy) return
        stateFlow.update { it.copy(busy = true, error = null, fields = FieldErrors()) }
        viewModelScope.launch {
            try {
                block()
            } catch (error: ApiException) {
                if (error.status == 401 && !sessions.hasSession()) {
                    weekSession.invalidate()
                    stateFlow.value = UiState(route = Route.Welcome, error = "Oturum yenilenemedi.")
                } else {
                    stateFlow.update {
                        it.copy(
                            error = authFailureMessage(
                                error.status,
                                error.message ?: ""
                            )
                        )
                    }
                }
            } finally {
                stateFlow.update { it.copy(busy = false) }
            }
        }
    }

}

private data class HomeNote(
    val text: String,
    val article: WeekContent?,
    val sizeLine: String? = null,
    val lengthLine: String? = null,
    val weightLine: String? = null,
    val comparisonName: String? = null,
)

private fun com.yonababy.app.api.AuthSession.toGlance(): UserGlance = UserGlance(
    userId = userId,
    email = null,
    displayName = displayName,
    status = status,
    emailVerified = null,
    hasPassword = false,
    hasGoogle = false,
    deletion = null,
)
