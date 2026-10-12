package com.yonababy.app.feature.guide.data.api

import com.yonababy.app.feature.guide.model.GuideArticle
import com.yonababy.app.feature.guide.model.GuideCategory
import com.yonababy.app.feature.guide.model.GuidePage
import com.yonababy.app.feature.guide.model.GuideSuggested
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.Path
import retrofit2.http.Query

interface GuideApi {
    @GET("/api/v1/pregnancy-guide/categories")
    suspend fun categories(): List<GuideCategory>

    @GET("/api/v1/pregnancy-guide")
    suspend fun page(
        @Query("category") category: String?,
        @Query("q") query: String?,
        @Query("saved") saved: String?,
        @Query("offset") offset: Int,
    ): GuidePage

    @GET("/api/v1/pregnancy-guide/suggested")
    suspend fun suggested(): GuideSuggested

    @GET("/api/v1/pregnancy-guide/{slug}")
    suspend fun detail(@Path("slug") slug: String): GuideArticle

    @POST("/api/v1/pregnancy-guide/{slug}/save")
    suspend fun save(@Path("slug") slug: String): GuideArticle

    @DELETE("/api/v1/pregnancy-guide/{slug}/save")
    suspend fun unsave(@Path("slug") slug: String): GuideArticle
}
