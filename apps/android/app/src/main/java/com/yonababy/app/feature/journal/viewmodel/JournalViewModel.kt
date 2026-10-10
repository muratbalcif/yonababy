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
    private val photoRepository: JournalPhotoRepository = DisabledJournalPhotos(),
) : ViewModel() {
    private val photoSession = JournalPhotoSession(photoRepository)
    private val covers = linkedMapOf<String, ByteArray>()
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
                val shown = if (reset) result.items else stateFlow.value.items
                loadCovers(shown.map { it.id })
                stateFlow.value.selected?.let { loadImages(it.id) }
            } catch (error: ApiException) {
                stateFlow.update { it.copy(loading = false, error = journalErrorCopy(error.status, error.message)) }
            }
        }
    }

    fun open(entry: JournalEntry) {
        stateFlow.update {
            it.copy(
                selected = entry,
                editing = false,
                error = null,
                confirmDelete = false,
                photos = covers[entry.id]?.let { bytes -> listOf(bytes) } ?: emptyList(),
            )
        }
        loadImages(entry.id)
    }

    fun startCreate() {
        photoSession.clear()
        publishPhoto()
        stateFlow.update { it.copy(selected = null, editing = true, error = null, confirmDelete = false, photos = emptyList()) }
    }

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

    fun closeEditor() {
        photoSession.clear()
        publishPhoto()
        stateFlow.update { it.copy(editing = false, error = null) }
    }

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
                if (photoSession.pending == null) {
                    stateFlow.update { it.copy(loading = false, selected = saved, editing = false) }
                    refreshItems()
                    return@launch
                }
                val step = photoSession.begin(saved.id)
                publishPhoto()
                when (step) {
                    is PhotoStep.Uploaded -> showSavedPhotos(saved)
                    is PhotoStep.NeedReward -> stateFlow.update { it.copy(loading = false, selected = saved, editing = true, error = null) }
                    is PhotoStep.Held -> stateFlow.update { it.copy(loading = false, selected = saved, editing = true, error = photoSession.notice) }
                }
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
            val step = photoSession.finishReward(entryId, earned)
            publishPhoto()
            when (step) {
                is PhotoStep.Uploaded -> {
                    val entry = stateFlow.value.selected
                    if (entry != null) showSavedPhotos(entry) else Unit
                }
                is PhotoStep.NeedReward -> Unit
                is PhotoStep.Held -> stateFlow.update { it.copy(error = photoSession.notice) }
            }
        }
    }

    private suspend fun showSavedPhotos(saved: JournalEntry) {
        val images = photoSession.sent.toList()
        if (images.isNotEmpty()) covers[saved.id] = images.first()
        stateFlow.update {
            it.copy(
                loading = false,
                selected = saved,
                editing = false,
                error = null,
                photos = images,
                thumbs = covers.toMap(),
            )
        }
        refreshItems()
    }

    private fun publishPhoto() {
        stateFlow.update {
            it.copy(
                photoNotice = photoSession.notice,
                photoSummary = photoSummary(photoSession.allowance),
                photoRemaining = ((photoSession.allowance?.entryPhotoRemaining ?: 3) - photoSession.queuedCount).coerceAtLeast(0),
                rewardRequired = photoSession.allowance?.rewardRequired == true,
                hasStagedPhoto = photoSession.pending != null,
                photoChallenge = photoSession.challengeId,
                stagedPreviews = photoSession.previews(),
            )
        }
    }

    private suspend fun refreshItems() {
        try {
            val result = journal.journal(1)
            stateFlow.update { it.copy(items = result.items, page = result.page, hasMore = result.hasMore) }
            loadCovers(result.items.map { it.id })
        } catch (_: ApiException) {
            Unit
        }
    }

    private fun loadCovers(ids: List<String>) {
        viewModelScope.launch {
            for (id in ids) {
                if (photoRepository.mediaClosed() || covers.containsKey(id)) continue
                val bytes = try {
                    photoRepository.cover(id)
                } catch (_: ApiException) {
                    null
                } ?: continue
                covers[id] = bytes
                stateFlow.update { it.copy(thumbs = covers.toMap()) }
            }
        }
    }

    private fun loadImages(entryId: String) {
        if (photoRepository.mediaClosed()) return
        viewModelScope.launch {
            val bytes = try {
                photoRepository.images(entryId)
            } catch (_: ApiException) {
                emptyList()
            }
            if (bytes.isEmpty()) return@launch
            covers[entryId] = bytes.first()
            stateFlow.update { current ->
                val thumbs = covers.toMap()
                if (current.selected?.id == entryId) current.copy(photos = bytes, thumbs = thumbs) else current.copy(thumbs = thumbs)
            }
        }
    }

    fun confirmDelete() {
        val id = stateFlow.value.selected?.id ?: return
        viewModelScope.launch {
            stateFlow.update { it.copy(loading = true, confirmDelete = false, error = null) }
            try {
                journal.deleteJournal(id)
                covers.remove(id)
                stateFlow.update { it.copy(loading = false, selected = null, editing = false, photos = emptyList(), thumbs = covers.toMap()) }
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
