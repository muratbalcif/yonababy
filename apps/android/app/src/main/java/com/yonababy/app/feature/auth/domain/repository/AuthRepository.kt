package com.yonababy.app.feature.auth.domain.repository

import com.yonababy.app.api.AuthSession

interface AuthRepository {
    suspend fun continueAsGuest(): AuthSession

    suspend fun login(email: String, password: String): AuthSession

    suspend fun register(email: String, password: String, displayName: String): AuthSession

    suspend fun upgrade(email: String, password: String, displayName: String): AuthSession

    suspend fun exchangeIdentity(idToken: String, displayName: String?): AuthSession

    suspend fun upgradeIdentity(idToken: String, displayName: String): AuthSession

    suspend fun linkIdentity(idToken: String): AuthSession

    suspend fun changePassword(currentPassword: String, password: String): AuthSession

    suspend fun requestPasswordReset(email: String): Pair<Int, String>

    suspend fun logout(refreshToken: String)
}
