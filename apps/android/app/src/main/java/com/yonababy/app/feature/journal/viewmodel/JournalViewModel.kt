package com.yonababy.app.feature.journal.viewmodel

import com.yonababy.app.feature.journal.state.JournalUi

import com.yonababy.app.ui.*

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.yonababy.app.analytics.Analytics
import com.yonababy.app.analytics.AnalyticsEvent
import com.yonababy.app.analytics.NoOpAnalytics
import com.yonababy.app.analytics.analyticsReason
import com.yonababy.app.api.ApiException
import com.yonababy.app.feature.journal.model.JournalEntry
import com.yonababy.app.feature.journal.model.journalErrorCopy
import com.yonababy.app.feature.journal.domain.repository.JournalPhotoRepository
import com.yonababy.app.feature.journal.domain.repository.JournalRepository
import com.yonababy.app.feature.journal.model.PhotoAllowance
import com.yonababy.app.feature.journal.model.PhotoChallenge
import com.yonababy.app.feature.journal.model.photoSummary
import com.yonababy.app.feature.journal.presentation.JournalEvent
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class JournalViewModel @Inject constructor(
    private val journal: JournalRepository,
    private val analytics: Analytics = NoOpAnalytics,
    photos: JournalPhotoRepository = DisabledJournalPhotos(),
) : ViewModel() {
    private val photoSession = JournalPhotoSession(photos)
    private val stateFlow = MutableStateFlow(JournalUi())
    val state: StateFlow<JournalUi> = stateFlow

    fun onEvent(event: JournalEvent) {
        when (event) {
            is JournalEvent.Load -> load(event.reset)
            is JournalEvent.Open -> open(event.entry)
            JournalEvent.StartCreate -> startCreate()
            JournalEvent.StartEdit -> startEdit()
            JournalEvent.CloseEditor -> closeEditor()
            JournalEvent.BackToList -> backToList()
            is JournalEvent.Save -> save(event.title, event.body, event.entryDate, event.mood, event.entryType)
            JournalEvent.AskDelete -> askDelete()
            JournalEvent.CancelDelete -> cancelDelete()
            JournalEvent.ConfirmDelete -> confirmDelete()
            is JournalEvent.StagePhoto -> stagePhoto(event.bytes)
            JournalEvent.AddPhoto -> addPhoto()
            is JournalEvent.RewardClosed -> rewardClosed(event.earned)
        }
    }

    fun load(reset: Boolean = true, open: JournalEntry? = null) {
        val page = if (reset) 1 else stateFlow.value.page + 1
        viewModelScope.launch {
            stateFlow.update {
                it.copy(
                    loading = true,
                    error = null,
                    items = if (reset) emptyList() else it.items,
                    selected = if (reset) null else it.selected,
                    editing = if (reset) false else it.editing,
                    confirmDelete = if (reset) false else it.confirmDelete,
                )
            }
            try {
                val result = journal.journal(page)
                stateFlow.update { current ->
                    current.copy(
                        loading = false,
                        items = if (reset) result.items else current.items + result.items,
                        page = result.page,
                        hasMore = result.hasMore,
                        selected = open ?: current.selected,
                    )
                }
            } catch (error: ApiException) {
                stateFlow.update { it.copy(loading = false, error = journalErrorCopy(error.status, error.message)) }
            }
        }
    }

    fun open(entry: JournalEntry) = stateFlow.update { it.copy(selected = entry, editing = false, error = null, confirmDelete = false) }

    fun startCreate() = stateFlow.update { it.copy(selected = null, editing = true, error = null, confirmDelete = false) }

    fun startEdit() {
        stateFlow.update { it.copy(editing = true, error = null) }
        val id = stateFlow.value.selected?.id ?: return
        viewModelScope.launch {
            try {
                photoSession.refresh(id)
            } catch (_: ApiException) {
                Unit
            }
            publishPhoto()
        }
    }

    fun closeEditor() = stateFlow.update { it.copy(editing = false, error = null) }

    fun backToList() = stateFlow.update { it.copy(selected = null, editing = false, confirmDelete = false, error = null) }

    fun save(title: String, body: String, entryDate: String, mood: String?, entryType: String) {
        val payload = com.yonababy.app.feature.journal.model.journalWrite(title, body, entryDate, mood, entryType)
        val current = stateFlow.value.selected
        viewModelScope.launch {
            stateFlow.update { it.copy(loading = true, error = null) }
            try {
                val saved = if (current == null) journal.createJournal(payload) else journal.updateJournal(current.id, payload)
                if (current == null) {
                    analytics.track(AnalyticsEvent.JournalEntryCreated(entryType))
                }
                stateFlow.update { it.copy(loading = false, selected = saved, editing = false) }
                load()
            } catch (error: ApiException) {
                if (current == null) {
                    analytics.track(AnalyticsEvent.FlowFailed("journal", analyticsReason(error.status)))
                }
                stateFlow.update { it.copy(loading = false, error = journalErrorCopy(error.status, error.message)) }
            }
        }
    }

    fun askDelete() = stateFlow.update { it.copy(confirmDelete = true) }

    fun cancelDelete() = stateFlow.update { it.copy(confirmDelete = false) }

    private fun stagePhoto(bytes: ByteArray) {
        photoSession.stage(bytes)
        publishPhoto()
    }

    private fun addPhoto() {
        val entryId = stateFlow.value.selected?.id
        viewModelScope.launch {
            photoSession.begin(entryId)
            publishPhoto()
        }
    }

    private fun rewardClosed(earned: Boolean) {
        val entryId = stateFlow.value.selected?.id ?: return
        viewModelScope.launch {
            photoSession.finishReward(entryId, earned)
            publishPhoto()
        }
    }

    private fun publishPhoto() {
        stateFlow.update {
            it.copy(
                photoNotice = photoSession.notice,
                photoSummary = photoSummary(photoSession.allowance),
                photoRemaining = photoSession.allowance?.entryPhotoRemaining ?: 3,
                rewardRequired = photoSession.allowance?.rewardRequired == true,
                hasStagedPhoto = photoSession.pending != null,
                photoChallenge = photoSession.challengeId,
            )
        }
    }

    fun confirmDelete() {
        val id = stateFlow.value.selected?.id ?: return
        viewModelScope.launch {
            stateFlow.update { it.copy(loading = true, confirmDelete = false, error = null) }
            try {
                journal.deleteJournal(id)
                stateFlow.update { it.copy(loading = false, selected = null, editing = false) }
                load()
            } catch (error: ApiException) {
                stateFlow.update { it.copy(loading = false, error = journalErrorCopy(error.status, error.message)) }
            }
        }
    }
}

private class DisabledJournalPhotos : JournalPhotoRepository {
    override suspend fun allowance(entryId: String) = PhotoAllowance("", "", true, false, 0, false, 0, 3, 3, false)

    override suspend fun challenge(): PhotoChallenge = throw ApiException(503, "Reklam doğrulaması hazır değil.", "reward_verification_unavailable")

    override suspend fun upload(entryId: String, jpeg: ByteArray) {
        throw ApiException(503, "Fotoğraf eklenemedi. Fotoğraf hakkın korunuyor.", "storage_not_configured")
    }
}
