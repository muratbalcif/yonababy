package com.yonababy.app.feature.profile.viewmodel

import com.yonababy.core.watchface.localization.localized

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.yonababy.app.api.ApiException
import com.yonababy.app.feature.profile.domain.repository.UserRepository
import com.yonababy.app.feature.profile.model.joinProfileName
import com.yonababy.app.feature.profile.model.profileNameError
import com.yonababy.app.session.ShellState
import com.yonababy.app.session.SessionManager
import com.yonababy.app.session.launchOnShell
import com.yonababy.app.session.rememberUser
import com.yonababy.app.state.UiState
import com.yonababy.app.ui.Route
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

@HiltViewModel
class ProfileViewModel @Inject constructor(
    private val shell: ShellState,
    private val sessions: SessionManager,
    private val users: UserRepository,
) : ViewModel() {
    fun refreshIdentity() {
        if (!sessions.hasSession()) return
        viewModelScope.launch {
            try {
                rememberUser(shell, sessions, users.profile())
            } catch (error: ApiException) {
                if (error.status == 401 && !sessions.hasSession()) {
                    shell.flow.value = UiState(route = Route.Welcome, error = localized("loc_appviewmodel_oturum_yenilenemedi"))
                }
            }
        }
    }

    fun saveProfile(given: String, family: String) {
        val nameError = profileNameError(given, family)
        if (nameError != null) {
            shell.flow.update { it.copy(error = nameError) }
            return
        }
        launchOnShell(shell, sessions) {
            rememberUser(shell, sessions, users.updateProfile(joinProfileName(given, family)))
            shell.flow.update {
                it.copy(route = Route.Profile, notice = localized("loc_profileviewmodel_profil_kaydedildi"), error = null)
            }
        }
    }

    fun requestDeletion() = launchOnShell(shell, sessions) {
        val deletion = users.requestDeletion()
        shell.flow.update { it.copy(deletion = deletion) }
    }

    fun cancelDeletion() = launchOnShell(shell, sessions) {
        val deletion = users.cancelDeletion()
        shell.flow.update { it.copy(deletion = deletion) }
    }
}
