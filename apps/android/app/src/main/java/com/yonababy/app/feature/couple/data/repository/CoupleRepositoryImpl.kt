package com.yonababy.app.feature.couple.data.repository

import com.yonababy.app.api.YonababyApi
import com.yonababy.app.feature.couple.domain.repository.CoupleRepository
import com.yonababy.app.feature.couple.model.CoupleInviteResult
import com.yonababy.app.feature.couple.model.CouplePreview
import com.yonababy.app.feature.couple.model.CoupleReminderWrite
import com.yonababy.app.feature.couple.model.CoupleSpace
import com.yonababy.app.feature.couple.model.CoupleStatus
import com.yonababy.app.session.SessionManager
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class CoupleRepositoryImpl @Inject constructor(
    private val api: YonababyApi,
    private val session: SessionManager,
) : CoupleRepository {
    override suspend fun coupleStatus(): CoupleStatus = session.requireSession { api.coupleStatus() }

    override suspend fun coupleInvite(email: String, message: String): CoupleInviteResult =
        session.requireSession { api.coupleInvite(email, message) }

    override suspend fun couplePreview(token: String): CouplePreview = session.requireSession { api.couplePreview(token) }

    override suspend fun coupleAccept(id: String, token: String) {
        session.requireSession { api.coupleAccept(id, token) }
    }

    override suspend fun coupleDecline(id: String, token: String) {
        session.requireSession { api.coupleDecline(id, token) }
    }

    override suspend fun coupleRevoke(id: String) {
        session.requireSession { api.coupleRevoke(id) }
    }

    override suspend fun coupleEnd() {
        session.requireSession { api.coupleEnd() }
    }

    override suspend fun coupleLeave() {
        session.requireSession { api.coupleLeave() }
    }

    override suspend fun coupleSpace(): CoupleSpace = session.requireSession { api.coupleSpace() }

    override suspend fun coupleMemory(body: String) {
        session.requireSession { api.coupleMemory(body) }
    }

    override suspend fun coupleDeleteMemory(id: String) {
        session.requireSession { api.coupleDeleteMemory(id) }
    }

    override suspend fun coupleReminder(body: CoupleReminderWrite) {
        session.requireSession { api.coupleReminder(body) }
    }
}
