package com.yonababy.app.feature.journal.viewmodel

import com.yonababy.app.api.ApiException
import com.yonababy.app.feature.journal.domain.repository.JournalPhotoRepository
import com.yonababy.app.feature.journal.model.JournalPhotoCopy
import com.yonababy.app.feature.journal.model.PhotoAllowance
import com.yonababy.app.feature.journal.model.photoFailure

sealed interface PhotoStep {
    data object Uploaded : PhotoStep
    data object Held : PhotoStep
    data class NeedReward(val customData: String) : PhotoStep
}

class JournalPhotoSession(
    private val photos: JournalPhotoRepository,
) {
    private val queued = ArrayDeque<ByteArray>()
    val sent = mutableListOf<ByteArray>()
    val pending: ByteArray?
        get() = queued.firstOrNull()
    val queuedCount: Int
        get() = queued.size
    var allowance: PhotoAllowance? = null
        private set
    var notice: String? = null
        private set
    var uploads = 0
        private set
    var challengeId: String? = null
        private set
    private var busy = false
    private var pickerRewardPending = false
    private var draftRewardCredits = 0
    private var draftRewardPendingVerification = 0

    fun previews(): List<ByteArray> = sent + queued

    fun stage(bytes: ByteArray) {
        val slots = allowance?.entryPhotoRemaining ?: 3
        if (queued.size >= slots) {
            notice = JournalPhotoCopy.limit
            return
        }
        queued.addLast(bytes)
        notice = null
    }

    fun clear() {
        queued.clear()
        sent.clear()
        notice = null
        challengeId = null
        pickerRewardPending = false
        draftRewardCredits = 0
        draftRewardPendingVerification = 0
        allowance = null
    }

    suspend fun requestDraftPickerReward(): Boolean {
        // The first image in a new entry is free. Each additional image
        // requires a rewarded ad before opening the photo picker.
        if (queued.size + sent.size <= draftRewardCredits) return true
        return try {
            val challenge = photos.challenge()
            pickerRewardPending = true
            challengeId = challenge.customData
            notice = JournalPhotoCopy.watch
            false
        } catch (_: ApiException) {
            notice = JournalPhotoCopy.adUnavailable
            false
        }
    }

    fun completeDraftPickerReward(earned: Boolean): Boolean {
        pickerRewardPending = false
        challengeId = null
        if (!earned) {
            notice = JournalPhotoCopy.adUnavailable
            return false
        }
        draftRewardCredits += 1
        draftRewardPendingVerification += 1
        notice = null
        return true
    }

    suspend fun requestPickerReward(entryId: String): Boolean {
        refresh(entryId)
        val slot = allowance ?: return false
        if (!slot.rewardRequired) return true
        if (!slot.rewardVerification) {
            notice = JournalPhotoCopy.adUnavailable
            return false
        }
        return try {
            val challenge = photos.challenge()
            pickerRewardPending = true
            challengeId = challenge.customData
            notice = JournalPhotoCopy.watch
            false
        } catch (_: ApiException) {
            notice = JournalPhotoCopy.adUnavailable
            false
        }
    }

    fun isPickerRewardPending() = pickerRewardPending

    suspend fun completePickerReward(entryId: String, earned: Boolean): Boolean {
        pickerRewardPending = false
        challengeId = null
        if (!earned) {
            notice = JournalPhotoCopy.adUnavailable
            return false
        }
        repeat(5) {
            refresh(entryId)
            if (allowance?.rewardRequired == false) {
                notice = null
                return true
            }
            kotlinx.coroutines.delay(800)
        }
        notice = JournalPhotoCopy.adUnavailable
        return false
    }

    suspend fun awaitDraftRewards(entryId: String): Boolean {
        if (draftRewardPendingVerification == 0) return true
        repeat(10) {
            refresh(entryId)
            if ((allowance?.rewardAvailable ?: 0) >= draftRewardPendingVerification) {
                draftRewardPendingVerification = 0
                return true
            }
            kotlinx.coroutines.delay(1000)
        }
        notice = "Reklam ödülü henüz sunucuda doğrulanmadı. Fotoğraflar seçili kaldı; biraz sonra tekrar dene."
        return false
    }

    suspend fun refresh(entryId: String) {
        allowance = photos.allowance(entryId)
    }

    suspend fun begin(entryId: String?): PhotoStep {
        if (queued.isEmpty()) return PhotoStep.Held
        if (entryId.isNullOrBlank()) {
            notice = JournalPhotoCopy.saveFirst
            return PhotoStep.Held
        }
        if (busy) return PhotoStep.Held
        if (allowance == null) refresh(entryId)
        return proceed(entryId)
    }

    private suspend fun proceed(entryId: String): PhotoStep {
        val bytes = queued.firstOrNull() ?: return PhotoStep.Uploaded
        if (allowance == null) refresh(entryId)
        val slot = allowance ?: return PhotoStep.Held
        if (slot.entryPhotoRemaining == 0) {
            notice = JournalPhotoCopy.limit
            return PhotoStep.Held
        }
        if (!slot.rewardRequired) {
            return upload(entryId, bytes)
        }
        if (!slot.rewardVerification) {
            notice = JournalPhotoCopy.adUnavailable
            return PhotoStep.Held
        }
        val challenge = try {
            photos.challenge()
        } catch (_: ApiException) {
            notice = JournalPhotoCopy.adUnavailable
            return PhotoStep.Held
        }
        challengeId = challenge.customData
        notice = JournalPhotoCopy.watch
        return PhotoStep.NeedReward(challenge.customData)
    }

    suspend fun finishReward(entryId: String, earned: Boolean): PhotoStep {
        val bytes = pending
        val challenge = challengeId
        challengeId = null
        if (bytes == null || challenge == null || busy) return PhotoStep.Held
        if (!earned) {
            notice = JournalPhotoCopy.adUnavailable
            return PhotoStep.Held
        }
        val before = allowance?.rewardAvailable ?: 0
        refresh(entryId)
        if ((allowance?.rewardAvailable ?: 0) <= before) {
            notice = JournalPhotoCopy.adUnavailable
            return PhotoStep.Held
        }
        return upload(entryId, bytes)
    }

    private suspend fun upload(entryId: String, bytes: ByteArray): PhotoStep {
        busy = true
        try {
            photos.upload(entryId, bytes)
            if (queued.isNotEmpty()) queued.removeFirst()
            sent.add(bytes)
            notice = null
            uploads += 1
            refresh(entryId)
        } catch (error: ApiException) {
            notice = photoFailure(error.code) + " (HTTP ${error.status}, kod: ${error.code})"
            return PhotoStep.Held
        } finally {
            busy = false
        }
        return proceed(entryId)
    }
}
