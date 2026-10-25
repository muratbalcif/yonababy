package com.yonababy.app

import com.yonababy.app.api.ForumRefWire
import com.yonababy.app.api.ForumTopicWire
import com.yonababy.app.api.toTopic
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ForumEditorialMappingTest {
    @Test
    fun editorialNicknameStaysVisibleAndOlderPayloadStaysAMember() {
        val editorial = ForumTopicWire(
            id = "t2",
            title = "Işık",
            author = ForumRefWire(nickname = "Yonababy Editör", editorial = true),
            replyCount = 2,
        ).toTopic()
        assertEquals("Yonababy Editör", editorial.nickname)
        assertEquals("Işık", editorial.title)
        assertTrue(editorial.editorial)

        val member = ForumTopicWire(
            id = "t1",
            title = "Soru",
            author = ForumRefWire(nickname = "Üye"),
        ).toTopic()
        assertFalse(member.editorial)
    }
}
