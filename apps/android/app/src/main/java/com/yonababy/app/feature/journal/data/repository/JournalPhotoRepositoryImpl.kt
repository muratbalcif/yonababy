package com.yonababy.app.feature.journal.data.repository

import com.yonababy.app.api.ApiException
import com.yonababy.app.api.YonababyApi
import com.yonababy.app.feature.journal.domain.repository.JournalPhotoRepository
import com.yonababy.app.feature.journal.model.PhotoAllowance
import com.yonababy.app.feature.journal.model.PhotoChallenge
import com.yonababy.app.feature.journal.model.journalMediaReadsStop
import com.yonababy.app.session.SessionManager
import javax.inject.Inject
import javax.inject.Singleton
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.RequestBody.Companion.toRequestBody

@Singleton
class JournalPhotoRepositoryImpl @Inject constructor(
    private val api: YonababyApi,
    private val session: SessionManager,
) : JournalPhotoRepository {
    private var closed = false

    override fun mediaClosed(): Boolean = closed

    override suspend fun allowance(entryId: String): PhotoAllowance = session.requireSession { api.photoAllowance(entryId) }

    override suspend fun challenge(): PhotoChallenge = session.requireSession { api.photoChallenge() }

    override suspend fun upload(entryId: String, jpeg: ByteArray) {
        session.requireSession {
            api.uploadJournalPhoto(entryId, jpeg.toRequestBody("image/jpeg".toMediaType()))
        }
    }

    override suspend fun cover(entryId: String): ByteArray? {
        if (closed) return null
        return try {
            session.requireSession { api.journalCover(entryId) }
        } catch (error: ApiException) {
            if (journalMediaReadsStop(error.status)) closed = true
            null
        }
    }

    override suspend fun images(entryId: String): List<ByteArray> {
        if (closed) return emptyList()
        return try {
            session.requireSession { api.journalImages(entryId) }
        } catch (error: ApiException) {
            if (journalMediaReadsStop(error.status)) closed = true
            emptyList()
        }
    }
}
