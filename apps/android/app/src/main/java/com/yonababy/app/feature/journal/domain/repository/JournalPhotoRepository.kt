package com.yonababy.app.feature.journal.domain.repository

import com.yonababy.app.feature.journal.model.PhotoAllowance
import com.yonababy.app.feature.journal.model.PhotoChallenge

interface JournalPhotoRepository {
    suspend fun allowance(entryId: String): PhotoAllowance

    suspend fun challenge(): PhotoChallenge

    suspend fun upload(entryId: String, jpeg: ByteArray)

    suspend fun cover(entryId: String): ByteArray? = null

    suspend fun images(entryId: String): List<ByteArray> = emptyList()

    fun mediaClosed(): Boolean = false
}
