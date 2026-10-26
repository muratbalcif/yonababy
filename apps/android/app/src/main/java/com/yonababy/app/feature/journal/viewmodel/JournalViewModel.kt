package com.yonababy.app.feature.journal.viewmodel

import com.yonababy.core.watchface.localization.localized

import com.yonababy.app.feature.journal.state.JournalUi
import com.yonababy.app.feature.journal.state.WeekMemoryUi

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
    private var photoAdStarted = false
    private var photoAdGeneration = 0
    private var ownerId: String? = null
    private var generation = 0
    private var listWeek: Int? = null
    private var weekTicket = 0
    val state: StateFlow<JournalUi> = stateFlow

    fun bindOwner(userId: String) {
        if (ownerId == userId) return
        val switched = ownerId != null
        ownerId = userId
        photoAdStarted = false
        photoAdGeneration += 1
        if (!switched) return
        generation += 1
        listWeek = null
        photoSession.clear()
        covers.clear()
        stateFlow.value = JournalUi()
    }

    fun onEvent(event: JournalEvent) {
        when (event) {
            is JournalEvent.Load -> load(event.reset)
            is JournalEvent.Open -> open(event.entry)
            JournalEvent.OpenBookPreview -> stateFlow.update { it.copy(bookPreview = true) }
            JournalEvent.CloseBookPreview -> stateFlow.update { it.copy(bookPreview = false) }
            JournalEvent.StartCreate -> startCreate()
            JournalEvent.StartEdit -> startEdit()
            JournalEvent.CloseEditor -> closeEditor()
            JournalEvent.BackToList -> backToList()
            is JournalEvent.Save -> save(event.title, event.body, event.entryDate, event.mood, event.entryType)
            JournalEvent.AskDelete -> askDelete()
            JournalEvent.CancelDelete -> cancelDelete()
            JournalEvent.DismissError -> stateFlow.update { it.copy(error = null, photoNotice = null) }
            JournalEvent.ConfirmDelete -> confirmDelete()
            is JournalEvent.StagePhoto -> stagePhoto(event.bytes)
            JournalEvent.AddPhoto -> addPhoto()
            JournalEvent.ChoosePhoto -> choosePhoto()
            JournalEvent.ConfirmPhotoReward -> {
                if (stateFlow.value.photoChallenge != null) {
                    stateFlow.update { it.copy(photoRewardApproved = true) }
                }
            }
            JournalEvent.CancelPhotoReward -> {
                photoSession.cancelReward()
                publishPhoto()
            }
            JournalEvent.PickerOpened -> stateFlow.update { it.copy(photoPickerRequest = 0) }
            is JournalEvent.RewardClosed -> rewardClosed(event.earned)
        }
    }

    fun load(reset: Boolean = true, open: JournalEntry? = null, week: Int? = null) {
        if (reset) listWeek = week
        val page = if (reset) 1 else stateFlow.value.page + 1
        val filter = listWeek
        val generationAtStart = generation
        viewModelScope.launch {
            stateFlow.update {
                it.copy(
                    loading = true,
                    error = null,
                    items = it.items,
                    selected = if (reset) null else it.selected,
                    editing = if (reset) false else it.editing,
                    bookPreview = if (reset) false else it.bookPreview,
                    confirmDelete = if (reset) false else it.confirmDelete,
                )
            }
            try {
                val result = journal.journal(page, filter)
                if (generationAtStart != generation) return@launch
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
                if (generationAtStart != generation) return@launch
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
        photoAdStarted = false
        photoAdGeneration += 1
        photoSession.clear()
        publishPhoto()
        stateFlow.update { it.copy(selected = null, bookPreview = false, loading = false, editing = true, editorRevision = it.editorRevision + 1, error = null, confirmDelete = false, photos = emptyList(), savingPhoto = false, photoPickerRequest = 0) }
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
        photoAdStarted = false
        photoAdGeneration += 1
        photoSession.clear()
        publishPhoto()
        stateFlow.update { it.copy(editing = false, loading = false, error = null, savingPhoto = false, photoPickerRequest = 0) }
    }

    fun backToList() = stateFlow.update { it.copy(selected = null, editing = false, confirmDelete = false, error = null) }

    fun save(title: String, body: String, entryDate: String, mood: String?, entryType: String) {
        val payload = com.yonababy.app.feature.journal.model.journalWrite(title, body, entryDate, mood, entryType)
        val current = stateFlow.value.selected
        val generationAtStart = generation
        val photoGenerationAtStart = photoAdGeneration
        viewModelScope.launch {
            stateFlow.update { it.copy(loading = true, savingPhoto = false, error = null) }
            try {
                val saved = if (current == null) journal.createJournal(payload) else journal.updateJournal(current.id, payload)
                if (generationAtStart != generation || photoGenerationAtStart != photoAdGeneration) return@launch
                if (current == null) {
                    analytics.track(AnalyticsEvent.JournalEntryCreated(entryType))
                }
                if (photoSession.pending == null) {
                    photoSession.clear()
                    stateFlow.update { it.copy(loading = false, savingPhoto = false, selected = saved, editing = false, stagedPreviews = emptyList(), hasStagedPhoto = false, photoNotice = null) }
                    refreshItems()
                    return@launch
                }
                stateFlow.update { it.copy(loading = false, savingPhoto = true, selected = saved, error = null) }
                val step = photoSession.begin(saved.id)
                if (generationAtStart != generation || photoGenerationAtStart != photoAdGeneration) return@launch
                publishPhoto()
                when (step) {
                    is PhotoStep.Uploaded -> showSavedPhotos(saved)
                    is PhotoStep.NeedReward -> stateFlow.update { it.copy(loading = false, savingPhoto = false, selected = saved, editing = true, error = null) }
                    is PhotoStep.Held -> stateFlow.update { it.copy(loading = false, savingPhoto = false, selected = saved, editing = true, error = photoSession.notice) }
                }
            } catch (error: ApiException) {
                if (generationAtStart != generation || photoGenerationAtStart != photoAdGeneration) return@launch
                if (current == null) {
                    analytics.track(AnalyticsEvent.FlowFailed("journal", analyticsReason(error.status)))
                }
                stateFlow.update { it.copy(loading = false, savingPhoto = false, error = journalErrorCopy(error.status, error.message)) }
            }
        }
    }

    fun askDelete() = stateFlow.update { it.copy(confirmDelete = true) }

    fun cancelDelete() = stateFlow.update { it.copy(confirmDelete = false) }

    private fun stagePhoto(bytes: ByteArray) {
        photoSession.stage(bytes)
        publishPhoto()

    }

    fun claimPhotoAd(): Int? {
        val current = stateFlow.value
        if (photoAdStarted || !current.photoRewardApproved || current.photoChallenge == null) return null
        photoAdStarted = true
        return ++photoAdGeneration
    }

    fun completePhotoAd(ticket: Int, earned: Boolean) {
        if (ticket != photoAdGeneration || !photoAdStarted) return
        onEvent(JournalEvent.RewardClosed(earned))
    }

    private fun choosePhoto() {
        if (photoAdStarted || stateFlow.value.photoChallenge != null || stateFlow.value.savingPhoto || stateFlow.value.loading) return
        val ticket = photoAdGeneration
        val entryId = stateFlow.value.selected?.id
        if (entryId == null) {
            viewModelScope.launch {
                stateFlow.update { it.copy(savingPhoto = true, error = null) }
                try {
                    val openPicker = photoSession.requestDraftPickerReward()
                    if (ticket != photoAdGeneration) return@launch
                    if (openPicker) {
                        stateFlow.update { it.copy(photoPickerRequest = it.photoPickerRequest + 1) }
                    }
                    publishPhoto()
                } catch (error: ApiException) {
                    if (ticket == photoAdGeneration) stateFlow.update { it.copy(error = journalErrorCopy(error.status, error.message)) }
                } finally {
                    if (ticket == photoAdGeneration) stateFlow.update { it.copy(savingPhoto = false) }
                }
            }
            return
        }
        viewModelScope.launch {
            stateFlow.update { it.copy(savingPhoto = true, error = null) }
            try {
                val openPicker = photoSession.requestPickerReward(entryId)
                if (ticket != photoAdGeneration) return@launch
                if (openPicker) {
                    stateFlow.update { it.copy(photoPickerRequest = it.photoPickerRequest + 1) }
                }
                publishPhoto()
            } catch (error: ApiException) {
                if (ticket == photoAdGeneration) stateFlow.update { it.copy(error = journalErrorCopy(error.status, error.message)) }
            } finally {
                if (ticket == photoAdGeneration) stateFlow.update { it.copy(savingPhoto = false) }
            }
        }
    }

    private fun addPhoto() {
        val ticket = photoAdGeneration
        val entryId = stateFlow.value.selected?.id
        viewModelScope.launch {
            photoSession.begin(entryId)
            if (ticket != photoAdGeneration) return@launch
            publishPhoto()
        }
    }

    private fun rewardClosed(earned: Boolean) {
        val ticket = photoAdGeneration
        photoAdStarted = false
        stateFlow.update { it.copy(photoRewardApproved = false) }
        val entryId = stateFlow.value.selected?.id
        if (entryId == null && photoSession.isPickerRewardPending()) {
            viewModelScope.launch {
                stateFlow.update { it.copy(savingPhoto = true) }
                try {
                    val openPicker = photoSession.completeDraftPickerReward(earned)
                    if (ticket != photoAdGeneration) return@launch
                    if (openPicker) {
                        stateFlow.update { it.copy(photoPickerRequest = it.photoPickerRequest + 1) }
                    }
                    publishPhoto()
                } catch (error: ApiException) {
                    if (ticket == photoAdGeneration) stateFlow.update { it.copy(error = journalErrorCopy(error.status, error.message)) }
                } finally {
                    if (ticket == photoAdGeneration) stateFlow.update { it.copy(savingPhoto = false) }
                }
            }
            return
        }
        if (entryId == null) return
        if (photoSession.isPickerRewardPending()) {
            viewModelScope.launch {
                stateFlow.update { it.copy(savingPhoto = true) }
                try {
                    val openPicker = photoSession.completePickerReward(entryId, earned)
                    if (ticket != photoAdGeneration) return@launch
                    if (openPicker) {
                        stateFlow.update { it.copy(photoPickerRequest = it.photoPickerRequest + 1) }
                    }
                    publishPhoto()
                } catch (error: ApiException) {
                    if (ticket == photoAdGeneration) stateFlow.update { it.copy(error = journalErrorCopy(error.status, error.message)) }
                } finally {
                    if (ticket == photoAdGeneration) stateFlow.update { it.copy(savingPhoto = false) }
                }
            }
            return
        }
        viewModelScope.launch {
            if (earned) stateFlow.update { it.copy(savingPhoto = true, error = null) }
            val step = photoSession.finishReward(entryId, earned)
            if (ticket != photoAdGeneration) return@launch
            publishPhoto()
            when (step) {
                is PhotoStep.Uploaded -> {
                    val entry = stateFlow.value.selected
                    if (entry != null) showSavedPhotos(entry) else stateFlow.update { it.copy(savingPhoto = false) }
                }
                is PhotoStep.NeedReward -> stateFlow.update { it.copy(savingPhoto = false) }
                is PhotoStep.Held -> stateFlow.update { it.copy(savingPhoto = false, error = photoSession.notice) }
            }
        }
    }

    private suspend fun showSavedPhotos(saved: JournalEntry) {
        val images = photoSession.sent.toList()
        if (images.isNotEmpty()) covers[saved.id] = images.first()
        stateFlow.update {
            it.copy(
                loading = false,
                savingPhoto = false,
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
                photoRewardApproved = it.photoRewardApproved && photoSession.challengeId != null,
                photoPickerNeedsReward = photoSession.pickerNeedsReward(it.selected?.id),
                stagedPreviews = photoSession.previews(),
            )
        }
    }

    private suspend fun refreshItems() {
        val generationAtStart = generation
        try {
            val result = journal.journal(1, listWeek)
            if (generationAtStart != generation) return
            stateFlow.update { it.copy(items = result.items, page = result.page, hasMore = result.hasMore) }
            loadCovers(result.items.map { it.id })
        } catch (_: ApiException) {
            Unit
        }
    }

    private fun loadCovers(ids: List<String>) {
        val generationAtStart = generation
        viewModelScope.launch {
            for (id in ids) {
                if (generationAtStart != generation || photoRepository.mediaClosed() || covers.containsKey(id)) continue
                val bytes = try {
                    photoRepository.cover(id)
                } catch (_: ApiException) {
                    null
                } ?: continue
                if (generationAtStart != generation) return@launch
                covers[id] = bytes
                stateFlow.update { it.copy(thumbs = covers.toMap()) }
            }
        }
    }

    private fun loadImages(entryId: String) {
        if (photoRepository.mediaClosed()) return
        val generationAtStart = generation
        viewModelScope.launch {
            val bytes = try {
                photoRepository.images(entryId)
            } catch (_: ApiException) {
                emptyList()
            }
            if (generationAtStart != generation || bytes.isEmpty()) return@launch
            covers[entryId] = bytes.first()
            stateFlow.update { current ->
                val thumbs = covers.toMap()
                if (current.selected?.id == entryId) current.copy(photos = bytes, thumbs = thumbs) else current.copy(thumbs = thumbs)
            }
        }
    }

    fun reloadWeek(week: Int) {
        if (week !in 0..41) return
        val ticket = ++weekTicket
        val generationAtStart = generation
        viewModelScope.launch {
            stateFlow.update { it.copy(weekMemory = WeekMemoryUi(week = week, loading = true)) }
            try {
                val result = journal.journal(1, week)
                if (ticket != weekTicket || generationAtStart != generation) return@launch
                val latest = result.items.firstOrNull()
                val known = latest?.id?.let { covers[it] }
                stateFlow.update {
                    it.copy(
                        weekMemory = WeekMemoryUi(
                            week = week,
                            ready = true,
                            items = result.items,
                            hasMore = result.hasMore,
                            thumb = known,
                        ),
                    )
                }
                if (latest != null && known == null) loadWeekCover(week, latest.id, ticket, generationAtStart)
            } catch (_: ApiException) {
                if (ticket != weekTicket || generationAtStart != generation) return@launch
                stateFlow.update { it.copy(weekMemory = WeekMemoryUi(week = week, failed = true, ready = true)) }
            }
        }
    }

    private fun loadWeekCover(week: Int, entryId: String, ticket: Int, generationAtStart: Int) {
        if (photoRepository.mediaClosed() || covers.containsKey(entryId)) return
        viewModelScope.launch {
            val bytes = try {
                photoRepository.cover(entryId)
            } catch (_: ApiException) {
                null
            } ?: return@launch
            if (ticket != weekTicket || generationAtStart != generation) return@launch
            covers[entryId] = bytes
            stateFlow.update { state ->
                val memory = state.weekMemory
                if (memory.week != week || memory.items.firstOrNull()?.id != entryId) {
                    state.copy(thumbs = covers.toMap())
                } else {
                    state.copy(weekMemory = memory.copy(thumb = bytes), thumbs = covers.toMap())
                }
            }
        }
    }

    fun confirmDelete() {
        val id = stateFlow.value.selected?.id ?: return
        val generationAtStart = generation
        viewModelScope.launch {
            stateFlow.update { it.copy(loading = true, confirmDelete = false, error = null) }
            try {
                journal.deleteJournal(id)
                if (generationAtStart != generation) return@launch
                covers.remove(id)
                stateFlow.update { it.copy(loading = false, selected = null, editing = false, photos = emptyList(), thumbs = covers.toMap()) }
                load()
            } catch (error: ApiException) {
                if (generationAtStart != generation) return@launch
                stateFlow.update { it.copy(loading = false, error = journalErrorCopy(error.status, error.message)) }
            }
        }
    }
}

private class DisabledJournalPhotos : JournalPhotoRepository {
    override suspend fun allowance(entryId: String) = PhotoAllowance("", "", true, false, 0, false, 0, 3, 3, false)

    override suspend fun challenge(): PhotoChallenge = throw ApiException(503, localized("loc_journalviewmodel_reklam_dogrulamasi_hazir_degil"), "reward_verification_unavailable")

    override suspend fun upload(entryId: String, jpeg: ByteArray) {
        throw ApiException(503, localized("loc_journalviewmodel_fotograf_eklenemedi_fotograf_hakkin_korunuyor"), "storage_not_configured")
    }
}
