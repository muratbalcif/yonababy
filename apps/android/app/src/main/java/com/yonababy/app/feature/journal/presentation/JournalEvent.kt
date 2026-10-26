package com.yonababy.app.feature.journal.presentation

import com.yonababy.app.feature.journal.model.JournalEntry

sealed interface JournalEvent {
    data class Load(val reset: Boolean = true) : JournalEvent
    data class Open(val entry: JournalEntry) : JournalEvent
    data object OpenBookPreview : JournalEvent
    data object CloseBookPreview : JournalEvent
    data object StartCreate : JournalEvent
    data object StartEdit : JournalEvent
    data object CloseEditor : JournalEvent
    data object BackToList : JournalEvent
    data class Save(
        val title: String,
        val body: String,
        val entryDate: String,
        val mood: String?,
        val entryType: String,
    ) : JournalEvent
    data object AskDelete : JournalEvent
    data object CancelDelete : JournalEvent
    data object DismissError : JournalEvent
    data object ConfirmDelete : JournalEvent
    data class StagePhoto(val bytes: ByteArray) : JournalEvent
    data object AddPhoto : JournalEvent
    data object ChoosePhoto : JournalEvent
    data object CancelPhotoReward : JournalEvent
    data object ConfirmPhotoReward : JournalEvent
    data object PickerOpened : JournalEvent
    data class RewardClosed(val earned: Boolean) : JournalEvent
}
