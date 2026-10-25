package com.yonababy.app.feature.daily.viewmodel

import com.yonababy.core.watchface.localization.localized

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.yonababy.app.api.ApiException
import com.yonababy.app.feature.daily.domain.DailyAlarm
import com.yonababy.app.feature.daily.domain.repository.DailyRepository
import com.yonababy.app.feature.notification.domain.repository.NotificationRepository
import com.yonababy.core.watchface.NoOpWatchFaceRelay
import com.yonababy.core.watchface.WatchFaceBook
import com.yonababy.core.watchface.watchSyncedLabel
import com.yonababy.app.session.ShellSignal
import java.time.Instant
import com.yonababy.app.session.ShellState
import com.yonababy.app.session.SessionManager
import com.yonababy.app.session.launchOnShell
import com.yonababy.app.ui.Route
import com.yonababy.app.ui.mainTab
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

@HiltViewModel
class DailyViewModel @Inject constructor(
    private val shell: ShellState,
    private val sessions: SessionManager,
    private val daily: DailyRepository,
    private val notices: NotificationRepository,
    private val dailyReminder: DailyAlarm,
    private val watch: WatchFaceBook = WatchFaceBook(NoOpWatchFaceRelay()),
) : ViewModel() {
    init {
        viewModelScope.launch {
            shell.signals.collect { signal ->
                when (signal) {
                    is ShellSignal.RefreshDaily -> refresh(signal.focusId)
                    is ShellSignal.RequestDaily -> requestDaily(signal.id)
                    else -> Unit
                }
            }
        }
    }

    fun requestDaily(id: String? = null) {
        val current = shell.flow.value
        if (current.route == Route.Daily && !id.isNullOrBlank() && current.dailyFocus?.id == id) {
            viewModelScope.launch { refreshOpenReading(id) }
            return
        }
        shell.pendingDaily = true
        shell.pendingDailyId = id
        if (current.route.mainTab() != null) {
            viewModelScope.launch { openPending() }
        }
    }

    fun loadForHome() {
        viewModelScope.launch { refresh(null) }
    }

    fun openToday() {
        val current = shell.flow.value
        val item = current.dailyItem ?: return
        val origin = if (current.route == Route.Daily) current.dailyOrigin ?: Route.Home else Route.Home
        shell.dailyBack = origin
        shell.flow.update {
            it.copy(route = Route.Daily, dailyOrigin = origin, dailyFocus = item, dailyMissing = false, error = null)
        }
    }

    fun openReadings() {
        shell.flow.update { it.copy(route = Route.Readings, dailyMissing = false, error = null) }
    }

    fun openListedReading(id: String) {
        val current = shell.flow.value
        val origin = if (current.route == Route.Daily) current.dailyOrigin ?: Route.Readings else current.route
        shell.dailyBack = origin
        val cached = current.dailyReadings.firstOrNull { it.id == id }
        if (cached != null) {
            shell.flow.update {
                it.copy(route = Route.Daily, dailyOrigin = origin, dailyFocus = cached, dailyMissing = false, error = null)
            }
            return
        }
        viewModelScope.launch {
            val focus = try {
                daily.dailyById(id)
            } catch (_: ApiException) {
                null
            }
            shell.flow.update {
                it.copy(route = Route.Daily, dailyOrigin = origin, dailyFocus = focus, dailyMissing = focus == null, error = null)
            }
        }
    }

    fun saveDailyNotification(enabled: Boolean, time: String) = launchOnShell(shell, sessions) {
        val saved = notices.saveDailyNotification(enabled, time)
        val notice = if (saved.enabled) daily.dailyNotice().item else null
        dailyReminder.sync(saved.enabled, saved.time, notice)
        shell.flow.update { it.copy(dailyNotify = saved.enabled, dailyTime = saved.time ?: time) }
    }

    fun saveDailyCategory(category: String, enabled: Boolean) = launchOnShell(shell, sessions) {
        val saved = daily.saveDailyCategories(mapOf(category to enabled))
        shell.flow.update { it.copy(dailyCategories = saved, error = null) }
    }

    private suspend fun refreshOpenReading(id: String) {
        val focus = try {
            daily.dailyById(id)
        } catch (_: ApiException) {
            null
        } ?: return
        shell.flow.update { it.copy(dailyFocus = focus, dailyMissing = false) }
    }

    private suspend fun openPending() {
        val id = shell.pendingDailyId
        shell.pendingDaily = false
        shell.pendingDailyId = null
        val focus = if (id.isNullOrBlank()) {
            null
        } else {
            try {
                daily.dailyById(id)
            } catch (_: ApiException) {
                null
            }
        }
        shell.dailyBack = null
        shell.flow.update { it.copy(route = Route.Daily, dailyOrigin = null, dailyFocus = focus, dailyMissing = false) }
    }

    private suspend fun refresh(focusId: String?) {
        try {
            val page = daily.daily()
            val pref = notices.dailyNotification()
            val categories = daily.dailyCategories()
            val notice = if (pref.enabled) daily.dailyNotice().item else null
            dailyReminder.sync(pref.enabled, pref.time, notice)
            shell.flow.update {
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
            watch.publishDaily(
                userId = sessions.userId(),
                title = page.item?.title.orEmpty(),
                summary = page.item?.summary.orEmpty(),
                syncedAt = Instant.now().toString(),
                syncedLabel = watchSyncedLabel(),
            )
        } catch (error: ApiException) {
            val userId = sessions.userId()
            if (userId.isNotBlank()) watch.fail(userId)
            shell.flow.update {
                it.copy(dailyNotice = if (error.status == null) localized("loc_dailyviewmodel_baglanti_yok_bugunun_icerigi_alinamadi") else error.message)
            }
        }
        if (shell.flow.value.route == Route.Daily && !focusId.isNullOrBlank()) {
            val focus = try {
                daily.dailyById(focusId)
            } catch (_: ApiException) {
                null
            }
            shell.flow.update { it.copy(dailyFocus = focus) }
        }
    }
}
