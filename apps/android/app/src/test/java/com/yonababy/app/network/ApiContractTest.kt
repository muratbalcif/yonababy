package com.yonababy.app.network

import com.yonababy.app.feature.auth.data.api.AuthApi
import com.yonababy.app.feature.birth.data.StoryBookApi
import com.yonababy.app.feature.babyname.data.api.BabyNameApi
import com.yonababy.app.feature.couple.data.api.CoupleApi
import com.yonababy.app.feature.daily.data.api.DailyApi
import com.yonababy.app.feature.forum.data.remote.ForumApi
import com.yonababy.app.feature.guide.data.api.GuideApi
import com.yonababy.app.feature.hospitalbag.data.api.HospitalBagApi
import com.yonababy.app.feature.prenatal.data.api.PrenatalApi
import com.yonababy.app.feature.journal.data.api.JournalApi
import com.yonababy.app.feature.notification.data.api.NotificationApi
import com.yonababy.app.feature.pregnancy.data.api.PregnancyApi
import com.yonababy.app.feature.reminder.data.api.ReminderApi
import com.yonababy.app.feature.spirit.data.api.SpiritApi
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import retrofit2.http.HTTP
import java.lang.reflect.Method

class ApiContractTest {
    @Test
    fun featureApisKeepMethodsPathsAndDropManualAuthorization() {
        val actual = apis.flatMap { contracts(it) }.sorted()
        assertEquals(expected.sorted(), actual)
        apis.forEach { type ->
            type.declaredMethods.forEach { method ->
                method.parameterAnnotations.flatten().forEach { annotation ->
                    val header = annotation as? retrofit2.http.Header ?: return@forEach
                    assertFalse(header.value.equals("authorization", ignoreCase = true))
                }
            }
        }
    }

    @Test
    fun publicAuthRoutesStayAnonymous() {
        assertTrue(isAnonymousPath("/api/v1/auth/guest"))
        assertTrue(isAnonymousPath("/api/v1/auth/login"))
        assertTrue(isAnonymousPath("/api/v1/auth/register"))
        assertTrue(isAnonymousPath("/api/v1/auth/firebase"))
        assertTrue(isAnonymousPath("/api/v1/auth/password-reset/request"))
        assertTrue(isAnonymousPath("/api/v1/auth/refresh"))
        assertTrue(isAnonymousPath("/api/v1/auth/logout"))
        assertFalse(isAnonymousPath("/api/v1/auth/password"))
        assertFalse(isAnonymousPath("/api/v1/me"))
        assertFalse(isAnonymousPath("/api/v1/forum/topics"))
    }

    private fun contracts(type: Class<*>): List<String> = type.declaredMethods.mapNotNull { method ->
        val verb = runCatching { httpMethod(method) }.getOrNull() ?: return@mapNotNull null
        val path = runCatching { httpPath(method) }.getOrNull() ?: return@mapNotNull null
        "$verb $path"
    }

    private fun httpMethod(method: Method): String {
        method.getAnnotation(HTTP::class.java)?.let { return it.method }
        return method.annotations.firstNotNullOf { annotation ->
            when (annotation) {
                is retrofit2.http.GET -> "GET"
                is retrofit2.http.POST -> "POST"
                is retrofit2.http.PUT -> "PUT"
                is retrofit2.http.PATCH -> "PATCH"
                is retrofit2.http.DELETE -> "DELETE"
                else -> null
            }
        }
    }

    private fun httpPath(method: Method): String {
        method.getAnnotation(HTTP::class.java)?.let { return it.path }
        return method.annotations.firstNotNullOf { annotation ->
            when (annotation) {
                is retrofit2.http.GET -> annotation.value
                is retrofit2.http.POST -> annotation.value
                is retrofit2.http.PUT -> annotation.value
                is retrofit2.http.PATCH -> annotation.value
                is retrofit2.http.DELETE -> annotation.value
                else -> null
            }
        }
    }

    private val apis = listOf(
        AuthApi::class.java,
        PregnancyApi::class.java,
        DailyApi::class.java,
        NotificationApi::class.java,
        JournalApi::class.java,
        ReminderApi::class.java,
        CoupleApi::class.java,
        BabyNameApi::class.java,
        SpiritApi::class.java,
        ForumApi::class.java,
        HospitalBagApi::class.java,
        GuideApi::class.java,
        PrenatalApi::class.java,
        StoryBookApi::class.java,
    )
}

