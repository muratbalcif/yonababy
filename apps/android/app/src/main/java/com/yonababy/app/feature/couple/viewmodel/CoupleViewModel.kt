package com.yonababy.app.feature.couple.viewmodel

import com.yonababy.app.feature.couple.state.CoupleUi

import com.yonababy.app.ui.*

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.yonababy.app.api.ApiException
import com.yonababy.app.feature.couple.model.CouplePreview
import com.yonababy.app.feature.couple.model.CoupleSpace
import com.yonababy.app.feature.couple.model.CoupleStatus
import com.yonababy.app.feature.reminder.model.localNowStamp
import com.yonababy.app.feature.couple.domain.repository.CoupleRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import com.yonababy.app.feature.couple.model.CoupleReminderWrite
import javax.inject.Inject

@HiltViewModel
class CoupleViewModel @Inject constructor(
    private val couples: CoupleRepository,
) : ViewModel(), com.yonababy.app.feature.couple.presentation.CoupleActions {
    private val stateFlow = MutableStateFlow(CoupleUi())
    val state: StateFlow<CoupleUi> = stateFlow

    override fun load() {
        viewModelScope.launch {
            stateFlow.update {
                it.copy(loading = true, error = null, status = null, tokenOnce = null, mailSent = false, preview = null, space = null)
            }
            try {
                val status = couples.coupleStatus()
                val space = if (status.ownedStatus == "active" || status.joined) couples.coupleSpace() else null
                stateFlow.update { it.copy(loading = false, status = status, space = space, preview = null) }
            } catch (error: ApiException) {
                stateFlow.update { it.copy(loading = false, error = error.message) }
            }
        }
    }

    override fun invite(email: String, message: String) {
        viewModelScope.launch {
            stateFlow.update { it.copy(loading = true, error = null) }
            try {
                val created = couples.coupleInvite(email.trim(), message.trim())
                val mailed = created.delivery == "sent"
                val token = created.token.takeIf { !mailed && it.isNotBlank() }
                val status = couples.coupleStatus()
                val space = if (status.ownedStatus == "active" || status.joined) couples.coupleSpace() else null
                stateFlow.update {
                    it.copy(
                        loading = false,
                        status = status,
                        space = space,
                        preview = null,
                        tokenOnce = token,
                        mailSent = mailed,
                    )
                }
            } catch (error: ApiException) {
                stateFlow.update { it.copy(loading = false, error = error.message) }
            }
        }
    }

    override fun revoke() {
        val id = stateFlow.value.status?.invitationId ?: return
        viewModelScope.launch {
            try {
                couples.coupleRevoke(id)
                stateFlow.update { it.copy(tokenOnce = null) }
                load()
            } catch (error: ApiException) {
                stateFlow.update { it.copy(error = error.message) }
            }
        }
    }

    override fun preview(token: String) {
        viewModelScope.launch {
            stateFlow.update { it.copy(loading = true, error = null) }
            try {
                val preview = couples.couplePreview(token.trim())
                stateFlow.update { it.copy(loading = false, preview = preview, tokenOnce = token.trim()) }
            } catch (error: ApiException) {
                stateFlow.update { it.copy(loading = false, error = error.message) }
            }
        }
    }

    override fun accept() {
        val preview = stateFlow.value.preview ?: return
        val token = stateFlow.value.tokenOnce ?: return
        viewModelScope.launch {
            stateFlow.update { it.copy(loading = true, error = null) }
            try {
                couples.coupleAccept(preview.invitationId, token)
                stateFlow.update { it.copy(tokenOnce = null, preview = null) }
                load()
            } catch (error: ApiException) {
                stateFlow.update { it.copy(loading = false, error = error.message) }
            }
        }
    }

    override fun decline() {
        val preview = stateFlow.value.preview ?: return
        val token = stateFlow.value.tokenOnce ?: return
        viewModelScope.launch {
            try {
                couples.coupleDecline(preview.invitationId, token)
                stateFlow.update { it.copy(tokenOnce = null, preview = null) }
                load()
            } catch (error: ApiException) {
                stateFlow.update { it.copy(error = error.message) }
            }
        }
    }

    override fun askEnd(open: Boolean) = stateFlow.update { it.copy(confirmEnd = open) }

    override fun askLeave(open: Boolean) = stateFlow.update { it.copy(confirmLeave = open) }

    override fun end() {
        viewModelScope.launch {
            try {
                couples.coupleEnd()
                stateFlow.update { it.copy(confirmEnd = false, space = null, tokenOnce = null) }
                load()
            } catch (error: ApiException) {
                stateFlow.update { it.copy(error = error.message, confirmEnd = false) }
            }
        }
    }

    override fun leave() {
        viewModelScope.launch {
            try {
                couples.coupleLeave()
                stateFlow.update { it.copy(confirmLeave = false, space = null, tokenOnce = null) }
                load()
            } catch (error: ApiException) {
                stateFlow.update { it.copy(error = error.message, confirmLeave = false) }
            }
        }
    }

    override fun addMemory(body: String) {
        viewModelScope.launch {
            try {
                couples.coupleMemory(body)
                load()
            } catch (error: ApiException) {
                stateFlow.update { it.copy(error = error.message) }
            }
        }
    }

    override fun deleteMemory(id: String) {
        viewModelScope.launch {
            try {
                couples.coupleDeleteMemory(id)
                load()
            } catch (error: ApiException) {
                stateFlow.update { it.copy(error = error.message) }
            }
        }
    }

    override fun addReminder(title: String, date: String, time: String) {
        viewModelScope.launch {
            try {
                couples.coupleReminder(CoupleReminderWrite(title, time, "once", date, "custom", localNowStamp()))
                load()
            } catch (error: ApiException) {
                stateFlow.update { it.copy(error = error.message) }
            }
        }
    }
}
