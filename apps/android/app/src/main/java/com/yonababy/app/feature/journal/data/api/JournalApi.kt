package com.yonababy.app.feature.journal.data.api

import com.yonababy.app.api.EmptyBody
import com.yonababy.app.api.JournalEntryWire
import com.yonababy.app.api.JournalPageWire
import com.yonababy.app.feature.journal.model.JournalWrite
import okhttp3.RequestBody
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.PATCH
import retrofit2.http.POST
import retrofit2.http.Path
import retrofit2.http.Query

interface JournalApi {
    @GET("/api/v1/journal")
    suspend fun journal(@Query("page") page: Int, @Query("limit") limit: Int): JournalPageWire

    @POST("/api/v1/journal")
    suspend fun createJournal(@Body body: JournalWrite): JournalEntryWire

    @PATCH("/api/v1/journal/{id}")
    suspend fun updateJournal(@Path("id") id: String, @Body body: JournalWrite): JournalEntryWire

    @DELETE("/api/v1/journal/{id}")
    suspend fun deleteJournal(@Path("id") id: String): EmptyBody?

    @GET("/api/v1/journal/photo-allowance")
    suspend fun photoAllowance(@Query("entryId") entryId: String): PhotoAllowanceWire

    @POST("/api/v1/journal/photo-rewards/challenges")
    suspend fun photoChallenge(): PhotoChallengeWire

    @POST("/api/v1/journal/{id}/media")
    suspend fun uploadJournalMedia(@Path("id") id: String, @Body body: RequestBody): JournalMediaWire
}

data class PhotoAllowanceWire(
    val date: String,
    val resetsOn: String,
    val freeAvailable: Boolean,
    val freeUsed: Boolean,
    val rewardAvailable: Int,
    val rewardRequired: Boolean,
    val entryPhotoCount: Int,
    val entryPhotoRemaining: Int,
    val entryPhotoLimit: Int,
    val rewardVerification: Boolean,
)

data class PhotoChallengeWire(
    val challengeId: String,
    val customData: String,
)

data class JournalMediaWire(
    val id: String,
)
