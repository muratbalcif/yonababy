package com.yonababy.app.feature.profile.data.repository

import com.yonababy.app.api.DeletionGlance
import com.yonababy.app.api.EmptyBody
import com.yonababy.app.api.ProfileBody
import com.yonababy.app.api.UserGlance
import com.yonababy.app.api.toGlance
import com.yonababy.app.feature.auth.data.api.AuthApi
import com.yonababy.app.feature.profile.domain.repository.UserRepository
import com.yonababy.app.network.networkCall
import com.yonababy.app.session.SessionManager
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class UserRepositoryImpl @Inject constructor(
    private val api: AuthApi,
    private val session: SessionManager,
) : UserRepository {
    private val empty = EmptyBody()

    override suspend fun profile(): UserGlance = session.requireSession { api.me().toGlance() }

    override suspend fun updateProfile(displayName: String): UserGlance =
        session.requireSession { api.updateProfile(ProfileBody(displayName)).toGlance() }

    override suspend fun requestDeletion(): DeletionGlance = session.requireSession { api.deleteMe().toGlance() }

    override suspend fun cancelDeletion(): DeletionGlance =
        session.requireSession { api.cancelDeletion(empty).toGlance() }
}
