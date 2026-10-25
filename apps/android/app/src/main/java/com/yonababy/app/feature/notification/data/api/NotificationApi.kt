package com.yonababy.app.feature.notification.data.api

import com.yonababy.app.api.DeviceBody
import com.yonababy.app.api.DeviceWire
import com.yonababy.app.api.EmptyBody
import com.yonababy.app.api.InboxWire
import com.yonababy.app.api.NotificationBody
import com.yonababy.app.api.NotificationTypesBody
import com.yonababy.app.api.NotificationWire
import com.yonababy.app.api.ReadAllWire
import com.yonababy.app.api.UnreadWire
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.PATCH
import retrofit2.http.POST
import retrofit2.http.Path
import retrofit2.http.Query

interface NotificationApi {
    @GET("/api/v1/notifications/preferences")
    suspend fun notificationPreferences(): NotificationWire

    @PATCH("/api/v1/notifications/preferences")
    suspend fun saveNotificationPreferences(@Body body: NotificationBody): NotificationWire

    @PATCH("/api/v1/notifications/preferences")
    suspend fun saveNotificationTypes(@Body body: NotificationTypesBody): NotificationWire

    @GET("/api/v1/notifications")
    suspend fun notifications(@Query("unread") unread: String?): InboxWire

    @GET("/api/v1/notifications/unread-count")
    suspend fun notificationUnread(): UnreadWire

    @PATCH("/api/v1/notifications/{id}/read")
    suspend fun readNotification(@Path("id") id: String): ReadAllWire?

    @PATCH("/api/v1/notifications/read-all")
    suspend fun readAllNotifications(): ReadAllWire?

    @POST("/api/v1/notifications/devices")
    suspend fun registerDevice(@Body body: DeviceBody): DeviceWire

    @DELETE("/api/v1/notifications/devices/{id}")
    suspend fun removeDevice(@Path("id") id: String): EmptyBody?
}
