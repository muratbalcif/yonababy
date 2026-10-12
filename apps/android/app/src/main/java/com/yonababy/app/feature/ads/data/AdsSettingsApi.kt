package com.yonababy.app.feature.ads.data

import retrofit2.http.GET

interface AdsSettingsApi {
    @GET("/api/v1/ads/settings")
    suspend fun settings(): com.yonababy.app.feature.ads.model.AdsSettings
}
