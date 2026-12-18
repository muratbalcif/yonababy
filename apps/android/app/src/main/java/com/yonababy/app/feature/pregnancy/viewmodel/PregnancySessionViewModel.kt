package com.yonababy.app.feature.pregnancy.viewmodel

import com.yonababy.core.watchface.localization.localized

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.yonababy.app.analytics.Analytics
import com.yonababy.app.analytics.AnalyticsEvent
import com.yonababy.app.analytics.NoOpAnalytics
import com.yonababy.app.analytics.analyticsReason
import com.yonababy.app.analytics.pregnancyDateSource
import com.yonababy.app.api.ApiException
import com.yonababy.app.feature.auth.model.closeFailureMessage
import com.yonababy.app.feature.pregnancy.WeekSession
import com.yonababy.app.feature.pregnancy.domain.repository.PregnancyRepository
import com.yonababy.app.feature.pregnancy.model.ContentPreferences
import com.yonababy.app.feature.pregnancy.model.birthDateIssue
import com.yonababy.app.feature.pregnancy.model.istanbulToday
import com.yonababy.app.feature.pregnancy.model.PregnancySnapshot
import com.yonababy.app.feature.pregnancy.model.WeekContent
import com.yonababy.app.feature.pregnancy.model.formatIsoDateTr
import com.yonababy.app.feature.pregnancy.model.WeekFailure
import com.yonababy.app.feature.pregnancy.model.WeekPayload
import com.yonababy.app.feature.pregnancy.model.sizeCard
import com.yonababy.app.feature.pregnancy.offlineWeekPayload
import com.yonababy.app.feature.profile.model.pregnancyDateError as profileDateError
import com.yonababy.app.session.SessionState
import com.yonababy.app.session.ShellSignal
import com.yonababy.app.session.ShellState
import com.yonababy.app.session.SessionManager
import com.yonababy.core.watchface.NoOpWatchFaceRelay
import com.yonababy.core.watchface.WatchFaceBook
import com.yonababy.core.watchface.watchSyncedLabel
import java.time.Instant
import com.yonababy.app.session.launchOnShell
import com.yonababy.app.state.WeekUi
import com.yonababy.app.ui.Route
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update

