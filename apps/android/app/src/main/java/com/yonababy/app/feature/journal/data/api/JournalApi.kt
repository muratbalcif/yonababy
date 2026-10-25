package com.yonababy.app.feature.journal.data.api

import com.yonababy.app.api.EmptyBody
import com.yonababy.app.api.JournalEntryWire
import com.yonababy.app.api.JournalPageWire
import com.yonababy.app.feature.journal.model.JournalWrite
import okhttp3.RequestBody
import okhttp3.ResponseBody
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.PATCH
import retrofit2.http.POST
import retrofit2.http.Path
import retrofit2.http.Query

interface JournalApi {
    @GET("/api/v1/journal")
    suspend fun journal(
        @Query("page") page: Int,
        @Query("limit") limit: Int,
        @Query("week") week: Int? = null,
    ): JournalPageWire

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

    @GET("/api/v1/journal/{id}/media")
    suspend fun journalMedia(@Path("id") id: String): JournalMediaListWire

    @GET("/api/v1/journal/{id}/media/{mediaId}/content")
    suspend fun journalMediaContent(@Path("id") id: String, @Path("mediaId") mediaId: String): ResponseBody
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
    val userTotalPhotoCount: Int = 0,
    val freePhotoRemaining: Int = 3,
)

data class PhotoChallengeWire(
    val challengeId: String,
    val customData: String,
)

data class JournalMediaWire(
    val id: String,
)

data class JournalMediaListWire(
    val items: List<JournalMediaRefWire> = emptyList(),
)

data class JournalMediaRefWire(
    val id: String,
)
