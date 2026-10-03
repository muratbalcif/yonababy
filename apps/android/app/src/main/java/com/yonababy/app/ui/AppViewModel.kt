package com.yonababy.app.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.yonababy.app.api.ApiException
import com.yonababy.app.session.SessionRepository
import com.yonababy.app.week.PregnancySnapshot
import com.yonababy.app.week.WeekFailure
import com.yonababy.app.week.WeekPayload
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

sealed interface Route {
    data object Loading : Route
    data object Welcome : Route
    data object Held : Route
    data object Guest : Route
    data object Date : Route
    data object Home : Route
    data class Week(val week: Int) : Route
}

data class WeekUi(
    val week: Int,
    val loading: Boolean,
    val failure: WeekFailure?,
    val payload: WeekPayload?,
)

data class UiState(
    val route: Route = Route.Loading,
    val busy: Boolean = false,
    val error: String? = null,
    val name: String = "Misafir",
    val pregnancy: PregnancySnapshot? = null,
    val week: WeekUi? = null,
    val confirmRelease: Boolean = false,
)

@HiltViewModel
class AppViewModel @Inject constructor(
    private val session: SessionRepository,
) : ViewModel() {
    private val stateFlow = MutableStateFlow(UiState())
    val state: StateFlow<UiState> = stateFlow

    init {
        restore()
    }

    fun openGuest() = move(Route.Guest)

    fun backToWelcome() = move(Route.Welcome)

    fun continueAsGuest() = launchBusy {
        val created = session.continueAsGuest()
        remember(created.displayName, created.status)
        openAfterSession()
    }

    fun saveDate(kind: String, date: String) {
        if (!ISO_DATE.matches(date)) {
            stateFlow.update { it.copy(error = "Bu tarih geçerli değil.") }
            return
        }
        launchBusy {
            val saved = session.savePregnancy(kind, date)
            stateFlow.update { it.copy(pregnancy = saved, route = Route.Home, error = null) }
        }
    }

    fun openDate() = move(Route.Date)

    fun openHome() = move(Route.Home)

    fun openWeek() {
        val week = stateFlow.value.pregnancy?.week ?: return
        showWeek(week)
    }

    fun changeWeek(next: Int) {
        if (next !in 0..MAX_WEEK) {
            return
        }
        showWeek(next)
    }

    fun retryWeek() {
        val week = (stateFlow.value.route as? Route.Week)?.week ?: return
        showWeek(week)
    }

    fun retrySession() = restore()

    fun askRelease() = stateFlow.update { it.copy(confirmRelease = true) }

    fun cancelRelease() = stateFlow.update { it.copy(confirmRelease = false) }

    fun releaseSession() = launchBusy {
        session.logout()
        stateFlow.value = UiState(route = Route.Welcome)
    }

    private fun restore() {
        if (!session.hasSession()) {
            stateFlow.value = UiState(route = Route.Welcome)
            return
        }
        launchBusy {
            try {
                val user = session.me()
                remember(user.displayName, user.status)
                openAfterSession()
            } catch (error: ApiException) {
                if (error.status == null) {
                    stateFlow.update { it.copy(route = Route.Held, error = "Bağlantı kurulamadı. Kayıtlı oturum silinmedi.") }
                } else {
                    session.clear()
                    stateFlow.value = UiState(route = Route.Welcome, error = error.message)
                }
            }
        }
    }

    private suspend fun openAfterSession() {
        val pregnancy = session.pregnancy()
        stateFlow.update {
            it.copy(
                pregnancy = pregnancy,
                route = if (pregnancy == null) Route.Date else Route.Home,
                error = null,
            )
        }
    }

    private fun showWeek(week: Int) {
        stateFlow.update {
            it.copy(
                route = Route.Week(week),
                week = WeekUi(week, loading = true, failure = null, payload = null),
                error = null,
            )
        }
        viewModelScope.launch {
            val loaded = try {
                WeekUi(week, loading = false, failure = null, payload = session.week(week))
            } catch (error: ApiException) {
                val failure = if (error.status == null) WeekFailure.Offline else WeekFailure.Error
                WeekUi(week, loading = false, failure = failure, payload = null)
            }
            stateFlow.update { current ->
                val visible = current.route as? Route.Week
                if (visible?.week != week) current else current.copy(week = loaded)
            }
        }
    }

    private fun remember(displayName: String?, status: String) {
        val name = displayName?.trim().orEmpty().ifBlank { if (status == "guest") "Misafir" else "" }
        stateFlow.update { it.copy(name = name.ifBlank { "Misafir" }) }
    }

    private fun move(route: Route) {
        stateFlow.update { it.copy(route = route, error = null, confirmRelease = false) }
    }

    private fun launchBusy(block: suspend () -> Unit) {
        stateFlow.update { it.copy(busy = true, error = null) }
        viewModelScope.launch {
            try {
                block()
            } catch (error: ApiException) {
                val message = if (error.status == null) "Bağlantı kurulamadı." else error.message ?: "İşlem tamamlanamadı."
                stateFlow.update { it.copy(error = message) }
            } finally {
                stateFlow.update { it.copy(busy = false) }
            }
        }
    }

    private companion object {
        val ISO_DATE = Regex("""\d{4}-\d{2}-\d{2}""")
        const val MAX_WEEK = 41
    }
}
