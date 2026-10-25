package com.yonababy.app.feature.spirit.data.api

import com.yonababy.app.api.EmptyBody
import com.yonababy.app.api.SpiritCatalogWire
import com.yonababy.app.api.SpiritItemWire
import com.yonababy.app.api.SpiritJourneyWire
import com.yonababy.app.api.SpiritListWire
import com.yonababy.app.api.SpiritRefreshWire
import com.yonababy.app.api.SpiritThemesWire
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.Path
import retrofit2.http.Query

interface SpiritApi {
    @GET("/api/v1/content/{id}")
    suspend fun spiritContent(@Path("id") id: String): SpiritItemWire

    @GET("/api/v1/content")
    suspend fun spiritCatalog(): SpiritCatalogWire

    @GET("/api/v1/content/journey")
    suspend fun spiritJourney(): SpiritJourneyWire

    @GET("/api/v1/content/journey/refresh")
    suspend fun refreshSpiritJourney(@Query("role") role: String, @Query("exclude") exclude: String): SpiritRefreshWire

    @GET("/api/v1/content/birth-preparation")
    suspend fun birthPreparation(): SpiritJourneyWire

    @GET("/api/v1/content/themes")
    suspend fun spiritThemes(): SpiritThemesWire

    @GET("/api/v1/content/favorites")
    suspend fun spiritFavorites(): SpiritListWire

    @GET("/api/v1/content/history")
    suspend fun spiritHistory(): SpiritListWire

    @POST("/api/v1/content/{id}/favorite")
    suspend fun addSpiritFavorite(@Path("id") id: String, @Body body: EmptyBody): EmptyBody?

    @DELETE("/api/v1/content/{id}/favorite")
    suspend fun removeSpiritFavorite(@Path("id") id: String): EmptyBody?
}
