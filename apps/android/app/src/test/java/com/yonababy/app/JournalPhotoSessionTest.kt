package com.yonababy.app

import com.yonababy.app.api.ApiException
import com.yonababy.app.feature.journal.domain.repository.JournalPhotoRepository
import com.yonababy.app.feature.journal.model.JournalPhotoCopy
import com.yonababy.app.feature.journal.model.PhotoAllowance
import com.yonababy.app.feature.journal.model.PhotoChallenge
import com.yonababy.app.feature.journal.model.journalMediaReadsStop
import com.yonababy.app.feature.journal.viewmodel.JournalPhotoSession
import com.yonababy.app.feature.journal.viewmodel.PhotoStep
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class JournalPhotoSessionTest {
    @Test
    fun aClosedPhotoStoreStopsFurtherMediaReads() {
        assertTrue(journalMediaReadsStop(404))
        assertFalse(journalMediaReadsStop(200))
        assertFalse(journalMediaReadsStop(null))
    }

    @Test
    fun freePhotoUploadsWithoutAReward() = runBlocking {
        val photos = FakePhotos()
        val session = JournalPhotoSession(photos)
        session.stage(byteArrayOf(1, 2, 3))
        val step = session.begin("entry")
        assertTrue(step is PhotoStep.Uploaded)
        assertEquals(1, photos.uploads)
        assertEquals(0, photos.challenges)
        assertEquals(null, session.pending)
    }

    @Test
    fun spentFreePhotoAsksForARewardAndKeepsTheSelection() = runBlocking {
        val photos = FakePhotos(rewardRequired = true, verification = false)
        val session = JournalPhotoSession(photos)
        session.stage(byteArrayOf(9))
        val step = session.begin("entry")
        assertTrue(step is PhotoStep.Held)
        assertEquals(0, photos.uploads)
        assertTrue(session.pending.contentEquals(byteArrayOf(9)))
        assertEquals(JournalPhotoCopy.adUnavailable, session.notice)
    }

    @Test
    fun uploadStartsOnlyAfterTheRewardIsVerified() = runBlocking {
        val photos = FakePhotos(rewardRequired = true, verification = true, rewardAvailable = 0)
        val session = JournalPhotoSession(photos)
        session.stage(byteArrayOf(4))
        val step = session.begin("entry")
        assertTrue(step is PhotoStep.NeedReward)
        assertEquals(0, photos.uploads)
        photos.rewardAvailable = 1
        val done = session.finishReward("entry", true)
        assertTrue(done is PhotoStep.Uploaded)
        assertEquals(1, photos.uploads)
        assertEquals(null, session.pending)
    }

    @Test
    fun aFailedUploadKeepsThePhoto() = runBlocking {
        val photos = FakePhotos(uploadError = ApiException(503, "disk", "storage_not_configured"))
        val session = JournalPhotoSession(photos)
        session.stage(byteArrayOf(7))
        val step = session.begin("entry")
        assertTrue(step is PhotoStep.Held)
        assertTrue(session.pending.contentEquals(byteArrayOf(7)))
        assertEquals(JournalPhotoCopy.kept, session.notice)
    }

    @Test
    fun aSecondRewardCallbackDoesNotUploadTwice() = runBlocking {
        val photos = FakePhotos(rewardRequired = true, verification = true, rewardAvailable = 0)
        val session = JournalPhotoSession(photos)
        session.stage(byteArrayOf(8))
        session.begin("entry")
        photos.rewardAvailable = 1
        session.finishReward("entry", true)
        val again = session.finishReward("entry", true)
        assertTrue(again is PhotoStep.Held)
        assertEquals(1, photos.uploads)
    }

    @Test
    fun extraPhotosWaitForARewardBeforeEachUpload() = runBlocking {
        val photos = FollowingPhotos()
        val session = JournalPhotoSession(photos)
        session.stage(byteArrayOf(1))
        session.stage(byteArrayOf(2))
        session.stage(byteArrayOf(3))
        session.stage(byteArrayOf(4))
        assertEquals(3, session.queuedCount)
        assertEquals(JournalPhotoCopy.limit, session.notice)
        val first = session.begin("entry")
        assertTrue(first is PhotoStep.NeedReward)
        assertEquals(1, photos.uploads)
        assertTrue(session.pending.contentEquals(byteArrayOf(2)))
        photos.rewardAvailable = 1
        val second = session.finishReward("entry", true)
        assertTrue(second is PhotoStep.NeedReward)
        assertEquals(2, photos.uploads)
        assertTrue(session.pending.contentEquals(byteArrayOf(3)))
        photos.rewardAvailable = 1
        val third = session.finishReward("entry", true)
        assertTrue(third is PhotoStep.Uploaded)
        assertEquals(3, photos.uploads)
        assertEquals(null, session.pending)
    }

    @Test
    fun threePhotosDisableAnotherAdd() = runBlocking {
        val photos = FakePhotos(remaining = 0, count = 3, free = false)
        val session = JournalPhotoSession(photos)
        session.stage(byteArrayOf(5))
        val step = session.begin("entry")
        assertTrue(step is PhotoStep.Held)
        assertEquals(0, photos.uploads)
        assertEquals(JournalPhotoCopy.limit, session.notice)
        assertTrue(session.pending.contentEquals(byteArrayOf(5)))
    }
}

private class FakePhotos(
    private val free: Boolean = true,
    var rewardAvailable: Int = 0,
    private val rewardRequired: Boolean = false,
    private val verification: Boolean = true,
    private val remaining: Int = 3,
    private val count: Int = 0,
    private val uploadError: ApiException? = null,
) : JournalPhotoRepository {
    var uploads = 0
    var challenges = 0

    override suspend fun allowance(entryId: String) = PhotoAllowance(
        "2026-10-10",
        "2026-10-11",
        free,
        !free,
        rewardAvailable,
        rewardRequired,
        count,
        remaining,
        3,
        verification,
    )

    override suspend fun challenge(): PhotoChallenge {
        challenges += 1
        return PhotoChallenge("challenge", "challenge")
    }

    override suspend fun upload(entryId: String, jpeg: ByteArray) {
        uploadError?.let { throw it }
        uploads += 1
    }
}

private class FollowingPhotos : JournalPhotoRepository {
    var uploads = 0
    var rewardAvailable = 0

    override suspend fun allowance(entryId: String) = PhotoAllowance(
        "2026-10-10",
        "2026-10-11",
        uploads == 0,
        uploads > 0,
        rewardAvailable,
        uploads > 0 && rewardAvailable < 1,
        uploads,
        3 - uploads,
        3,
        true,
    )

    override suspend fun challenge() = PhotoChallenge("challenge", "challenge-$uploads")

    override suspend fun upload(entryId: String, jpeg: ByteArray) {
        uploads += 1
        rewardAvailable = maxOf(0, rewardAvailable - 1)
    }
}
