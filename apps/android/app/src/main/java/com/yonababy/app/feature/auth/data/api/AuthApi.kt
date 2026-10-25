package com.yonababy.app.feature.auth.data.api

import com.yonababy.app.api.AuthWire
import com.yonababy.app.api.CredentialsBody
import com.yonababy.app.api.DeletionWire
import com.yonababy.app.api.EmailBody
import com.yonababy.app.api.FirebaseAuthBody
import com.yonababy.app.api.FirebaseUpgradeBody
import com.yonababy.app.api.EmptyBody
import com.yonababy.app.api.MessageWire
import com.yonababy.app.api.PasswordChangeBody
import com.yonababy.app.api.ProfileBody
import com.yonababy.app.api.RefreshBody
import com.yonababy.app.api.RegisterBody
import com.yonababy.app.api.UpgradeBody
import com.yonababy.app.api.UserWire
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.PATCH
import retrofit2.http.POST

interface AuthApi {
    @POST("/api/v1/auth/guest")
    suspend fun guest(@Body body: EmptyBody): AuthWire

    @POST("/api/v1/auth/login")
    suspend fun login(@Body body: CredentialsBody): AuthWire

    @POST("/api/v1/auth/register")
    suspend fun register(@Body body: RegisterBody): AuthWire

    @POST("/api/v1/auth/upgrade-guest")
    suspend fun upgradeGuest(@Body body: UpgradeBody): AuthWire

    @POST("/api/v1/auth/firebase")
    suspend fun firebase(@Body body: FirebaseAuthBody): AuthWire

    @POST("/api/v1/auth/upgrade-guest")
    suspend fun upgradeFirebase(@Body body: FirebaseUpgradeBody): AuthWire

    @POST("/api/v1/auth/link-firebase")
    suspend fun linkFirebase(@Body body: FirebaseAuthBody): AuthWire

    @POST("/api/v1/auth/password")
    suspend fun changePassword(@Body body: PasswordChangeBody): AuthWire

    @POST("/api/v1/auth/password-reset/request")
    suspend fun passwordReset(@Body body: EmailBody): MessageWire

    @POST("/api/v1/auth/refresh")
    suspend fun refresh(@Body body: RefreshBody): AuthWire

    @POST("/api/v1/auth/logout")
    suspend fun logout(@Body body: RefreshBody): Response<EmptyBody>

    @GET("/api/v1/me")
    suspend fun me(): UserWire

    @DELETE("/api/v1/me")
    suspend fun deleteMe(): DeletionWire

    @PATCH("/api/v1/users/me")
    suspend fun updateProfile(@Body body: ProfileBody): UserWire

    @POST("/api/v1/account-deletion-requests/me/cancel")
    suspend fun cancelDeletion(@Body body: EmptyBody): DeletionWire
}
