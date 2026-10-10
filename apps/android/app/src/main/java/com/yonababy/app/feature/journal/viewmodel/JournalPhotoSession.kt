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
    var pending: ByteArray? = null
        private set
    var allowance: PhotoAllowance? = null
        private set
    var notice: String? = null
        private set
    var uploads = 0
        private set
    var challengeId: String? = null
        private set
    private var busy = false

    fun stage(bytes: ByteArray) {
        pending = bytes
        notice = null
    }

    suspend fun refresh(entryId: String) {
        allowance = photos.allowance(entryId)
    }

    suspend fun begin(entryId: String?): PhotoStep {
        val bytes = pending ?: return PhotoStep.Held
        if (entryId.isNullOrBlank()) {
            notice = JournalPhotoCopy.saveFirst
            return PhotoStep.Held
        }
        if (busy) return PhotoStep.Held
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
        return try {
            photos.upload(entryId, bytes)
            pending = null
            notice = null
            uploads += 1
            refresh(entryId)
            PhotoStep.Uploaded
        } catch (error: ApiException) {
            notice = photoFailure(error.code)
            PhotoStep.Held
        } finally {
            busy = false
        }
    }
}
