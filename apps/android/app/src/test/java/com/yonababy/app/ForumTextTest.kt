package com.yonababy.app

import com.yonababy.app.feature.forum.model.ForumCategory
import com.yonababy.app.feature.forum.model.forumBodyError
import com.yonababy.app.feature.forum.model.matchingForumCategories
import com.yonababy.app.feature.forum.model.forumErrorField
import com.yonababy.app.feature.forum.model.forumNicknameError
import com.yonababy.app.feature.forum.model.forumNoteError
import com.yonababy.app.feature.forum.state.ForumTab
import com.yonababy.app.feature.forum.model.forumAgo
import com.yonababy.app.feature.forum.model.CommunityArt
import com.yonababy.app.feature.forum.model.communityArt
import com.yonababy.app.feature.forum.model.forumAgoShort
import com.yonababy.app.feature.forum.model.forumFollowEmpty
import com.yonababy.app.feature.forum.model.forumFollowHint
import com.yonababy.app.feature.forum.model.forumFollowLabel
import com.yonababy.app.feature.forum.model.forumLatestEmpty
import com.yonababy.app.feature.forum.model.forumPopularEmpty
import com.yonababy.app.feature.forum.model.forumPublicError
import com.yonababy.app.feature.forum.model.forumPreview
import com.yonababy.app.feature.forum.model.forumShouldLoad
import com.yonababy.app.feature.forum.model.forumReasonLabel
import com.yonababy.app.feature.forum.model.forumTitleError
import com.yonababy.app.feature.forum.model.ownsForumPost
import com.yonababy.app.feature.forum.model.appendForumPage
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Instant

class ForumTextTest {
    @Test
    fun titleAndBodyStayWithinTheApiLimits() {
        assertEquals("Başlık gerekli.", forumTitleError("  "))
        assertEquals("Başlık en fazla 120 karakter olabilir.", forumTitleError("a".repeat(121)))
        assertNull(forumTitleError("Hafta notu"))
        assertEquals("Metin boş bırakılamaz.", forumBodyError(" "))
        assertEquals("Metin en fazla 4000 karakter olabilir.", forumBodyError("a".repeat(4001)))
        assertNull(forumBodyError("Kısa not"))
    }

    @Test
    fun categorySearchUsesNameAndDescription() {
        val rows = listOf(
            ForumCategory("1", "Gebelik", "Haftalar", 1),
            ForumCategory("2", "Beslenme", null, 0),
        )
        assertEquals(listOf("1"), matchingForumCategories(rows, "geb").map { it.id })
        assertEquals(listOf("1"), matchingForumCategories(rows, "hafta").map { it.id })
        assertTrue(matchingForumCategories(rows, "yok").isEmpty())
        assertEquals(2, matchingForumCategories(rows, "  ").size)
    }

    @Test
    fun nicknameUsesLettersAndDigitsOnly() {
        assertNull(forumNicknameError("Ayşe12"))
        assertEquals(
            "Rumuz 3 ile 24 karakter olmalı ve harf ile rakamdan oluşmalıdır.",
            forumNicknameError("ab"),
        )
        assertFalse(forumNicknameError("1ayse") == null)
        assertFalse(forumNicknameError("ay se") == null)
        assertTrue(forumNoteError("n".repeat(281)) != null)
        assertNull(forumNoteError(""))
    }

    @Test
    fun previewAndOwnershipDoNotUseTheDisplayName() {
        assertNull(forumPreview("  "))
        assertEquals("Kısa", forumPreview("Kısa"))
        assertTrue(forumPreview("a".repeat(180))!!.endsWith("…"))
        assertTrue(ownsForumPost("topic-1", setOf("topic-1")))
        assertFalse(ownsForumPost("topic-1", setOf("topic-2")))
        assertFalse(ownsForumPost("topic-1", emptySet()))
        assertEquals("Kişisel bilgi", forumReasonLabel("personal"))
        assertEquals("title", forumErrorField("Başlık gerekli."))
        assertEquals("nickname", forumErrorField("Bu rumuz kullanılıyor."))
    }

    @Test
    fun followLabelAndTabFetchStayOnTheServerContract() {
        assertEquals("Takip et", forumFollowLabel(false))
        assertEquals("Takibi bırak", forumFollowLabel(true))
        assertEquals("Henüz takip ettiğin bir konu yok.", forumFollowEmpty)
        assertEquals("Henüz bir konu yok.", forumLatestEmpty)
        assertEquals("Şu anda popüler bir konu bulunmuyor.", forumPopularEmpty)
        assertEquals("Bir sorun oluştu.", forumPublicError(500, "stack trace"))
        assertEquals("Başlık gerekli.", forumPublicError(400, "Başlık gerekli."))
        assertEquals("Bağlantı kurulamadı.", forumPublicError(null, null))
        val now = Instant.parse("2026-10-06T12:00:00Z")
        assertEquals("2 saat önce", forumAgo("2026-10-06T10:00:00Z", now))
        assertEquals("Az önce", forumAgo("2026-10-06T11:59:30Z", now))
        assertEquals("39 dk", forumAgoShort("2026-10-06T11:21:00Z", now))
        assertEquals("2 sa", forumAgoShort("2026-10-06T10:00:00Z", now))
        assertEquals("Şimdi", forumAgoShort("2026-10-06T11:59:30Z", now))
        val zone = java.time.ZoneId.systemDefault()
        val afternoon = java.time.ZonedDateTime.of(2026, 10, 6, 15, 0, 0, 0, zone).toInstant()
        val yesterday = java.time.ZonedDateTime.of(2026, 10, 5, 11, 0, 0, 0, zone).toInstant()
        assertEquals("Dün", forumAgoShort(yesterday.toString(), afternoon))
        assertEquals("İlgini çeken konuları takip ederek son gelişmeleri burada görebilirsin.", forumFollowHint)
        assertFalse(forumShouldLoad(ForumTab.Latest, loadedForQuery = true, guest = false))
        assertTrue(forumShouldLoad(ForumTab.Latest, loadedForQuery = false, guest = false))
        assertFalse(forumShouldLoad(ForumTab.Categories, loadedForQuery = false, guest = false))
        assertFalse(forumShouldLoad(ForumTab.Following, loadedForQuery = false, guest = true))
        assertTrue(forumShouldLoad(ForumTab.Popular, loadedForQuery = false, guest = true))
    }

    @Test
    fun categoryArtFollowsTheNameAndLeavesUnknownCategoriesOnTheDefault() {
        assertEquals(CommunityArt.Weeks, communityArt("Gebelik Haftaları"))
        assertEquals(CommunityArt.Symptoms, communityArt("Belirtiler"))
        assertEquals(CommunityArt.Symptoms, communityArt("Uyku ve yorgunluk"))
        assertEquals(CommunityArt.Nutrition, communityArt("Beslenme ve Günlük Yaşam"))
        assertEquals(CommunityArt.Birth, communityArt("Doğum Hazırlığı"))
        assertEquals(CommunityArt.Baby, communityArt("Bebek Bakımı"))
        assertEquals(CommunityArt.Spirit, communityArt("Manevi Paylaşımlar"))
        assertEquals(CommunityArt.Chat, communityArt("Genel Sohbet"))
        assertEquals(CommunityArt.Chat, communityArt("Kontrol randevuları"))
    }

    @Test
    fun nextPageKeepsExistingRowsAndSkipsDuplicates() {
        val first = listOf("a", "b")
        val next = appendForumPage(first, listOf("b", "c")) { it }
        assertEquals(listOf("a", "b", "c"), next)
    }
}
