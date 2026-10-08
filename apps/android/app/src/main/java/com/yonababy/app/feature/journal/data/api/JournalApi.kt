package com.yonababy.app.feature.journal.data.api

import com.yonababy.app.api.EmptyBody
import com.yonababy.app.api.JournalEntryWire
import com.yonababy.app.api.JournalPageWire
import com.yonababy.app.feature.journal.model.JournalWrite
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
}
