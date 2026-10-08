package com.yonababy.app.api

import com.yonababy.app.feature.couple.model.CoupleReminderWrite
import com.yonababy.app.feature.journal.model.JournalWrite
import com.yonababy.app.feature.reminder.model.ReminderWrite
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

interface YonababyService {
    @POST("/api/v1/auth/guest")
    fun guest(@Body body: EmptyBody): Call<AuthWire>

    @POST("/api/v1/auth/login")
    fun login(@Body body: CredentialsBody): Call<AuthWire>

    @POST("/api/v1/auth/register")
    fun register(@Body body: RegisterBody): Call<AuthWire>

    @POST("/api/v1/auth/upgrade-guest")
    fun upgradeGuest(@Header("authorization") authorization: String, @Body body: UpgradeBody): Call<AuthWire>

    @POST("/api/v1/auth/password")
    fun changePassword(@Header("authorization") authorization: String, @Body body: PasswordChangeBody): Call<AuthWire>

    @POST("/api/v1/auth/password-reset/request")
    fun passwordReset(@Body body: EmailBody): Call<MessageWire>

    @POST("/api/v1/auth/refresh")
    fun refresh(@Body body: RefreshBody): Call<AuthWire>

    @POST("/api/v1/auth/logout")
    fun logout(@Body body: RefreshBody): Call<EmptyBody>

    @GET("/api/v1/me")
    fun me(@Header("authorization") authorization: String): Call<UserWire>

    @DELETE("/api/v1/me")
    fun deleteMe(@Header("authorization") authorization: String): Call<DeletionWire>

    @PATCH("/api/v1/users/me")
    fun updateProfile(@Header("authorization") authorization: String, @Body body: ProfileBody): Call<UserWire>

    @POST("/api/v1/account-deletion-requests/me/cancel")
    fun cancelDeletion(@Header("authorization") authorization: String, @Body body: EmptyBody): Call<DeletionWire>

    @GET("/api/v1/pregnancy")
    fun pregnancy(@Header("authorization") authorization: String): Call<PregnancyWire>

    @POST("/api/v1/pregnancy")
    fun savePregnancy(@Header("authorization") authorization: String, @Body body: PregnancyBody): Call<PregnancyWire>

    @PATCH("/api/v1/pregnancy/baby-name")
    fun saveBabyName(@Header("authorization") authorization: String, @Body body: BabyNameBody): Call<PregnancyWire>

    @GET("/api/v1/baby-names/traits")
    fun babyNameTraits(@Header("authorization") authorization: String): Call<BabyTraitListWire>

    @GET("/api/v1/baby-names")
    fun babyNames(
        @Header("authorization") authorization: String,
        @Query("limit") limit: Int,
        @Query("seed") seed: String,
        @Query("gender") gender: String?,
        @Query("traits") traits: String?,
        @Query("cursor") cursor: String?,
    ): Call<BabyNamePageWire>

    @PUT("/api/v1/baby-names/{id}/favorite")
    fun favoriteBabyName(
        @Header("authorization") authorization: String,
        @Path("id") id: String,
        @Body body: FavoriteBody,
    ): Call<BabyNameItemWire>

    @POST("/api/v1/pregnancy/close")
    fun closePregnancy(@Header("authorization") authorization: String, @Body body: EmptyBody): Call<EmptyBody>

    @GET("/api/v1/pregnancy/weeks/{week}")
    fun week(@Header("authorization") authorization: String, @Path("week") week: Int): Call<WeekWire>

    @GET("/api/v1/preferences")
    fun preferences(@Header("authorization") authorization: String): Call<PreferencesWire>

    @PATCH("/api/v1/preferences")
    fun savePreferences(@Header("authorization") authorization: String, @Body body: PreferencesWire): Call<PreferencesWire>

    @GET("/api/v1/daily")
    fun daily(@Header("authorization") authorization: String): Call<DailyPageWire>

    @GET("/api/v1/daily/notification")
    fun dailyNotice(@Header("authorization") authorization: String): Call<DailyPageWire>

    @GET("/api/v1/daily/{id}")
    fun dailyById(@Header("authorization") authorization: String, @Path("id") id: String): Call<DailyItemWire>

    @GET("/api/v1/daily/categories")
    fun dailyCategories(@Header("authorization") authorization: String): Call<CategoriesWire>

    @PATCH("/api/v1/daily/categories")
    fun saveDailyCategories(@Header("authorization") authorization: String, @Body body: CategoriesBody): Call<CategoriesWire>

    @GET("/api/v1/notifications/preferences")
    fun notificationPreferences(@Header("authorization") authorization: String): Call<NotificationWire>

    @PATCH("/api/v1/notifications/preferences")
    fun saveNotificationPreferences(@Header("authorization") authorization: String, @Body body: NotificationBody): Call<NotificationWire>

    @PATCH("/api/v1/notifications/preferences")
    fun saveNotificationTypes(@Header("authorization") authorization: String, @Body body: NotificationTypesBody): Call<NotificationWire>

