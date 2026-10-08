package com.yonababy.app.feature.couple.data.api

import com.yonababy.app.api.CoupleAcceptBody
import com.yonababy.app.api.CoupleInviteBody
import com.yonababy.app.api.CoupleInviteWire
import com.yonababy.app.api.CoupleMemoryBody
import com.yonababy.app.api.CouplePreviewWire
import com.yonababy.app.api.CoupleSpaceWire
import com.yonababy.app.api.CoupleStatusWire
import com.yonababy.app.api.CoupleTokenBody
import com.yonababy.app.api.EmptyBody
import com.yonababy.app.feature.couple.model.CoupleReminderWrite
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.Path

interface CoupleApi {
    @GET("/api/v1/couple-sharing")
    suspend fun coupleStatus(): CoupleStatusWire

    @POST("/api/v1/couple-sharing/invitations")
    suspend fun coupleInvite(@Body body: CoupleInviteBody): CoupleInviteWire

    @POST("/api/v1/couple-sharing/invitations/preview")
    suspend fun couplePreview(@Body body: CoupleTokenBody): CouplePreviewWire

    @POST("/api/v1/couple-sharing/invitations/{id}/accept")
    suspend fun coupleAccept(@Path("id") id: String, @Body body: CoupleAcceptBody): EmptyBody?

    @POST("/api/v1/couple-sharing/invitations/{id}/decline")
    suspend fun coupleDecline(@Path("id") id: String, @Body body: CoupleTokenBody): EmptyBody?

    @POST("/api/v1/couple-sharing/invitations/{id}/revoke")
    suspend fun coupleRevoke(@Path("id") id: String, @Body body: EmptyBody): EmptyBody?

    @POST("/api/v1/couple-sharing/end")
    suspend fun coupleEnd(@Body body: EmptyBody): EmptyBody?

    @POST("/api/v1/couple-sharing/leave")
    suspend fun coupleLeave(@Body body: EmptyBody): EmptyBody?

    @GET("/api/v1/couple-sharing/space")
    suspend fun coupleSpace(): CoupleSpaceWire

    @POST("/api/v1/couple-sharing/memories")
    suspend fun coupleMemory(@Body body: CoupleMemoryBody): EmptyBody?

    @DELETE("/api/v1/couple-sharing/memories/{id}")
    suspend fun coupleDeleteMemory(@Path("id") id: String): EmptyBody?

    @POST("/api/v1/couple-sharing/reminders")
    suspend fun coupleReminder(@Body body: CoupleReminderWrite): EmptyBody?
}
