package com.yonababy.app

import com.yonababy.app.feature.journal.domain.repository.JournalPhotoRepository
import com.yonababy.app.feature.journal.model.PhotoAllowance
import com.yonababy.app.feature.journal.model.PhotoChallenge
import com.yonababy.app.feature.journal.viewmodel.JournalPhotoSession
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.async
import kotlinx.coroutines.CompletableDeferred
import org.junit.Assert.*
import org.junit.Test

class JournalPhotoConsentTest {
    @Test fun lateAllowanceCannotReopenAClearedPhotoSession() = runBlocking {
        val photos = ConsentPhotos(count = 1, pause = true)
        val session = JournalPhotoSession(photos)
        val request = async { session.requestPickerReward("old-entry") }
        photos.started.await()
        session.clear()
        photos.release.complete(Unit)
        assertFalse(request.await())
        assertNull(session.allowance)
        assertNull(session.challengeId)
        assertFalse(session.isPickerRewardPending())
    }

    @Test fun firstDraftPhotoDoesNotRequireAReward() = runBlocking {
        val session = JournalPhotoSession(ConsentPhotos())
        assertFalse(session.pickerNeedsReward(null))
        assertTrue(session.requestDraftPickerReward())
        assertNull(session.challengeId)
    }

    @Test fun secondDraftPhotoRequestsConsentWithoutOpeningThePicker() = runBlocking {
        val session = JournalPhotoSession(ConsentPhotos())
        session.stage(byteArrayOf(1))
        assertTrue(session.pickerNeedsReward(null))
        assertFalse(session.requestDraftPickerReward())
        assertNotNull(session.challengeId)
        assertTrue(session.isPickerRewardPending())
    }

    @Test fun cancellationClearsOnlyTheRewardRequest() = runBlocking {
        val session = JournalPhotoSession(ConsentPhotos())
        session.stage(byteArrayOf(1))
        session.requestDraftPickerReward()
        session.cancelReward()
        assertNull(session.challengeId)
        assertFalse(session.isPickerRewardPending())
        assertTrue(session.pending.contentEquals(byteArrayOf(1)))
        assertNull(session.notice)
    }

    @Test fun earnedDraftCreditSurvivesClosingThePicker() = runBlocking {
        val session = JournalPhotoSession(ConsentPhotos())
        session.stage(byteArrayOf(1))
        session.requestDraftPickerReward()
        assertTrue(session.completeDraftPickerReward(true))
        assertFalse(session.pickerNeedsReward(null))
        assertTrue(session.requestDraftPickerReward())
        assertNull(session.challengeId)
        session.stage(byteArrayOf(2))
        assertTrue(session.pickerNeedsReward(null))
    }

    @Test fun existingEntryCreditIsConsumedByOneSelection() = runBlocking {
        val session = JournalPhotoSession(ConsentPhotos(count = 1))
        session.refresh("entry")
        assertTrue(session.pickerNeedsReward("entry"))
        assertFalse(session.requestPickerReward("entry"))
        assertTrue(session.completePickerReward("entry", true))
        assertFalse(session.pickerNeedsReward("entry"))
        assertTrue(session.requestPickerReward("entry"))
        session.stage(byteArrayOf(2))
        assertTrue(session.pickerNeedsReward("entry"))
    }

    @Test fun unavailableRewardKeepsThePhotoAndDoesNotOpenThePicker() = runBlocking {
        val session = JournalPhotoSession(ConsentPhotos())
        session.stage(byteArrayOf(1))
        session.requestDraftPickerReward()
        assertFalse(session.completeDraftPickerReward(false))
        assertTrue(session.pending.contentEquals(byteArrayOf(1)))
        assertTrue(session.pickerNeedsReward(null))
    }
}

private class ConsentPhotos(private val count: Int = 0, private val pause: Boolean = false) : JournalPhotoRepository {
    val started = CompletableDeferred<Unit>()
    val release = CompletableDeferred<Unit>()
    override suspend fun allowance(entryId: String): PhotoAllowance {
        started.complete(Unit)
        if (pause) release.await()
        return PhotoAllowance("2026-10-20", "2026-10-21", true, false, 0, false, count, 3 - count, 3, false)
    }
    override suspend fun challenge() = PhotoChallenge("unused", "unused")
    override suspend fun upload(entryId: String, jpeg: ByteArray) = Unit
}
