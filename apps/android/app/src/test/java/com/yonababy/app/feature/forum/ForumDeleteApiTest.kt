package com.yonababy.app.feature.forum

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
import com.yonababy.app.feature.spirit.data.api.SpiritApi
import com.yonababy.app.feature.pregnancy.data.api.PregnancyApi
import com.yonababy.app.feature.reminder.data.api.ReminderApi
import kotlinx.coroutines.runBlocking
import okhttp3.OkHttpClient
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory

class ForumDeleteApiTest {
    @Test
    fun emptyDeletesStaySuccessful() = runBlocking {
        val server = MockWebServer()
        server.start()
        val api = api(server)
        server.enqueue(MockResponse().setResponseCode(204))
        api.deleteForumTopic("topic-1")
        assertEquals("DELETE", server.takeRequest().method)
        server.enqueue(MockResponse().setResponseCode(204).setBody(""))
        api.deleteForumReply("reply-1")
        assertEquals("DELETE", server.takeRequest().method)
        server.shutdown()
    }

    @Test
    fun deleteErrorStaysAnApiException() = runBlocking {
        val server = MockWebServer()
        server.start()
        val api = api(server)
        server.enqueue(MockResponse().setResponseCode(403).setBody("""{"message":"Bu konu sana ait değil."}"""))
        val error = runCatching { api.deleteForumTopic("topic-1") }.exceptionOrNull()
        assertTrue(error is ApiException)
        assertEquals(403, (error as ApiException).status)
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
