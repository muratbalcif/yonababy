package com.yonababy.app.session

import com.yonababy.core.watchface.localization.localized

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.yonababy.app.api.ApiException
import com.yonababy.app.api.UserGlance
import com.yonababy.app.feature.auth.model.FieldErrors
import com.yonababy.app.feature.auth.model.authFailureMessage
import com.yonababy.app.state.UiState
import com.yonababy.app.ui.Route
import com.yonababy.app.ui.mainTab
import kotlinx.coroutines.CancellationException
import retrofit2.HttpException
import java.io.IOException
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

internal fun rememberUser(shell: ShellState, sessions: SessionManager, user: UserGlance) {
    sessions.remember(user)
    val storedName = user.displayName?.trim()?.ifBlank { null }
    val name = storedName ?: localized("loc_uistate_misafir")
    val guest = user.status == "guest"
    shell.flow.update { current ->
        current.copy(
            userId = user.userId.ifBlank { current.userId },
            role = user.status.ifBlank { current.role },
            email = if (guest) null else user.email ?: current.email,
            emailVerified = if (guest) null else user.emailVerified ?: current.emailVerified,
            hasPassword = if (guest) false else user.hasPassword,
            hasGoogle = if (guest) false else user.hasGoogle,
            displayName = storedName,
            name = name,
            deletion = user.deletion ?: current.deletion,
        )
    }
}

internal fun ViewModel.launchOnShell(
    shell: ShellState,
    sessions: SessionManager,
    block: suspend () -> Unit,
) {
    val stateFlow = shell.flow
    if (stateFlow.value.busy) return
    stateFlow.update { it.copy(busy = true, error = null, fields = FieldErrors()) }
    viewModelScope.launch {
        try {
            block()
        } catch (error: ApiException) {
            if (error.status == 401 && !sessions.hasSession() && stateFlow.value.route.mainTab() != null) {
                stateFlow.value = if (sessions.hasEntered()) {
                    UiState(route = Route.Login, setupComplete = true, error = localized("loc_appviewmodel_oturum_yenilenemedi"))
                } else {
                    UiState(route = Route.Welcome, error = localized("loc_appviewmodel_oturum_yenilenemedi"))
                }
            } else {
                stateFlow.update {
                    it.copy(error = authFailureMessage(error.status, error.message ?: ""))
                }
            }
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (error: HttpException) {
            val message = if (error.code() in 500..599) {
                localized("loc_shellwork_sunucuya_su_anda_ulasilamiyor_lutfen_biraz_sonra_tekrar_deneyin")
            } else {
                localized("loc_shellwork_islem_tamamlanamadi_http", error.code())
            }
            stateFlow.update { it.copy(error = message) }
        } catch (_: IOException) {
            stateFlow.update { it.copy(error = localized("loc_shellwork_baglanti_kurulamadi_internet_baglantinizi_kontrol_edin")) }
        } finally {
            stateFlow.update { it.copy(busy = false) }
        }
    }
}
