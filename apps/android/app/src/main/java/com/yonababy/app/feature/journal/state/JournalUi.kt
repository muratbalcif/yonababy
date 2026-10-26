package com.yonababy.app.feature.journal.state

import com.yonababy.app.feature.journal.model.JournalEntry

data class WeekMemoryUi(
    val week: Int? = null,
    val loading: Boolean = false,
    val failed: Boolean = false,
    val ready: Boolean = false,
    val items: List<JournalEntry> = emptyList(),
    val hasMore: Boolean = false,
    val thumb: ByteArray? = null,
)

data class JournalUi(
    val loading: Boolean = false,
    val savingPhoto: Boolean = false,
    val error: String? = null,
    val items: List<JournalEntry> = emptyList(),
    val page: Int = 1,
    val hasMore: Boolean = false,
    val selected: JournalEntry? = null,
    val editing: Boolean = false,
    val editorRevision: Int = 0,
    val bookPreview: Boolean = false,
    val confirmDelete: Boolean = false,
    val photoNotice: String? = null,
    val photoSummary: String = "",
    val photoRemaining: Int = 3,
    val rewardRequired: Boolean = false,
    val hasStagedPhoto: Boolean = false,
    val photoChallenge: String? = null,
    val photoPickerNeedsReward: Boolean = false,
    val photoRewardApproved: Boolean = false,
    val photoPickerRequest: Int = 0,
    val stagedPreviews: List<ByteArray> = emptyList(),
    val photos: List<ByteArray> = emptyList(),
    val thumbs: Map<String, ByteArray> = emptyMap(),
    val weekMemory: WeekMemoryUi = WeekMemoryUi(),
)