    @GET("/api/v1/notifications")
    fun notifications(@Header("authorization") authorization: String, @Query("unread") unread: String?): Call<InboxWire>

    @GET("/api/v1/notifications/unread-count")
    fun notificationUnread(@Header("authorization") authorization: String): Call<UnreadWire>

    @PATCH("/api/v1/notifications/{id}/read")
    fun readNotification(@Header("authorization") authorization: String, @Path("id") id: String): Call<ReadAllWire>

    @PATCH("/api/v1/notifications/read-all")
    fun readAllNotifications(@Header("authorization") authorization: String): Call<ReadAllWire>

    @POST("/api/v1/notifications/devices")
    fun registerDevice(@Header("authorization") authorization: String, @Body body: DeviceBody): Call<DeviceWire>

    @DELETE("/api/v1/notifications/devices/{id}")
    fun removeDevice(@Header("authorization") authorization: String, @Path("id") id: String): Call<EmptyBody>

    @GET("/api/v1/journal")
    fun journal(
        @Header("authorization") authorization: String,
        @Query("page") page: Int,
        @Query("limit") limit: Int,
    ): Call<JournalPageWire>

    @POST("/api/v1/journal")
    fun createJournal(@Header("authorization") authorization: String, @Body body: JournalWrite): Call<JournalEntryWire>

    @PATCH("/api/v1/journal/{id}")
    fun updateJournal(
        @Header("authorization") authorization: String,
        @Path("id") id: String,
        @Body body: JournalWrite,
    ): Call<JournalEntryWire>

    @DELETE("/api/v1/journal/{id}")
    fun deleteJournal(@Header("authorization") authorization: String, @Path("id") id: String): Call<EmptyBody>

    @GET("/api/v1/reminders")
    fun reminders(@Header("authorization") authorization: String): Call<ReminderListWire>

    @POST("/api/v1/reminders")
    fun createReminder(@Header("authorization") authorization: String, @Body body: ReminderWrite): Call<ReminderWire>

    @PATCH("/api/v1/reminders/{id}")
    fun updateReminder(
        @Header("authorization") authorization: String,
        @Path("id") id: String,
        @Body body: ReminderWrite,
    ): Call<ReminderWire>

    @DELETE("/api/v1/reminders/{id}")
    fun deleteReminder(@Header("authorization") authorization: String, @Path("id") id: String): Call<EmptyBody>

    @GET("/api/v1/couple-sharing")
    fun coupleStatus(@Header("authorization") authorization: String): Call<CoupleStatusWire>

    @POST("/api/v1/couple-sharing/invitations")
    fun coupleInvite(@Header("authorization") authorization: String, @Body body: CoupleInviteBody): Call<CoupleInviteWire>

    @POST("/api/v1/couple-sharing/invitations/preview")
    fun couplePreview(@Header("authorization") authorization: String, @Body body: CoupleTokenBody): Call<CouplePreviewWire>

    @POST("/api/v1/couple-sharing/invitations/{id}/accept")
    fun coupleAccept(
        @Header("authorization") authorization: String,
        @Path("id") id: String,
        @Body body: CoupleAcceptBody,
    ): Call<EmptyBody>

    @POST("/api/v1/couple-sharing/invitations/{id}/decline")
    fun coupleDecline(
        @Header("authorization") authorization: String,
        @Path("id") id: String,
        @Body body: CoupleTokenBody,
    ): Call<EmptyBody>

    @POST("/api/v1/couple-sharing/invitations/{id}/revoke")
    fun coupleRevoke(
        @Header("authorization") authorization: String,
        @Path("id") id: String,
        @Body body: EmptyBody,
    ): Call<EmptyBody>

    @POST("/api/v1/couple-sharing/end")
    fun coupleEnd(@Header("authorization") authorization: String, @Body body: EmptyBody): Call<EmptyBody>

    @POST("/api/v1/couple-sharing/leave")
    fun coupleLeave(@Header("authorization") authorization: String, @Body body: EmptyBody): Call<EmptyBody>

    @GET("/api/v1/couple-sharing/space")
    fun coupleSpace(@Header("authorization") authorization: String): Call<CoupleSpaceWire>

    @POST("/api/v1/couple-sharing/memories")
    fun coupleMemory(@Header("authorization") authorization: String, @Body body: CoupleMemoryBody): Call<EmptyBody>

    @DELETE("/api/v1/couple-sharing/memories/{id}")
    fun coupleDeleteMemory(@Header("authorization") authorization: String, @Path("id") id: String): Call<EmptyBody>

    @POST("/api/v1/couple-sharing/reminders")
    fun coupleReminder(@Header("authorization") authorization: String, @Body body: CoupleReminderWrite): Call<EmptyBody>

    @GET("/api/v1/forum/categories")
    fun forumCategories(@Header("authorization") authorization: String): Call<ForumCatalogWire>

    @GET("/api/v1/forum/topics")
    fun forumTopics(
        @Header("authorization") authorization: String,
        @Query("page") page: Int,
        @Query("limit") limit: Int,
        @Query("categoryId") categoryId: String?,
        @Query("q") query: String?,
        @Query("sort") sort: String?,
    ): Call<ForumTopicPageWire>