private val expected = listOf(
    "POST /api/v1/auth/guest",
    "POST /api/v1/auth/login",
    "POST /api/v1/auth/register",
    "POST /api/v1/auth/firebase",
    "POST /api/v1/auth/link-firebase",
    "POST /api/v1/auth/upgrade-guest",
    "POST /api/v1/auth/upgrade-guest",
    "POST /api/v1/auth/password",
    "POST /api/v1/auth/password-reset/request",
    "POST /api/v1/auth/refresh",
    "POST /api/v1/auth/logout",
    "GET /api/v1/me",
    "DELETE /api/v1/me",
    "PATCH /api/v1/users/me",
    "POST /api/v1/account-deletion-requests/me/cancel",
    "GET /api/v1/pregnancy",
    "POST /api/v1/pregnancy",
    "PATCH /api/v1/pregnancy/baby-name",
    "POST /api/v1/pregnancy/close",
    "POST /api/v1/pregnancy/birth",
    "PATCH /api/v1/pregnancy/birth",
    "POST /api/v1/pregnancy/birth/undo",
    "GET /api/v1/story-book/purchase",
    "POST /api/v1/story-book/purchase/verify",
    "POST /api/v1/story-book/purchase/restore",
    "GET /api/v1/story-book/pdf",
    "GET /api/v1/pregnancy/weeks/{week}",
    "GET /api/v1/preferences",
    "PATCH /api/v1/preferences",
    "GET /api/v1/daily",
    "GET /api/v1/daily/notification",
    "GET /api/v1/daily/{id}",
    "GET /api/v1/daily/categories",
    "PATCH /api/v1/daily/categories",
    "GET /api/v1/notifications/preferences",
    "PATCH /api/v1/notifications/preferences",
    "PATCH /api/v1/notifications/preferences",
    "GET /api/v1/notifications",
    "GET /api/v1/notifications/unread-count",
    "PATCH /api/v1/notifications/{id}/read",
    "PATCH /api/v1/notifications/read-all",
    "POST /api/v1/notifications/devices",
    "DELETE /api/v1/notifications/devices/{id}",
    "GET /api/v1/journal",
    "POST /api/v1/journal",
    "PATCH /api/v1/journal/{id}",
    "DELETE /api/v1/journal/{id}",
    "GET /api/v1/journal/photo-allowance",
    "POST /api/v1/journal/photo-rewards/challenges",
    "POST /api/v1/journal/{id}/media",
    "GET /api/v1/journal/{id}/media",
    "GET /api/v1/journal/{id}/media/{mediaId}/content",
    "GET /api/v1/reminders",
    "POST /api/v1/reminders",
    "PATCH /api/v1/reminders/{id}",
    "DELETE /api/v1/reminders/{id}",
    "GET /api/v1/couple-sharing",
    "POST /api/v1/couple-sharing/invitations",
    "POST /api/v1/couple-sharing/invitations/preview",
    "POST /api/v1/couple-sharing/invitations/{id}/accept",
    "POST /api/v1/couple-sharing/invitations/{id}/decline",
    "POST /api/v1/couple-sharing/invitations/{id}/revoke",
    "POST /api/v1/couple-sharing/end",
    "POST /api/v1/couple-sharing/leave",
    "GET /api/v1/couple-sharing/space",
    "POST /api/v1/couple-sharing/memories",
    "DELETE /api/v1/couple-sharing/memories/{id}",
    "POST /api/v1/couple-sharing/reminders",
    "GET /api/v1/baby-names/traits",
    "GET /api/v1/baby-names",
    "PUT /api/v1/baby-names/{id}/favorite",
    "GET /api/v1/content/{id}",
    "GET /api/v1/content",
    "GET /api/v1/content/journey",
    "GET /api/v1/content/journey/refresh",
    "GET /api/v1/content/birth-preparation",
    "GET /api/v1/content/themes",
    "GET /api/v1/content/favorites",
    "GET /api/v1/content/history",
    "POST /api/v1/content/{id}/favorite",
    "DELETE /api/v1/content/{id}/favorite",
    "GET /api/v1/forum/categories",
    "GET /api/v1/forum/topics",
    "GET /api/v1/forum/topics/{id}",
    "POST /api/v1/forum/topics",
    "PATCH /api/v1/forum/topics/{id}",
    "DELETE /api/v1/forum/topics/{id}",
    "GET /api/v1/forum/topics/{id}/replies",
    "POST /api/v1/forum/topics/{id}/replies",
    "PATCH /api/v1/forum/replies/{id}",
    "DELETE /api/v1/forum/replies/{id}",
    "POST /api/v1/forum/likes",
    "DELETE /api/v1/forum/likes",
    "POST /api/v1/forum/reports",
    "POST /api/v1/forum/topics/{id}/follow",
    "DELETE /api/v1/forum/topics/{id}/follow",
    "GET /api/v1/forum/following",
    "GET /api/v1/forum/me/summary",
    "GET /api/v1/forum/me/topics",
    "GET /api/v1/forum/me/comments",
    "GET /api/v1/forum/me/replies",
    "GET /api/v1/forum/me/following",
    "GET /api/v1/forum/me",
    "PUT /api/v1/forum/me/profile",
    "GET /api/v1/hospital-bag",
    "GET /api/v1/hospital-bag/guides",
    "GET /api/v1/hospital-bag/lists",
    "GET /api/v1/hospital-bag/lists/{code}",
    "POST /api/v1/hospital-bag/items",
    "POST /api/v1/hospital-bag/lists/{code}",
    "PATCH /api/v1/hospital-bag/items/{id}",
    "DELETE /api/v1/hospital-bag/items/{id}",
    "POST /api/v1/hospital-bag/reset",
    "GET /api/v1/prenatal-tests",
    "POST /api/v1/prenatal-tests/items",
    "PATCH /api/v1/prenatal-tests/items/{id}",
    "DELETE /api/v1/prenatal-tests/items/{id}",
    "POST /api/v1/prenatal-tests/items/{id}/attachments",
    "GET /api/v1/pregnancy-guide/categories",
    "GET /api/v1/pregnancy-guide",
    "GET /api/v1/pregnancy-guide/suggested",
    "GET /api/v1/pregnancy-guide/{slug}",
    "POST /api/v1/pregnancy-guide/{slug}/save",
    "DELETE /api/v1/pregnancy-guide/{slug}/save",
)
