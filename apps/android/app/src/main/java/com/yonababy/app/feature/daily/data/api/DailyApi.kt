package com.yonababy.app.feature.daily.data.api

import com.yonababy.app.api.CategoriesBody
import com.yonababy.app.api.CategoriesWire
import com.yonababy.app.api.DailyItemWire
import com.yonababy.app.api.DailyPageWire
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.PATCH
import retrofit2.http.Path

interface DailyApi {
    @GET("/api/v1/daily")
    suspend fun daily(): DailyPageWire

    @GET("/api/v1/daily/notification")
    suspend fun dailyNotice(): DailyPageWire

    @GET("/api/v1/daily/{id}")
    suspend fun dailyById(@Path("id") id: String): DailyItemWire

    @GET("/api/v1/daily/categories")
    suspend fun dailyCategories(): CategoriesWire

    @PATCH("/api/v1/daily/categories")
    suspend fun saveDailyCategories(@Body body: CategoriesBody): CategoriesWire
}
