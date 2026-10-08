package com.yonababy.app.feature.forum.data.remote

import com.yonababy.app.api.EmptyBody
import com.yonababy.app.api.ForumCatalogWire
import com.yonababy.app.api.ForumFollowWire
import com.yonababy.app.api.ForumLikeWire
import com.yonababy.app.api.ForumNicknameBody
import com.yonababy.app.api.ForumReplyBody
import com.yonababy.app.api.ForumReplyPageWire
import com.yonababy.app.api.ForumReplyWire
import com.yonababy.app.api.ForumReportBody
import com.yonababy.app.api.ForumSelfWire
import com.yonababy.app.api.ForumTargetBody
import com.yonababy.app.api.ForumTopicBody
import com.yonababy.app.api.ForumTopicDetailWire
import com.yonababy.app.api.ForumTopicEditBody
import com.yonababy.app.api.ForumTopicPageWire
import com.yonababy.app.api.ForumTopicWire
import retrofit2.Call
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.HTTP
import retrofit2.http.Header
import retrofit2.http.PATCH
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Path
import retrofit2.http.Query

interface ForumApi {
    @GET("/api/v1/forum/categories")
    fun categories(@Header("authorization") authorization: String): Call<ForumCatalogWire>

    @GET("/api/v1/forum/topics")
    fun topics(
        @Header("authorization") authorization: String,
        @Query("page") page: Int,
        @Query("limit") limit: Int,
        @Query("categoryId") categoryId: String?,
        @Query("q") query: String?,
        @Query("sort") sort: String?,
    ): Call<ForumTopicPageWire>

    @GET("/api/v1/forum/topics/{id}")
    fun topic(@Header("authorization") authorization: String, @Path("id") id: String): Call<ForumTopicDetailWire>

    @POST("/api/v1/forum/topics")
    fun createTopic(@Header("authorization") authorization: String, @Body body: ForumTopicBody): Call<ForumTopicWire>

    @PATCH("/api/v1/forum/topics/{id}")
    fun updateTopic(
        @Header("authorization") authorization: String,
        @Path("id") id: String,
        @Body body: ForumTopicEditBody,
    ): Call<ForumTopicWire>

    @DELETE("/api/v1/forum/topics/{id}")
    fun deleteTopic(@Header("authorization") authorization: String, @Path("id") id: String): Call<EmptyBody>

    @GET("/api/v1/forum/topics/{id}/replies")
    fun replies(
        @Header("authorization") authorization: String,
        @Path("id") id: String,
        @Query("page") page: Int,
        @Query("limit") limit: Int,
    ): Call<ForumReplyPageWire>

    @POST("/api/v1/forum/topics/{id}/replies")
    fun createReply(
        @Header("authorization") authorization: String,
        @Path("id") id: String,
        @Body body: ForumReplyBody,
    ): Call<ForumReplyWire>

    @PATCH("/api/v1/forum/replies/{id}")
    fun updateReply(
        @Header("authorization") authorization: String,
        @Path("id") id: String,
        @Body body: ForumReplyBody,
    ): Call<ForumReplyWire>

    @DELETE("/api/v1/forum/replies/{id}")
    fun deleteReply(@Header("authorization") authorization: String, @Path("id") id: String): Call<EmptyBody>

    @POST("/api/v1/forum/likes")
    fun like(@Header("authorization") authorization: String, @Body body: ForumTargetBody): Call<ForumLikeWire>

    @HTTP(method = "DELETE", path = "/api/v1/forum/likes", hasBody = true)
    fun unlike(@Header("authorization") authorization: String, @Body body: ForumTargetBody): Call<ForumLikeWire>

    @POST("/api/v1/forum/reports")
    fun report(@Header("authorization") authorization: String, @Body body: ForumReportBody): Call<EmptyBody>

    @POST("/api/v1/forum/topics/{id}/follow")
    fun follow(
        @Header("authorization") authorization: String,
        @Path("id") id: String,
        @Body body: EmptyBody,
    ): Call<ForumFollowWire>

    @DELETE("/api/v1/forum/topics/{id}/follow")
    fun unfollow(@Header("authorization") authorization: String, @Path("id") id: String): Call<ForumFollowWire>

    @GET("/api/v1/forum/following")
    fun following(
        @Header("authorization") authorization: String,
        @Query("page") page: Int,
        @Query("limit") limit: Int,
        @Query("q") query: String?,
    ): Call<ForumTopicPageWire>

    @GET("/api/v1/forum/me")
    fun me(
        @Header("authorization") authorization: String,
        @Query("page") page: Int,
        @Query("limit") limit: Int,
    ): Call<ForumSelfWire>

    @PUT("/api/v1/forum/me/profile")
    fun saveNickname(@Header("authorization") authorization: String, @Body body: ForumNicknameBody): Call<ForumSelfWire>
}
