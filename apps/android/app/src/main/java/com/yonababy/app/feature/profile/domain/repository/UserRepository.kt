package com.yonababy.app.feature.profile.domain.repository

import com.yonababy.app.api.DeletionGlance
import com.yonababy.app.api.UserGlance

interface UserRepository {
    suspend fun profile(): UserGlance

    suspend fun updateProfile(displayName: String): UserGlance

    suspend fun requestDeletion(): DeletionGlance

    suspend fun cancelDeletion(): DeletionGlance
}
