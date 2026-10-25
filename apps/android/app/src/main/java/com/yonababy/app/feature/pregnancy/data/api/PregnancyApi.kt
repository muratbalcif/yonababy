package com.yonababy.app.feature.pregnancy.data.api

import com.yonababy.app.api.BabyNameBody
import com.yonababy.app.api.BirthBody
import com.yonababy.app.api.EmptyBody
import com.yonababy.app.api.PreferencesWire
import com.yonababy.app.api.PregnancyBody
import com.yonababy.app.api.PregnancyWire
import com.yonababy.app.api.WeekWire
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.PATCH
import retrofit2.http.POST
import retrofit2.http.Path

interface PregnancyApi {
    @GET("/api/v1/pregnancy")
    suspend fun pregnancy(): Response<PregnancyWire>

    @POST("/api/v1/pregnancy")
    suspend fun savePregnancy(@Body body: PregnancyBody): PregnancyWire

    @PATCH("/api/v1/pregnancy/baby-name")
    suspend fun saveBabyName(@Body body: BabyNameBody): PregnancyWire

    @POST("/api/v1/pregnancy/close")
    suspend fun closePregnancy(@Body body: EmptyBody): EmptyBody?

    @POST("/api/v1/pregnancy/birth")
    suspend fun recordBirth(@Body body: BirthBody): PregnancyWire

    @PATCH("/api/v1/pregnancy/birth")
    suspend fun correctBirth(@Body body: BirthBody): PregnancyWire

    @POST("/api/v1/pregnancy/birth/undo")
    suspend fun undoBirth(@Body body: EmptyBody): PregnancyWire

    @GET("/api/v1/pregnancy/weeks/{week}")
    suspend fun week(@Path("week") week: Int): WeekWire?

    @GET("/api/v1/preferences")
    suspend fun preferences(): PreferencesWire

    @PATCH("/api/v1/preferences")
    suspend fun savePreferences(@Body body: PreferencesWire): PreferencesWire
}
