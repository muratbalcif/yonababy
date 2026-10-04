package com.yonababy.app

import com.yonababy.app.feature.forum.model.forumBodyError
import com.yonababy.app.feature.forum.model.forumErrorField
import com.yonababy.app.feature.forum.model.forumNicknameError
import com.yonababy.app.feature.forum.model.forumNoteError
import com.yonababy.app.feature.forum.model.ForumTab
import com.yonababy.app.feature.forum.model.forumFollowEmpty
import com.yonababy.app.feature.forum.model.forumFollowHint
import com.yonababy.app.feature.forum.model.forumFollowLabel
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
        assertEquals("Takipten çık", forumFollowLabel(true))
        assertEquals("Henüz takip ettiğin bir konu yok.", forumFollowEmpty)
        assertEquals("İlgini çeken konuları takip ederek son gelişmeleri burada görebilirsin.", forumFollowHint)
        assertFalse(forumShouldLoad(ForumTab.Latest, loadedForQuery = true, guest = false))
        assertTrue(forumShouldLoad(ForumTab.Latest, loadedForQuery = false, guest = false))
        assertFalse(forumShouldLoad(ForumTab.Categories, loadedForQuery = false, guest = false))
        assertFalse(forumShouldLoad(ForumTab.Following, loadedForQuery = false, guest = true))
        assertTrue(forumShouldLoad(ForumTab.Popular, loadedForQuery = false, guest = true))
    }

    @Test
    fun nextPageKeepsExistingRowsAndSkipsDuplicates() {
        val first = listOf("a", "b")
        val next = appendForumPage(first, listOf("b", "c")) { it }
        assertEquals(listOf("a", "b", "c"), next)
    }
}
