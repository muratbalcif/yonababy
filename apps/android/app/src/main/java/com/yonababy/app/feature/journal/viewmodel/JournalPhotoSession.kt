package com.yonababy.app.feature.journal.viewmodel

import com.yonababy.core.watchface.localization.localized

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
    private var generation = 0
    private var pickerRewardPending = false
    private var pickerCredits = 0
    private var draftRewardCredits = 0
    private var draftRewardPendingVerification = 0
    private var rewardCountBeforeAd = 0

    fun previews(): List<ByteArray> = sent + queued

    fun stage(bytes: ByteArray) {
        val slots = allowance?.entryPhotoRemaining ?: 3
        if (queued.size >= slots) {
            notice = JournalPhotoCopy.limit
            return
        }
        queued.addLast(bytes)
        if (pickerCredits > 0 && queued.size >= (allowance?.freePhotoRemaining ?: 0)) pickerCredits -= 1
        notice = null
    }

    fun clear() {
        generation += 1
        busy = false
        uploads = 0
        queued.clear()
        sent.clear()
        notice = null
        challengeId = null
        pickerRewardPending = false
        pickerCredits = 0
        draftRewardCredits = 0
        draftRewardPendingVerification = 0
        allowance = null
    }

    suspend fun requestDraftPickerReward(): Boolean {
        val ticket = generation
        if (!refresh("") || ticket != generation) return false
        val free = allowance?.freePhotoRemaining ?: 0
        if (queued.size + sent.size < free + draftRewardCredits) return true
        rewardCountBeforeAd = allowance?.rewardAvailable ?: 0
        val challenge = photos.challenge()
        if (ticket != generation) return false
        pickerRewardPending = true
        challengeId = challenge.customData
        notice = JournalPhotoCopy.watch
        return false
    }

    suspend fun completeDraftPickerReward(earned: Boolean): Boolean {
        val ticket = generation
        pickerRewardPending = false
        challengeId = null
        val verified = earned && awaitVerifiedCredit()
        if (ticket != generation) return false
        if (!verified) {
            notice = JournalPhotoCopy.adUnavailable
            return false
        }
        draftRewardCredits += 1
        notice = null
        return true
    }

    suspend fun requestPickerReward(entryId: String): Boolean {
        val ticket = generation
        if (!refresh(entryId) || ticket != generation) return false
        val slot = allowance ?: return false
        if (slot.entryPhotoRemaining <= queued.size) {
            notice = JournalPhotoCopy.limit
            return false
        }
        // Only a server-verified credit grants the next picker opening.
        if (pickerCredits > 0) return true
        if (queued.size < slot.freePhotoRemaining) return true
        rewardCountBeforeAd = allowance?.rewardAvailable ?: 0
        val challenge = photos.challenge()
        if (ticket != generation) return false
        pickerRewardPending = true
        challengeId = challenge.customData
        notice = JournalPhotoCopy.watch
        return false
    }

    fun pickerNeedsReward(entryId: String?): Boolean {
        val slot = allowance ?: return false
        return if (entryId == null) {
            queued.size + sent.size >= slot.freePhotoRemaining + draftRewardCredits
        } else {
            pickerCredits == 0 && queued.size >= slot.freePhotoRemaining
        }
    }

    fun cancelReward() {
        pickerRewardPending = false
        challengeId = null
        notice = null
    }

    fun isPickerRewardPending() = pickerRewardPending

    suspend fun completePickerReward(entryId: String, earned: Boolean): Boolean {
        val ticket = generation
        pickerRewardPending = false
        challengeId = null
        if (!earned) {
            notice = JournalPhotoCopy.adUnavailable
            return false
        }
        val verified = awaitVerifiedCredit()
        if (ticket != generation) return false
        if (!verified) {
            notice = JournalPhotoCopy.adUnavailable
            return false
        }
        pickerCredits += 1
        notice = null
        return true
    }

    private suspend fun awaitVerifiedCredit(): Boolean {
        val ticket = generation
        val baseline = rewardCountBeforeAd
        repeat(12) {
            kotlinx.coroutines.delay(1000)
            if (ticket != generation || !refresh("")) return false
            if ((allowance?.rewardAvailable ?: 0) > baseline) return true
        }
        return false
    }

    suspend fun awaitDraftRewards(entryId: String): Boolean {
        val ticket = generation
        if (draftRewardPendingVerification == 0) return true
        repeat(10) {
            if (ticket != generation || !refresh(entryId)) return false
            if ((allowance?.rewardAvailable ?: 0) >= draftRewardPendingVerification) {
                draftRewardPendingVerification = 0
                return true
            }
            kotlinx.coroutines.delay(1000)
        }
        if (ticket != generation) return false
        notice = localized("loc_journalphotosession_reklam_odulu_henuz_sunucuda_dogrulanmadi_fotograflar_secili_kaldi")
        return false
    }

    suspend fun refresh(entryId: String): Boolean {
        val ticket = generation
        val latest = photos.allowance(entryId)
        if (ticket != generation) return false
        allowance = latest
        return true
    }

    suspend fun begin(entryId: String?): PhotoStep {
        val ticket = generation
        if (queued.isEmpty()) return PhotoStep.Held
        if (entryId.isNullOrBlank()) {
            notice = JournalPhotoCopy.saveFirst
            return PhotoStep.Held
        }
        if (busy) return PhotoStep.Held
        if (allowance == null && !refresh(entryId)) return PhotoStep.Held
        if (ticket != generation) return PhotoStep.Held
        return proceed(entryId)
    }

    private suspend fun proceed(entryId: String): PhotoStep {
        val ticket = generation
        val bytes = queued.firstOrNull() ?: return PhotoStep.Uploaded
        if (allowance == null && !refresh(entryId)) return PhotoStep.Held
        if (ticket != generation) return PhotoStep.Held
        val slot = allowance ?: return PhotoStep.Held
        if (slot.entryPhotoRemaining == 0) {
            notice = JournalPhotoCopy.limit
            return PhotoStep.Held
        }
        // Upload is independent of rewarded-ad verification.
        return upload(entryId, bytes)
    }

    suspend fun finishReward(entryId: String, earned: Boolean): PhotoStep {
        val ticket = generation
        val bytes = pending
        val challenge = challengeId
        challengeId = null
        if (bytes == null || challenge == null || busy) return PhotoStep.Held
        if (!earned) {
            notice = JournalPhotoCopy.adUnavailable
            return PhotoStep.Held
        }
        val before = allowance?.rewardAvailable ?: 0
        if (!refresh(entryId) || ticket != generation) return PhotoStep.Held
        if ((allowance?.rewardAvailable ?: 0) <= before) {
            notice = JournalPhotoCopy.adUnavailable
            return PhotoStep.Held
        }
        return upload(entryId, bytes)
    }

    private suspend fun upload(entryId: String, bytes: ByteArray): PhotoStep {
        val ticket = generation
        busy = true
        try {
            photos.upload(entryId, bytes)
            if (ticket != generation) return PhotoStep.Held
            if (queued.isNotEmpty()) queued.removeFirst()
            sent.add(bytes)
            notice = null
            uploads += 1
            if (!refresh(entryId)) return PhotoStep.Held
        } catch (error: ApiException) {
            if (ticket != generation) return PhotoStep.Held
            notice = photoFailure(error.code) + localized("loc_journalphotosession_http_kod", error.status, error.code)
            return PhotoStep.Held
        } finally {
            if (ticket == generation) busy = false
        }
        return proceed(entryId)
    }
}
