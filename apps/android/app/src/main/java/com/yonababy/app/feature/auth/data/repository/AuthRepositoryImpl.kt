package com.yonababy.app.feature.auth.data.repository

import com.yonababy.app.api.AuthSession
import com.yonababy.app.api.CredentialsBody
import com.yonababy.app.api.EmailBody
import com.yonababy.app.api.FirebaseAuthBody
import com.yonababy.app.api.FirebaseUpgradeBody
import com.yonababy.app.api.EmptyBody
import com.yonababy.app.api.PasswordChangeBody
import com.yonababy.app.api.RefreshBody
import com.yonababy.app.api.RegisterBody
import com.yonababy.app.api.UpgradeBody
import com.yonababy.app.api.toSession
import com.yonababy.app.feature.auth.data.api.AuthApi
import com.yonababy.app.feature.auth.domain.repository.AuthRepository
import com.yonababy.app.network.messageOutcome
import com.yonababy.app.network.networkCall
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class AuthRepositoryImpl @Inject constructor(
    private val api: AuthApi,
) : AuthRepository {
    private val empty = EmptyBody()

    override suspend fun continueAsGuest(): AuthSession = networkCall { api.guest(empty).toSession() }

    override suspend fun login(email: String, password: String): AuthSession =
        networkCall { api.login(CredentialsBody(email.trim().lowercase(), password)).toSession() }

    override suspend fun register(email: String, password: String, displayName: String): AuthSession =
        networkCall {
            api.register(RegisterBody(email.trim().lowercase(), password, displayName.trim())).toSession()
        }

    override suspend fun upgrade(email: String, password: String, displayName: String): AuthSession =
        networkCall {
            api.upgradeGuest(UpgradeBody("password", email.trim().lowercase(), password, displayName.trim())).toSession()
        }

    override suspend fun exchangeIdentity(idToken: String, displayName: String?): AuthSession =
        networkCall { api.firebase(FirebaseAuthBody(idToken, displayName?.trim()?.ifBlank { null })).toSession() }

    override suspend fun upgradeIdentity(idToken: String, displayName: String): AuthSession =
        networkCall { api.upgradeFirebase(FirebaseUpgradeBody("firebase", idToken, displayName.trim())).toSession() }

    override suspend fun linkIdentity(idToken: String): AuthSession =
        networkCall { api.linkFirebase(FirebaseAuthBody(idToken)).toSession() }

    override suspend fun changePassword(currentPassword: String, password: String): AuthSession =
        networkCall { api.changePassword(PasswordChangeBody(currentPassword, password)).toSession() }

    override suspend fun requestPasswordReset(email: String): Pair<Int, String> =
        messageOutcome { api.passwordReset(EmailBody(email.trim().lowercase())) }

    override suspend fun logout(refreshToken: String) {
        val response = api.logout(RefreshBody(refreshToken))
        if (response.isSuccessful || response.code() == 401) {
            return
        }
    }
}
