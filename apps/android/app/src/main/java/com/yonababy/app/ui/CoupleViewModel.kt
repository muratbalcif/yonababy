package com.yonababy.app.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.yonababy.app.api.ApiException
import com.yonababy.app.couple.CouplePreview
import com.yonababy.app.couple.CoupleSpace
import com.yonababy.app.couple.CoupleStatus
import com.yonababy.app.reminder.localNowStamp
import com.yonababy.app.session.SessionRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.json.JSONObject
import javax.inject.Inject

data class CoupleUi(
    val loading: Boolean = true,
    val error: String? = null,
    val status: CoupleStatus? = null,
    val tokenOnce: String? = null,
    val preview: CouplePreview? = null,
    val space: CoupleSpace? = null,
    val confirmEnd: Boolean = false,
    val confirmLeave: Boolean = false,
)

@HiltViewModel
class CoupleViewModel @Inject constructor(
    private val session: SessionRepository,
) : ViewModel() {
    private val stateFlow = MutableStateFlow(CoupleUi())
    val state: StateFlow<CoupleUi> = stateFlow

    fun load() {
        viewModelScope.launch {
            stateFlow.update { it.copy(loading = true, error = null, space = null) }
            try {
                val status = session.coupleStatus()
                val space = if (status.ownedStatus == "active" || status.joined) session.coupleSpace() else null
                stateFlow.update { it.copy(loading = false, status = status, space = space, preview = null) }
            } catch (error: ApiException) {
                stateFlow.update { it.copy(loading = false, error = error.message) }
            }
        }
    }

    fun invite(email: String, message: String) {
        viewModelScope.launch {
            stateFlow.update { it.copy(loading = true, error = null) }
            try {
                val created = session.coupleInvite(email.trim(), message.trim())
                stateFlow.update { it.copy(tokenOnce = created.token) }
                load()
            } catch (error: ApiException) {
                stateFlow.update { it.copy(loading = false, error = error.message) }
            }
        }
    }

    fun revoke() {
        val id = stateFlow.value.status?.invitationId ?: return
        viewModelScope.launch {
            try {
                session.coupleRevoke(id)
                stateFlow.update { it.copy(tokenOnce = null) }
                load()
            } catch (error: ApiException) {
                stateFlow.update { it.copy(error = error.message) }
            }
        }
    }

    fun preview(token: String) {
        viewModelScope.launch {
            stateFlow.update { it.copy(loading = true, error = null) }
            try {
                val preview = session.couplePreview(token.trim())
                stateFlow.update { it.copy(loading = false, preview = preview, tokenOnce = token.trim()) }
            } catch (error: ApiException) {
                stateFlow.update { it.copy(loading = false, error = error.message) }
            }
        }
    }

    fun accept() {
        val preview = stateFlow.value.preview ?: return
        val token = stateFlow.value.tokenOnce ?: return
        viewModelScope.launch {
            stateFlow.update { it.copy(loading = true, error = null) }
            try {
                session.coupleAccept(preview.invitationId, token)
                stateFlow.update { it.copy(tokenOnce = null, preview = null) }
                load()
            } catch (error: ApiException) {
                stateFlow.update { it.copy(loading = false, error = error.message) }
            }
        }
    }

    fun decline() {
        val preview = stateFlow.value.preview ?: return
        val token = stateFlow.value.tokenOnce ?: return
        viewModelScope.launch {
            try {
                session.coupleDecline(preview.invitationId, token)
                stateFlow.update { it.copy(tokenOnce = null, preview = null) }
                load()
            } catch (error: ApiException) {
                stateFlow.update { it.copy(error = error.message) }
            }
        }
    }

    fun askEnd(open: Boolean) = stateFlow.update { it.copy(confirmEnd = open) }

    fun askLeave(open: Boolean) = stateFlow.update { it.copy(confirmLeave = open) }

    fun end() {
        viewModelScope.launch {
            try {
                session.coupleEnd()
                stateFlow.update { it.copy(confirmEnd = false, space = null, tokenOnce = null) }
                load()
            } catch (error: ApiException) {
                stateFlow.update { it.copy(error = error.message, confirmEnd = false) }
            }
        }
    }

    fun leave() {
        viewModelScope.launch {
            try {
                session.coupleLeave()
                stateFlow.update { it.copy(confirmLeave = false, space = null, tokenOnce = null) }
                load()
            } catch (error: ApiException) {
                stateFlow.update { it.copy(error = error.message, confirmLeave = false) }
            }
        }
    }

    fun addMemory(body: String) {
        viewModelScope.launch {
            try {
                session.coupleMemory(JSONObject().put("body", body).toString())
                load()
            } catch (error: ApiException) {
                stateFlow.update { it.copy(error = error.message) }
            }
        }
    }

    fun deleteMemory(id: String) {
        viewModelScope.launch {
            try {
                session.coupleDeleteMemory(id)
                load()
            } catch (error: ApiException) {
                stateFlow.update { it.copy(error = error.message) }
            }
        }
    }

    fun addReminder(title: String, date: String, time: String) {
        viewModelScope.launch {
            try {
                val body = JSONObject()
                    .put("title", title)
                    .put("time", time)
                    .put("recurrenceType", "once")
                    .put("onceDate", date)
                    .put("type", "custom")
                    .put("localNow", localNowStamp())
                    .toString()
                session.coupleReminder(body)
                load()
            } catch (error: ApiException) {
                stateFlow.update { it.copy(error = error.message) }
            }
        }
    }
}
