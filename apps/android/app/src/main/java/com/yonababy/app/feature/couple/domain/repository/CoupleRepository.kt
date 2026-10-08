package com.yonababy.app.feature.couple.domain.repository

import com.yonababy.app.feature.couple.model.CoupleInviteResult
import com.yonababy.app.feature.couple.model.CouplePreview
import com.yonababy.app.feature.couple.model.CoupleReminderWrite
import com.yonababy.app.feature.couple.model.CoupleSpace
import com.yonababy.app.feature.couple.model.CoupleStatus

interface CoupleRepository {
    suspend fun coupleStatus(): CoupleStatus

    suspend fun coupleInvite(email: String, message: String): CoupleInviteResult

    suspend fun couplePreview(token: String): CouplePreview

    suspend fun coupleAccept(id: String, token: String)

    suspend fun coupleDecline(id: String, token: String)

    suspend fun coupleRevoke(id: String)

    suspend fun coupleEnd()

    suspend fun coupleLeave()

    suspend fun coupleSpace(): CoupleSpace

    suspend fun coupleMemory(body: String)

    suspend fun coupleDeleteMemory(id: String)

    suspend fun coupleReminder(body: CoupleReminderWrite)
}
