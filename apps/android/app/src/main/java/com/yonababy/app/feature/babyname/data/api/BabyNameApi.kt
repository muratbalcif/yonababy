package com.yonababy.app.feature.babyname.data.api

import com.yonababy.app.api.BabyNameItemWire
import com.yonababy.app.api.BabyNamePageWire
import com.yonababy.app.api.BabyTraitListWire
import com.yonababy.app.api.FavoriteBody
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.PUT
import retrofit2.http.Path
import retrofit2.http.Query

interface BabyNameApi {
    @GET("/api/v1/baby-names/traits")
    suspend fun babyNameTraits(): BabyTraitListWire

    @GET("/api/v1/baby-names")
    suspend fun babyNames(
        @Query("limit") limit: Int,
        @Query("seed") seed: String,
        @Query("gender") gender: String?,
        @Query("traits") traits: String?,
        @Query("search") search: String?,
        @Query("favorites") favorites: String?,
        @Query("cursor") cursor: String?,
    ): BabyNamePageWire

    @PUT("/api/v1/baby-names/{id}/favorite")
    suspend fun favoriteBabyName(@Path("id") id: String, @Body body: FavoriteBody): BabyNameItemWire?
}
