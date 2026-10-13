package com.yonababy.app.feature.forum

import com.yonababy.app.feature.forum.model.ForumPrompt
import com.yonababy.app.feature.forum.model.ForumPromptBoard
import com.yonababy.app.feature.forum.model.forumPromptsNeedFetch
import com.yonababy.app.feature.forum.model.forumPromptsOffline
import com.yonababy.app.feature.forum.model.istanbulForumDay
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Instant

class ForumPromptPolicyTest {
    private val prompt = ForumPrompt("q1", "cat", "Belirtiler", "Soru", null, 1)

    @Test
    fun sameIstanbulDaySkipsAnotherFetch() {
        assertFalse(forumPromptsNeedFetch("2026-10-13", "2026-10-13"))
        assertTrue(forumPromptsNeedFetch("2026-10-12", "2026-10-13"))
        assertTrue(forumPromptsNeedFetch(null, "2026-10-13"))
    }

    @Test
    fun staleDailyQuestionIsHiddenOffline() {
        val cached = ForumPromptBoard("2026-10-12", prompt, listOf(prompt))
        val shown = forumPromptsOffline(cached, "2026-10-13")
        assertNull(shown?.daily)
        assertEquals(listOf(prompt), shown?.items)
        assertEquals(cached, forumPromptsOffline(cached, "2026-10-12"))
    }

    @Test
    fun istanbulDayDoesNotShiftAtUtcMidnight() {
        assertEquals("2026-10-13", istanbulForumDay(Instant.parse("2026-10-13T20:30:00Z")))
        assertEquals("2026-10-14", istanbulForumDay(Instant.parse("2026-10-13T21:30:00Z")))
    }
}