@HiltViewModel
class PregnancyViewModel @Inject constructor(
    private val shell: ShellState,
    private val sessions: SessionManager,
    private val pregnancyRepo: PregnancyRepository,
    private val weekSession: WeekSession,
    private val analytics: Analytics = NoOpAnalytics,
    private val watch: WatchFaceBook = WatchFaceBook(NoOpWatchFaceRelay()),
) : ViewModel() {
    private val homeLock = Mutex()
    private val birthFlow = MutableStateFlow(BirthDraft())
    val birth: StateFlow<BirthDraft> = birthFlow

    init {
        viewModelScope.launch {
            var epoch = shell.flow.value.weekEpoch
            var userId = shell.flow.value.userId
            shell.flow.collect { state ->
                if (state.weekEpoch != epoch || (userId.isNotBlank() && state.userId != userId)) {
                    weekSession.invalidate()
                }
                epoch = state.weekEpoch
                userId = state.userId
                if (state.awaitingHome) {
                    bootstrap()
                }
            }
        }
        viewModelScope.launch {
            shell.signals.collect { signal ->
                when (signal) {
                    ShellSignal.OpenPregnancy -> openFromTab()
                    is ShellSignal.ShowWeek -> showWeek(signal.week, signal.force)
                    else -> Unit
                }
            }
        }
    }

    fun saveOnboarding(kind: String, date: String, preferences: ContentPreferences) {
        val dateError = profileDateError(date)
        if (dateError != null) {
            shell.flow.update { it.copy(error = dateError) }
            return
        }
        launchOnShell(shell, sessions) {
            try {
                val saved = pregnancyRepo.savePregnancy(kind, date)
                val stored = pregnancyRepo.savePreferences(preferences)
                pregnancyRepo.saveOnboarding(saved, stored)
                writeHome(saved, stored)
                pregnancyDateSource(kind)?.let {
                    analytics.track(AnalyticsEvent.PregnancySetupCompleted(it))
                }
                analytics.track(AnalyticsEvent.OnboardingCompleted)
                shell.signal(ShellSignal.ArriveHome)
            } catch (error: ApiException) {
                analytics.track(AnalyticsEvent.FlowFailed("pregnancy_setup", analyticsReason(error.status)))
                throw error
            }
        }
    }

    fun openBirth(correcting: Boolean) {
        val pregnancy = shell.flow.value.pregnancy
        birthFlow.value = BirthDraft(
            open = true,
            correcting = correcting,
            date = if (correcting) pregnancy?.birthDate?.ifBlank { istanbulToday().toString() } ?: istanbulToday().toString() else istanbulToday().toString(),
            name = pregnancy?.babyName.orEmpty(),
        )
    }

    fun editBirthDate(value: String) = birthFlow.update { it.copy(date = value, error = null) }

    fun editBirthName(value: String) = birthFlow.update { it.copy(name = value) }

    fun dismissBirth() = birthFlow.update { it.copy(open = false) }

    fun submitBirth() {
        val draft = birthFlow.value
        val pregnancy = shell.flow.value.pregnancy
        val issue = birthDateIssue(draft.date, pregnancy?.startDate, istanbulToday())
        if (issue != null) {
            birthFlow.update { it.copy(date = draft.date, name = draft.name, error = issue, open = true) }
            return
        }
        val babyName = draft.name.trim().ifBlank { null }
        launchOnShell(shell, sessions) {
            try {
                val saved = if (draft.correcting) {
                    pregnancyRepo.correctBirth(draft.date, babyName)
                } else {
                    pregnancyRepo.recordBirth(draft.date, babyName)
                }
                writeHome(saved, shell.flow.value.preferences)
                birthFlow.value = BirthDraft()
            } catch (error: ApiException) {
                birthFlow.update {
                    it.copy(date = draft.date, name = draft.name, open = true, error = error.message ?: localized("loc_pregnancysessionviewmodel_dogum_kaydi_tamamlanamadi"))
                }
            }
        }
    }

    fun undoBirth() = launchOnShell(shell, sessions) {
        val saved = pregnancyRepo.undoBirth()
        writeHome(saved, shell.flow.value.preferences)
    }

    fun storyTitle(): String = pregnancyRepo.readStoryTitle()

    fun saveStoryTitle(title: String) = pregnancyRepo.saveStoryTitle(title)

    fun closePregnancy() = launchOnShell(shell, sessions) {
        try {
            pregnancyRepo.closePregnancy()
            val guest = shell.flow.value.role == "guest"
            shell.flow.update {
                it.copy(
                    pregnancy = null,
                    confirmClose = false,
                    notice = if (guest) null else localized("loc_pregnancysessionviewmodel_gebelik_kaydi_kapatildi"),
                    homeNote = null,
                    homeArticle = null,
                    homeSizeLine = null,
                    homeLength = null,
                    homeWeight = null,
                    homeComparison = null,
                )
            }
        } catch (error: ApiException) {
            shell.flow.update {
                it.copy(error = closeFailureMessage(error.status, error.message ?: localized("loc_networkcall_islem_tamamlanamadi")))
            }
        }
    }

    fun savePregnancyDates(kind: String, date: String) {
        val dateError = profileDateError(date)
        if (kind != "lastPeriod" && kind != "due") {
            shell.flow.update { it.copy(error = localized("loc_pregnancysessionviewmodel_tarih_turu_gecersiz")) }
            return
        }
        if (dateError != null) {
            shell.flow.update { it.copy(error = dateError) }
            return
        }
        launchOnShell(shell, sessions) {
            val saved = pregnancyRepo.savePregnancy(kind, date)
            writeHome(saved, shell.flow.value.preferences, notice = localized("loc_pregnancysessionviewmodel_gebelik_tarihi_kaydedildi"))
            shell.signal(ShellSignal.RefreshDaily())
        }
    }

    fun saveContentPreference(field: String, enabled: Boolean) = launchOnShell(shell, sessions) {
        val current = shell.flow.value.preferences
        val next = when (field) {
            "growth" -> current.copy(growth = enabled)
            "spirit" -> current.copy(spirit = enabled)
            "care" -> current.copy(care = enabled)
            "journal" -> current.copy(journal = enabled)
            else -> return@launchOnShell
        }
        val saved = pregnancyRepo.savePreferences(next)
        shell.flow.update { it.copy(preferences = saved, error = null) }
    }

    fun applyBabyName(saved: PregnancySnapshot) {
        pregnancyRepo.saveOnboarding(saved, shell.flow.value.preferences)
        shell.flow.update { it.copy(pregnancy = saved, error = null, notice = null) }
    }

    fun refreshForNewDay() {
        viewModelScope.launch {
            val userId = sessions.userId()
            if (userId.isBlank()) return@launch
            try {
                val loaded = loadHome()
                val note = homeNote(loaded.pregnancy, loaded.preferences)
                publishWatch(loaded.pregnancy, note, loaded.fresh)
                shell.flow.update {
                    it.copy(pregnancy = loaded.pregnancy, preferences = loaded.preferences).copyNote(note)
                }
            } catch (error: CancellationException) {
                throw error
            } catch (error: ApiException) {
                if (error.status == null) watch.fail(userId)
            }
        }
    }

    fun reloadHomeDevelopment() {
        val pregnancy = shell.flow.value.pregnancy
        val preferences = shell.flow.value.preferences
        viewModelScope.launch {
            val note = homeNote(pregnancy, preferences)
            shell.flow.update { it.copyNote(note) }
        }
    }

    fun openWeek() {
        val week = shell.flow.value.pregnancy?.week ?: return
        showWeek(week)
    }

    fun changeWeek(next: Int) {
        if (next !in 0..41) return
        showWeek(next)
    }

    fun retryWeek() {
        val week = (shell.flow.value.route as? Route.Week)?.week ?: return
        showWeek(week, force = true)
    }

    private fun openFromTab() {
        val pregnancy = shell.flow.value.pregnancy
        if (pregnancy?.status == "born") {
            shell.flow.update { it.copy(route = Route.Home, error = null, notice = null) }
            return
        }
        val week = pregnancy?.week
        if (week == null) {
            shell.flow.update {
                it.copy(route = Route.BabyName, error = null, notice = null)
            }
        } else {
            showWeek(week)
        }
    }

    private suspend fun bootstrap() {
        if (!shell.flow.value.awaitingHome) return
        homeLock.withLock {
            if (!shell.flow.value.awaitingHome) return
            try {
                val loaded = loadHome()
                val note = homeNote(loaded.pregnancy, loaded.preferences)
                shell.flow.update {
                    it.copy(
                        pregnancy = loaded.pregnancy,
                        preferences = loaded.preferences,
                        awaitingHome = false,
                    ).copyNote(note)
                }
                publishWatch(loaded.pregnancy, note, loaded.fresh)
                shell.homeGate?.complete(loaded.pregnancy == null)
            } catch (error: CancellationException) {
                throw error
            } catch (error: ApiException) {
                shell.flow.update { it.copy(awaitingHome = false) }
                val gate = shell.homeGate
                if (gate != null && !gate.isCompleted) {
                    gate.completeExceptionally(error)
                }
            }
        }
    }

    private suspend fun writeHome(
        saved: PregnancySnapshot,
        preferences: ContentPreferences,
        notice: String? = null,
    ) {
        val note = homeNote(saved, preferences)
        publishWatch(saved, note, fresh = true)
        shell.flow.update {
            it.copy(
                pregnancy = saved,
                preferences = preferences,
                notice = notice ?: it.notice,
                error = null,
            ).copyNote(note)
        }
    }

    private suspend fun loadHome(): LoadedHome {
        return try {
            val pregnancy = pregnancyRepo.pregnancy()
            val preferences = pregnancyRepo.preferences()
            if (pregnancy != null) {
                pregnancyRepo.saveOnboarding(pregnancy, preferences)
            }
            LoadedHome(pregnancy, preferences, fresh = true)
        } catch (error: ApiException) {
            if (error.status != null) throw error
            val cached = pregnancyRepo.readOnboarding()
            LoadedHome(cached?.first, cached?.second ?: ContentPreferences(), fresh = false)
        }
    }

    private fun publishWatch(pregnancy: PregnancySnapshot?, note: HomeNote, fresh: Boolean) {
        val userId = sessions.userId()
        if (userId.isBlank()) return
        if (!fresh) {
            watch.fail(userId)
            return
        }
        val development = note.article?.babyDevelopment?.takeIf { it.isNotBlank() }
            ?: note.article?.summary.orEmpty()
        val week = pregnancy?.week
        val day = pregnancy?.day
        watch.publishPregnancy(
            userId = userId,
            accountStatus = if (sessions.state.value is SessionState.Guest) "guest" else "registered",
            week = week,
            day = day,
            weekLine = if (week != null && day != null) localized("loc_pregnancysessionviewmodel_hafta_gun", week, day) else null,
            dueLine = pregnancy?.dueDate?.takeIf { it.isNotBlank() }?.let { localized("loc_homesections_tahmini_dogum", formatIsoDateTr(it)) },
            daysRemaining = pregnancy?.daysRemaining,
            development = development,
            developmentMissing = development.isBlank(),
            syncedAt = Instant.now().toString(),
            syncedLabel = watchSyncedLabel(),
            pregnancyStatus = pregnancy?.status.orEmpty(),
            length = note.lengthAmount.orEmpty(),
            weight = note.weightAmount.orEmpty(),
        )
    }

    private fun showWeek(week: Int, force: Boolean = false) {
        val known = if (force) null else weekSession.cached(week)
        if (known != null) {
            shell.flow.update {
                it.copy(
                    route = Route.Week(week),
                    week = WeekUi(week, loading = false, failure = null, payload = known),
                    error = null,
                )
            }
            return
        }
        shell.flow.update {
            it.copy(
                route = Route.Week(week),
                week = WeekUi(week, loading = true, failure = null, payload = null),
                error = null,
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
                val saved = pregnancyRepo.readCachedWeek(week)
                val cached = pregnancyRepo.readWeek(week)
                val payload = saved ?: cached?.let { offlineWeekPayload(week, it) }
                WeekUi(week, loading = false, failure = failure, payload = payload, cached = payload != null)
            }
            shell.flow.update { current ->
                if ((current.route as? Route.Week)?.week != week) current else current.copy(week = loaded)
            }
        }
    }

    // Cihazdaki kopya yalnız istek başarısız olunca kullanılır; yoksa sonradan yayımlanan ölçüler hiç görünmez.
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
                pregnancyRepo.saveWeek(payload)
                payload
            }
        } catch (error: CancellationException) {
            throw error
        } catch (error: Exception) {
            weekSession.fail(ticket, error)
            throw error
        }
    }

    private suspend fun homeNote(pregnancy: PregnancySnapshot?, preferences: ContentPreferences): HomeNote {
        if (pregnancy?.status == "born") {
            return HomeNote(localized("loc_pregnancysessionviewmodel_hamilelik_anilarin_duruyor"), null)
        }
        val week = pregnancy?.week
        if (week == null || pregnancy.day == null) {
            return HomeNote(localized("loc_pregnancysessionviewmodel_haftalik_not_gebelik_tarihi_eklendiginde_hazirlanacak"), null)
        }
        if (!preferences.growth) {
            return HomeNote(localized("pregnancy_development_turned_off"), null)
        }
        return try {
            noteFrom(fetchWeek(week, force = false))
        } catch (error: CancellationException) {
            throw error
        } catch (error: ApiException) {
            val cached = pregnancyRepo.readWeek(week)
            val text = if (error.status == null) {
                if (cached == null) localized("loc_pregnancysessionviewmodel_baglanti_yok_bu_haftanin_notu_icin_baglanti_gerekir")
                else localized("loc_pregnancysessionviewmodel_baglanti_yok_son_kaydedilen_not_gosteriliyor")
            } else if (cached == null) {
                localized("loc_apimodels_gelisim_notu_alinamadi")
            } else {
                localized("loc_pregnancysessionviewmodel_gelisim_notu_alinamadi_son_kaydedilen_not_gosteriliyor")
            }
            pregnancyRepo.readCachedWeek(week)?.let { noteFrom(it).copy(text = text) } ?: HomeNote(text, cached)
        }
    }

    private fun noteFrom(payload: WeekPayload): HomeNote {
        val card = sizeCard(payload)
        return HomeNote(
            payload.content?.summary ?: localized("loc_pregnancysessionviewmodel_bu_hafta_icin_yayimlanmis_bir_gelisim_notu_yok_kaynagi_olmayan_me"),
            payload.content,
            card?.comparisonLine,
            card?.lengthLine,
            card?.weightLine,
            payload.size?.comparisonName?.takeIf { card != null },
            card?.lengthAmount,
            card?.weightAmount,
        )
    }
}

private data class LoadedHome(
    val pregnancy: PregnancySnapshot?,
    val preferences: ContentPreferences,
    val fresh: Boolean,
)

data class BirthDraft(
    val open: Boolean = false,
    val correcting: Boolean = false,
    val date: String = "",
    val name: String = "",
    val error: String? = null,
)

private data class HomeNote(
    val text: String,
    val article: WeekContent?,
    val sizeLine: String? = null,
    val lengthLine: String? = null,
    val weightLine: String? = null,
    val comparisonName: String? = null,
    val lengthAmount: String? = null,
    val weightAmount: String? = null,
)

private fun com.yonababy.app.state.UiState.copyNote(note: HomeNote) = copy(
    homeNote = note.text,
    homeArticle = note.article,
    homeSizeLine = note.sizeLine,
    homeLength = note.lengthLine,
    homeWeight = note.weightLine,
    homeComparison = note.comparisonName,
)
