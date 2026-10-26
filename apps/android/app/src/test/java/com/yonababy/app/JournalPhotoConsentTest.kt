package com.yonababy.app

import com.yonababy.app.feature.journal.domain.repository.JournalPhotoRepository
import com.yonababy.app.feature.journal.model.PhotoAllowance
import com.yonababy.app.feature.journal.model.PhotoChallenge
import com.yonababy.app.feature.journal.viewmodel.JournalPhotoSession
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.async
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.test.runTest
import org.junit.Assert.*
import org.junit.Test

class JournalPhotoConsentTest {
    @Test fun lateInitialAllowanceCannotUploadTheNextEditorsPhoto() = runBlocking {
        val photos = ConsentPhotos(pause = true)
        val session = JournalPhotoSession(photos)
        session.stage(byteArrayOf(1))
        val request = async { session.begin("old-entry") }
        photos.started.await()
        session.clear()
        session.stage(byteArrayOf(2))
        photos.release.complete(Unit)
        assertEquals(com.yonababy.app.feature.journal.viewmodel.PhotoStep.Held, request.await())
        assertTrue(session.pending.contentEquals(byteArrayOf(2)))
        assertTrue(session.sent.isEmpty())
        assertEquals(0, session.uploads)
    }

    @Test fun lateDraftAllowanceCannotPrepareAnAdForTheNextEditor() = runBlocking {
        val photos = ConsentPhotos(pause = true, freePhotoRemaining = 0)
        val session = JournalPhotoSession(photos)
        val request = async { session.requestDraftPickerReward() }
        photos.started.await()
        session.clear()
        photos.release.complete(Unit)
        assertFalse(request.await())
        assertNull(session.allowance)
        assertNull(session.challengeId)
        assertFalse(session.isPickerRewardPending())
    }

    @Test fun lateUploadCannotPopulateTheNextEditor() = runBlocking {
        val photos = ConsentPhotos(pauseUpload = true)
        val session = JournalPhotoSession(photos)
        session.stage(byteArrayOf(1))
        val uploading = async { session.begin("old-entry") }
        photos.uploadStarted.await()
        session.clear()
        session.stage(byteArrayOf(2))
        photos.uploadRelease.complete(Unit)
        assertEquals(com.yonababy.app.feature.journal.viewmodel.PhotoStep.Held, uploading.await())
        assertTrue(session.sent.isEmpty())
        assertTrue(session.pending.contentEquals(byteArrayOf(2)))
        assertEquals(0, session.uploads)
    }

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

    @Test fun exhaustedFreePhotosRequestConsentWithoutOpeningThePicker() = runBlocking {
        val session = JournalPhotoSession(ConsentPhotos(freePhotoRemaining = 0))
        session.stage(byteArrayOf(1))
        assertFalse(session.requestDraftPickerReward())
        assertTrue(session.pickerNeedsReward(null))
        assertNotNull(session.challengeId)
        assertTrue(session.isPickerRewardPending())
    }

    @Test fun cancellationClearsOnlyTheRewardRequest() = runBlocking {
        val session = JournalPhotoSession(ConsentPhotos(freePhotoRemaining = 0))
        session.stage(byteArrayOf(1))
        session.requestDraftPickerReward()
        session.cancelReward()
        assertNull(session.challengeId)
        assertFalse(session.isPickerRewardPending())
        assertTrue(session.pending.contentEquals(byteArrayOf(1)))
        assertNull(session.notice)
    }

    @Test fun earnedDraftCreditSurvivesClosingThePicker() = runBlocking {
        val photos = ConsentPhotos(freePhotoRemaining = 0)
        val session = JournalPhotoSession(photos)
        assertFalse(session.requestDraftPickerReward())
        photos.rewardAvailable += 1 // Server callback is visible on the next allowance read.
        assertTrue(session.completeDraftPickerReward(true))
        assertFalse(session.pickerNeedsReward(null))
        assertTrue(session.requestDraftPickerReward())
        assertNull(session.challengeId)
        session.stage(byteArrayOf(1))
        assertTrue(session.pickerNeedsReward(null))
    }

    @Test fun completedAdWithoutServerVerificationDoesNotGrantSelection() = runTest {
        val session = JournalPhotoSession(ConsentPhotos(freePhotoRemaining = 0))
        assertFalse(session.requestDraftPickerReward())
        assertFalse(session.completeDraftPickerReward(true))
        assertTrue(session.pickerNeedsReward(null))
    }

    @Test fun existingEntryCreditIsConsumedByOneSelection() = runBlocking {
        val photos = ConsentPhotos(count = 1, freePhotoRemaining = 0)
        val session = JournalPhotoSession(photos)
        session.refresh("entry")
        assertTrue(session.pickerNeedsReward("entry"))
        assertFalse(session.requestPickerReward("entry"))
        photos.rewardAvailable += 1
        assertTrue(session.completePickerReward("entry", true))
        assertFalse(session.pickerNeedsReward("entry"))
        assertTrue(session.requestPickerReward("entry"))
        session.stage(byteArrayOf(2))
        assertTrue(session.pickerNeedsReward("entry"))
    }

    @Test fun unavailableRewardKeepsThePhotoAndDoesNotOpenThePicker() = runBlocking {
        val session = JournalPhotoSession(ConsentPhotos(freePhotoRemaining = 0))
        session.stage(byteArrayOf(1))
        session.requestDraftPickerReward()
        assertFalse(session.completeDraftPickerReward(false))
        assertTrue(session.pending.contentEquals(byteArrayOf(1)))
        assertTrue(session.pickerNeedsReward(null))
    }
}

private class ConsentPhotos(
    private val count: Int = 0,
    private val pause: Boolean = false,
    private val freePhotoRemaining: Int = 3 - count,
    private val pauseUpload: Boolean = false,
) : JournalPhotoRepository {
    val started = CompletableDeferred<Unit>()
    val release = CompletableDeferred<Unit>()
    val uploadStarted = CompletableDeferred<Unit>()
    val uploadRelease = CompletableDeferred<Unit>()
    var rewardAvailable = 0
    override suspend fun allowance(entryId: String): PhotoAllowance {
        started.complete(Unit)
        if (pause) release.await()
        return PhotoAllowance("2026-10-20", "2026-10-21", freePhotoRemaining > 0, freePhotoRemaining == 0, rewardAvailable, freePhotoRemaining == 0, count, 3 - count, 3, true, 3 - freePhotoRemaining, freePhotoRemaining)
    }
    override suspend fun challenge() = PhotoChallenge("unused", "unused")
    override suspend fun upload(entryId: String, jpeg: ByteArray) {
        uploadStarted.complete(Unit)
        if (pauseUpload) uploadRelease.await()
    }
}
