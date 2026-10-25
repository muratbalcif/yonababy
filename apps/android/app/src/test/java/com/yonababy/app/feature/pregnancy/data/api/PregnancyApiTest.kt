package com.yonababy.app.feature.pregnancy.data.api

import com.yonababy.app.api.ApiException
import com.yonababy.app.api.YonababyApi
import com.yonababy.app.api.apiGson
import com.yonababy.app.feature.auth.data.api.AuthApi
import com.yonababy.app.feature.babyname.data.api.BabyNameApi
import com.yonababy.app.feature.couple.data.api.CoupleApi
import com.yonababy.app.feature.daily.data.api.DailyApi
import com.yonababy.app.feature.forum.data.remote.ForumApi
import com.yonababy.app.feature.journal.data.api.JournalApi
import com.yonababy.app.feature.notification.data.api.NotificationApi
import com.yonababy.app.feature.reminder.data.api.ReminderApi
import com.yonababy.app.feature.spirit.data.api.SpiritApi
import kotlinx.coroutines.runBlocking
import okhttp3.OkHttpClient
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory

class PregnancyApiTest {
    @Test
    fun missingPregnancyIsAnEmptyResult() = runBlocking {
        val server = MockWebServer()
        server.start()
        val api = api(server)
        server.enqueue(MockResponse().setResponseCode(204))
        assertNull(api.pregnancy())
        assertEquals("/api/v1/pregnancy", server.takeRequest().path)
        server.shutdown()
    }

    @Test
    fun recordedPregnancyKeepsTheServerWeek() = runBlocking {
        val server = MockWebServer()
        server.start()
        val api = api(server)
        server.enqueue(
            MockResponse().setResponseCode(200).setBody(
                """{"startDate":"2026-01-01","dueDate":"2026-10-08","week":12}""",
            ),
        )
        assertEquals(12, api.pregnancy()?.week)
        server.shutdown()
    }

    @Test
    fun pregnancyErrorStaysAnApiException() = runBlocking {
        val server = MockWebServer()
        server.start()
        val api = api(server)
        server.enqueue(MockResponse().setResponseCode(401).setBody("""{"message":"Oturum yenilenemedi."}"""))
        val error = runCatching { api.pregnancy() }.exceptionOrNull()
        assertTrue(error is ApiException)
        assertEquals(401, (error as ApiException).status)
        server.shutdown()
    }

    private fun api(server: MockWebServer): YonababyApi {
        val retrofit = Retrofit.Builder()
            .baseUrl(server.url("/"))
            .client(OkHttpClient())
            .addConverterFactory(GsonConverterFactory.create(apiGson))
            .build()
        return YonababyApi(
            retrofit.create(AuthApi::class.java),
            retrofit.create(PregnancyApi::class.java),
            retrofit.create(DailyApi::class.java),
            retrofit.create(NotificationApi::class.java),
            retrofit.create(JournalApi::class.java),
            retrofit.create(ReminderApi::class.java),
            retrofit.create(CoupleApi::class.java),
            retrofit.create(BabyNameApi::class.java),
            retrofit.create(SpiritApi::class.java),
            retrofit.create(ForumApi::class.java),
        )
    }
}
