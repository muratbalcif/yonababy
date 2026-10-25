package com.yonababy.app.feature.forum.data.remote

import com.yonababy.app.api.EmptyBody
import com.yonababy.app.api.ForumCatalogWire
import com.yonababy.app.api.ForumDailyQuestionWire
import com.yonababy.app.api.ForumQuestionListWire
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
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.HTTP
import retrofit2.http.PATCH
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Path
import retrofit2.http.Query

interface ForumApi {
    @GET("/api/v1/forum/categories")
    suspend fun categories(): ForumCatalogWire

    @GET("/api/v1/forum/question-templates")
    suspend fun questionTemplates(@Query("categoryId") categoryId: String?): ForumQuestionListWire

    @GET("/api/v1/forum/question-templates/daily")
    suspend fun dailyQuestion(): ForumDailyQuestionWire

    @GET("/api/v1/forum/topics")
    suspend fun topics(
        @Query("page") page: Int,
        @Query("limit") limit: Int,
        @Query("categoryId") categoryId: String?,
        @Query("q") query: String?,
        @Query("sort") sort: String?,
    ): ForumTopicPageWire

    @GET("/api/v1/forum/topics/{id}")
    suspend fun topic(
        @Path("id") id: String,
        @Query("roots") roots: Boolean?,
        @Query("replyId") replyId: String?,
    ): ForumTopicDetailWire

    @POST("/api/v1/forum/topics")
    suspend fun createTopic(@Body body: ForumTopicBody): ForumTopicWire

    @PATCH("/api/v1/forum/topics/{id}")
    suspend fun updateTopic(@Path("id") id: String, @Body body: ForumTopicEditBody): ForumTopicWire

    @DELETE("/api/v1/forum/topics/{id}")
    suspend fun deleteTopic(@Path("id") id: String): Response<Unit>

    @GET("/api/v1/forum/topics/{id}/replies")
    suspend fun replies(
        @Path("id") id: String,
        @Query("page") page: Int,
        @Query("limit") limit: Int,
        @Query("parentReplyId") parentReplyId: String?,
        @Query("roots") roots: Boolean?,
    ): ForumReplyPageWire

    @POST("/api/v1/forum/topics/{id}/replies")
    suspend fun createReply(@Path("id") id: String, @Body body: ForumReplyBody): ForumReplyWire

    @PATCH("/api/v1/forum/replies/{id}")
    suspend fun updateReply(@Path("id") id: String, @Body body: ForumReplyBody): ForumReplyWire

    @DELETE("/api/v1/forum/replies/{id}")
    suspend fun deleteReply(@Path("id") id: String): Response<Unit>

    @POST("/api/v1/forum/likes")
    suspend fun like(@Body body: ForumTargetBody): ForumLikeWire

    @HTTP(method = "DELETE", path = "/api/v1/forum/likes", hasBody = true)
    suspend fun unlike(@Body body: ForumTargetBody): ForumLikeWire

    @POST("/api/v1/forum/reports")
    suspend fun report(@Body body: ForumReportBody): EmptyBody?

    @POST("/api/v1/forum/topics/{id}/follow")
    suspend fun follow(@Path("id") id: String, @Body body: EmptyBody): ForumFollowWire

    @DELETE("/api/v1/forum/topics/{id}/follow")
    suspend fun unfollow(@Path("id") id: String): ForumFollowWire

    @GET("/api/v1/forum/following")
    suspend fun following(
        @Query("page") page: Int,
        @Query("limit") limit: Int,
        @Query("q") query: String?,
    ): ForumTopicPageWire

    @GET("/api/v1/forum/me/summary")
    suspend fun activitySummary(): com.yonababy.app.api.ForumActivitySummaryWire

    @GET("/api/v1/forum/me/topics")
    suspend fun myTopics(@Query("page") page: Int, @Query("limit") limit: Int): ForumTopicPageWire

    @GET("/api/v1/forum/me/comments")
    suspend fun myComments(@Query("page") page: Int, @Query("limit") limit: Int): ForumReplyPageWire

    @GET("/api/v1/forum/me/replies")
    suspend fun directReplies(@Query("page") page: Int, @Query("limit") limit: Int): ForumReplyPageWire

    @GET("/api/v1/forum/me/following")
    suspend fun myFollowing(@Query("page") page: Int, @Query("limit") limit: Int): ForumTopicPageWire

    @GET("/api/v1/forum/me")
    suspend fun me(@Query("page") page: Int, @Query("limit") limit: Int): ForumSelfWire

    @PUT("/api/v1/forum/me/profile")
    suspend fun saveNickname(@Body body: ForumNicknameBody): ForumSelfWire
}
