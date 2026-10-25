package com.yonababy.app.feature.prenatal.data.api

import com.yonababy.app.feature.prenatal.model.PrenatalBoard
import com.yonababy.app.feature.prenatal.model.PrenatalUpload
import com.yonababy.app.feature.prenatal.model.PrenatalWrite
import okhttp3.RequestBody
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.PATCH
import retrofit2.http.POST
import retrofit2.http.Path

interface PrenatalApi {
    @GET("/api/v1/prenatal-tests")
    suspend fun board(): PrenatalBoard

    @POST("/api/v1/prenatal-tests/items")
    suspend fun add(@Body body: PrenatalWrite): PrenatalBoard

    @PATCH("/api/v1/prenatal-tests/items/{id}")
    suspend fun update(@Path("id") id: String, @Body body: PrenatalWrite): PrenatalBoard

    @DELETE("/api/v1/prenatal-tests/items/{id}")
    suspend fun remove(@Path("id") id: String): PrenatalBoard

    @POST("/api/v1/prenatal-tests/items/{id}/attachments")
    suspend fun attach(
        @Path("id") id: String,
        @Header("X-File-Name") fileName: String,
        @Body body: RequestBody,
    ): PrenatalUpload
}
