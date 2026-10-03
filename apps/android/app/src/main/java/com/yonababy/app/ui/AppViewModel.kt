package com.yonababy.app.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.yonababy.app.api.ApiException
import com.yonababy.app.api.DeletionGlance
import com.yonababy.app.api.UserGlance
import com.yonababy.app.identity.accountAction
import com.yonababy.app.identity.authFailureMessage
import com.yonababy.app.identity.closeFailureMessage
import com.yonababy.app.identity.credentialFieldErrors
import com.yonababy.app.identity.FieldErrors
import com.yonababy.app.session.SessionRepository
import com.yonababy.app.week.ContentPreferences
import com.yonababy.app.week.PregnancySnapshot
import com.yonababy.app.week.WeekContent
import com.yonababy.app.week.sizeCard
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
    data object Intro : Route
    data object Guest : Route
    data object Login : Route
    data object Register : Route
    data object Forgot : Route
    data object Date : Route
    data object Home : Route
    data object Profile : Route
    data object Deletion : Route
    data object Link : Route
    data object Spirit : Route
    data class Week(val week: Int) : Route
}

data class WeekUi(
    val week: Int,
    val loading: Boolean,
    val failure: WeekFailure?,
    val payload: WeekPayload?,
    val cached: Boolean = false,
)

data class UiState(
    val route: Route = Route.Loading,
    val busy: Boolean = false,
    val error: String? = null,
    val fields: FieldErrors = FieldErrors(),
    val userId: String = "",
    val role: String = "guest",
    val email: String? = null,
    val name: String = "Misafir",
    val pregnancy: PregnancySnapshot? = null,
    val preferences: ContentPreferences = ContentPreferences(),
    val deletion: DeletionGlance? = null,
    val notice: String? = null,
    val homeNote: String? = null,
    val homeArticle: WeekContent? = null,
    val homeSizeLine: String? = null,
    val week: WeekUi? = null,
    val confirmRelease: Boolean = false,
    val confirmClose: Boolean = false,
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

    fun openIntro() = move(Route.Intro)
    fun openGuest() = move(Route.Guest)
    fun openLogin() = move(Route.Login)
    fun openRegister() = move(Route.Register)
    fun openForgot() = move(Route.Forgot)
    fun openDate() = move(Route.Date)
    fun openHome() = move(Route.Home)
    fun openProfile() = move(Route.Profile)
    fun openDeletion() = move(Route.Deletion)
    fun openLink() = move(Route.Link)
    fun openSpirit() = move(Route.Spirit)
    fun backToWelcome() = move(Route.Welcome)

    fun continueAsGuest() = launchBusy {
        val created = session.continueAsGuest()
        remember(created.toGlance())
        openAfterSession(setupWhenEmpty = true)
    }

    fun submitCredentials(login: Boolean, email: String, password: String) {
        val fields = credentialFieldErrors(email, password)
        if (fields.email != null || fields.password != null) {
            stateFlow.update { it.copy(fields = fields) }
            return
        }
        launchBusy {
            val current = stateFlow.value
            val sessionUser = if (login) {
                session.login(email, password)
            } else if (accountAction(current.role, session.hasSession()) == "upgrade") {
                session.upgrade(email, password)
            } else {
                session.register(email, password)
            }
            remember(sessionUser.toGlance())
            openAfterSession(setupWhenEmpty = !login)
        }
    }

    fun requestPasswordReset(email: String) = launchBusy {
        val result = session.passwordReset(email)
        val failed = result.first == 0 || result.first >= 400
        stateFlow.update { it.copy(error = if (failed) result.second else null, notice = if (failed) null else result.second) }
    }

    fun saveOnboarding(kind: String, date: String, preferences: ContentPreferences) {
        if (!ISO_DATE.matches(date)) {
            stateFlow.update { it.copy(error = "Bu tarih geçerli değil.") }
            return
        }
        launchBusy {
            val saved = session.savePregnancy(kind, date)
            val stored = session.savePreferences(preferences)
            session.saveOnboarding(saved, stored)
            val note = homeNote(saved, stored)
            stateFlow.update {
                it.copy(
                    pregnancy = saved,
                    preferences = stored,
                    route = Route.Home,
                    homeNote = note.text,
                    homeArticle = note.article,
                    homeSizeLine = note.sizeLine,
                    error = null,
                )
            }
        }
    }

    fun closePregnancy() = launchBusy {
        try {
            session.closePregnancy()
            val guest = stateFlow.value.role == "guest"
            stateFlow.update {
                it.copy(
                    pregnancy = null,
                    confirmClose = false,
                    notice = if (guest) null else "Gebelik kaydı kapatıldı.",
                    homeNote = null,
                    homeArticle = null,
                    homeSizeLine = null,
                )
            }
        } catch (error: ApiException) {
            stateFlow.update { it.copy(error = closeFailureMessage(error.status, error.message ?: "İşlem tamamlanamadı.")) }
        }
    }

    fun saveProfile(displayName: String) = launchBusy {
        remember(session.updateProfile(displayName))
    }

    fun requestDeletion() = launchBusy {
        val deletion = session.requestDeletion()
        stateFlow.update { it.copy(deletion = deletion) }
    }

    fun cancelDeletion() = launchBusy {
        val deletion = session.cancelDeletion()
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
                remember(session.me())
                openAfterSession(setupWhenEmpty = stateFlow.value.role == "guest")
            } catch (error: ApiException) {
                if (error.status == null) {
                    stateFlow.update { it.copy(route = Route.Held, error = "Bağlantı kurulamadı. Kayıtlı oturum silinmedi.") }
                } else {
                    session.clear()
                    stateFlow.value = UiState(route = Route.Welcome, error = authFailureMessage(error.status, error.message ?: ""))
                }
            }
        }
    }

    private suspend fun openAfterSession(setupWhenEmpty: Boolean) {
        val loaded = loadHome()
        val route = if (loaded.first == null && setupWhenEmpty) Route.Date else Route.Home
        val note = homeNote(loaded.first, loaded.second)
        stateFlow.update {
            it.copy(
                pregnancy = loaded.first,
                preferences = loaded.second,
                route = route,
                homeNote = note.text,
                homeArticle = note.article,
                homeSizeLine = note.sizeLine,
                error = null,
            )
        }
    }

    private suspend fun homeNote(pregnancy: PregnancySnapshot?, preferences: ContentPreferences): HomeNote {
        val week = pregnancy?.week
        if (week == null || pregnancy.day == null) {
            return HomeNote("Haftalık not, gebelik tarihi eklendiğinde hazırlanacak.", null)
        }
        if (!preferences.growth) {
            return HomeNote("Gebelik gelişimi kapalı.", null)
        }
        return try {
            val payload = session.week(week)
            HomeNote(
                payload.content?.summary ?: "Bu hafta için yayımlanmış bir gelişim notu yok. Kaynağı olmayan metin gösterilmez.",
                payload.content,
                sizeCard(payload)?.comparisonLine,
            )
        } catch (error: ApiException) {
            val cached = session.readWeek(week)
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
            val pregnancy = session.pregnancy()
            val preferences = session.preferences()
            if (pregnancy != null) {
                session.saveOnboarding(pregnancy, preferences)
            }
            pregnancy to preferences
        } catch (error: ApiException) {
            if (error.status != null) throw error
            session.readOnboarding() ?: (null to ContentPreferences())
        }
    }

    private fun showWeek(week: Int) {
        stateFlow.update {
            it.copy(route = Route.Week(week), week = WeekUi(week, loading = true, failure = null, payload = null), error = null)
        }
        viewModelScope.launch {
            val loaded = try {
                val payload = session.week(week)
                if (payload.content == null) session.clearWeek(week) else session.saveWeek(week, payload.content)
                WeekUi(week, loading = false, failure = null, payload = payload)
            } catch (error: ApiException) {
                val failure = if (error.status == null) WeekFailure.Offline else WeekFailure.Error
                val cached = session.readWeek(week)
                val payload = cached?.let { WeekPayload(week, null, "unknown", it, null) }
                WeekUi(week, loading = false, failure = failure, payload = payload, cached = cached != null)
            }
            stateFlow.update { current ->
                if ((current.route as? Route.Week)?.week != week) current else current.copy(week = loaded)
            }
        }
    }

    private fun remember(user: UserGlance) {
        session.remember(user)
        val name = user.displayName?.trim().orEmpty().ifBlank { if (user.status == "guest") "Misafir" else "" }
        stateFlow.update {
            it.copy(
                userId = user.userId.ifBlank { it.userId },
                role = user.status.ifBlank { it.role },
                email = user.email ?: it.email,
                name = name.ifBlank { "Misafir" },
                deletion = user.deletion ?: it.deletion,
            )
        }
    }

    private fun move(route: Route) {
        stateFlow.update { it.copy(route = route, error = null, notice = null, fields = FieldErrors(), confirmRelease = false) }
    }

    private fun launchBusy(block: suspend () -> Unit) {
        if (stateFlow.value.busy) return
        stateFlow.update { it.copy(busy = true, error = null, fields = FieldErrors()) }
        viewModelScope.launch {
            try {
                block()
            } catch (error: ApiException) {
                stateFlow.update { it.copy(error = authFailureMessage(error.status, error.message ?: "")) }
            } finally {
                stateFlow.update { it.copy(busy = false) }
            }
        }
    }

    private companion object {
        val ISO_DATE = Regex("""\d{4}-\d{2}-\d{2}""")
    }
}

private data class HomeNote(
    val text: String,
    val article: WeekContent?,
    val sizeLine: String? = null,
)

private fun com.yonababy.app.api.AuthSession.toGlance(): UserGlance = UserGlance(
    userId = userId,
    email = null,
    displayName = displayName,
    status = status,
    deletion = null,
)