    @GET("/api/v1/forum/topics/{id}")
    fun forumTopic(@Header("authorization") authorization: String, @Path("id") id: String): Call<ForumTopicDetailWire>

    @POST("/api/v1/forum/topics")
    fun createForumTopic(@Header("authorization") authorization: String, @Body body: ForumTopicBody): Call<ForumTopicWire>

    @PATCH("/api/v1/forum/topics/{id}")
    fun updateForumTopic(
        @Header("authorization") authorization: String,
        @Path("id") id: String,
        @Body body: ForumTopicEditBody,
    ): Call<ForumTopicWire>

    @DELETE("/api/v1/forum/topics/{id}")
    fun deleteForumTopic(@Header("authorization") authorization: String, @Path("id") id: String): Call<EmptyBody>

    @GET("/api/v1/forum/topics/{id}/replies")
    fun forumReplies(
        @Header("authorization") authorization: String,
        @Path("id") id: String,
        @Query("page") page: Int,
        @Query("limit") limit: Int,
    ): Call<ForumReplyPageWire>

    @POST("/api/v1/forum/topics/{id}/replies")
    fun createForumReply(
        @Header("authorization") authorization: String,
        @Path("id") id: String,
        @Body body: ForumReplyBody,
    ): Call<ForumReplyWire>

    @PATCH("/api/v1/forum/replies/{id}")
    fun updateForumReply(
        @Header("authorization") authorization: String,
        @Path("id") id: String,
        @Body body: ForumReplyBody,
    ): Call<ForumReplyWire>

    @DELETE("/api/v1/forum/replies/{id}")
    fun deleteForumReply(@Header("authorization") authorization: String, @Path("id") id: String): Call<EmptyBody>

    @POST("/api/v1/forum/likes")
    fun likeForum(@Header("authorization") authorization: String, @Body body: ForumTargetBody): Call<ForumLikeWire>

    @HTTP(method = "DELETE", path = "/api/v1/forum/likes", hasBody = true)
    fun unlikeForum(@Header("authorization") authorization: String, @Body body: ForumTargetBody): Call<ForumLikeWire>

    @POST("/api/v1/forum/reports")
    fun reportForum(@Header("authorization") authorization: String, @Body body: ForumReportBody): Call<EmptyBody>

    @POST("/api/v1/forum/topics/{id}/follow")
    fun followForumTopic(
        @Header("authorization") authorization: String,
        @Path("id") id: String,
        @Body body: EmptyBody,
    ): Call<ForumFollowWire>

    @DELETE("/api/v1/forum/topics/{id}/follow")
    fun unfollowForumTopic(@Header("authorization") authorization: String, @Path("id") id: String): Call<ForumFollowWire>

    @GET("/api/v1/forum/following")
    fun forumFollowing(
        @Header("authorization") authorization: String,
        @Query("page") page: Int,
        @Query("limit") limit: Int,
        @Query("q") query: String?,
    ): Call<ForumTopicPageWire>

    @GET("/api/v1/forum/me")
    fun forumMe(
        @Header("authorization") authorization: String,
        @Query("page") page: Int,
        @Query("limit") limit: Int,
    ): Call<ForumSelfWire>

    @PUT("/api/v1/forum/me/profile")
    fun saveForumNickname(@Header("authorization") authorization: String, @Body body: ForumNicknameBody): Call<ForumSelfWire>

    @GET("/api/v1/content/{id}")
    fun spiritContent(@Header("authorization") authorization: String, @Path("id") id: String): Call<SpiritItemWire>

    @GET("/api/v1/content")
    fun spiritCatalog(@Header("authorization") authorization: String): Call<SpiritCatalogWire>

    @GET("/api/v1/content/journey")
    fun spiritJourney(@Header("authorization") authorization: String): Call<SpiritJourneyWire>

    @GET("/api/v1/content/journey/refresh")
    fun refreshSpiritJourney(
        @Header("authorization") authorization: String,
        @Query("role") role: String,
        @Query("exclude") exclude: String,
    ): Call<SpiritRefreshWire>

    @GET("/api/v1/content/birth-preparation")
    fun birthPreparation(@Header("authorization") authorization: String): Call<SpiritJourneyWire>

    @GET("/api/v1/content/themes")
    fun spiritThemes(@Header("authorization") authorization: String): Call<SpiritThemesWire>

    @GET("/api/v1/content/favorites")
    fun spiritFavorites(@Header("authorization") authorization: String): Call<SpiritListWire>

    @GET("/api/v1/content/history")
    fun spiritHistory(@Header("authorization") authorization: String): Call<SpiritListWire>

    @POST("/api/v1/content/{id}/favorite")
    fun addSpiritFavorite(
        @Header("authorization") authorization: String,
        @Path("id") id: String,
        @Body body: EmptyBody,
    ): Call<EmptyBody>

    @DELETE("/api/v1/content/{id}/favorite")
    fun removeSpiritFavorite(@Header("authorization") authorization: String, @Path("id") id: String): Call<EmptyBody>
}
