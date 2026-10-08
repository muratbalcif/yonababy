package com.yonababy.app.feature.reminder.data.api

import com.yonababy.app.api.EmptyBody
import com.yonababy.app.api.ReminderListWire
import com.yonababy.app.api.ReminderWire
import com.yonababy.app.feature.reminder.model.ReminderWrite
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.PATCH
import retrofit2.http.POST
import retrofit2.http.Path

interface ReminderApi {
    @GET("/api/v1/reminders")
    suspend fun reminders(): ReminderListWire

    @POST("/api/v1/reminders")
    suspend fun createReminder(@Body body: ReminderWrite): ReminderWire

    @PATCH("/api/v1/reminders/{id}")
    suspend fun updateReminder(@Path("id") id: String, @Body body: ReminderWrite): ReminderWire

    @DELETE("/api/v1/reminders/{id}")
    suspend fun deleteReminder(@Path("id") id: String): EmptyBody?
}
