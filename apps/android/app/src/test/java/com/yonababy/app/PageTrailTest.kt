package com.yonababy.app

import com.yonababy.app.navigation.PageTrail
import com.yonababy.app.navigation.routeMemoryKey
import com.yonababy.app.ui.Route
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class PageTrailTest {
    @Test
    fun openingAPageKeepsThePreviousOneUnderIt() {
        val trail = PageTrail()
            .open("categories")
            .open("theme:huzur")
            .open("item:94")
        assertEquals("item:94", trail.page)
        assertEquals("hub|categories|theme:huzur", trail.behind)
    }

    @Test
    fun backReturnsToThePageThatOpenedTheNextOne() {
        val opened = PageTrail().open("reading").open("place:dua")
        val back = opened.pop()
        assertEquals("reading", back?.page)
        assertEquals("hub", back?.behind)
        assertEquals(PageTrail(), back?.pop())
        assertNull(PageTrail().pop())
    }

    @Test
    fun theSamePageDoesNotStackAgain() {
        val trail = PageTrail(page = "hub").open("hub").open("")
        assertEquals(PageTrail(), trail)
    }

    @Test
    fun aFreshEntryReplacesTheStack() {
        val trail = PageTrail().open("daily").replace("hub")
        assertEquals(PageTrail(), trail)
    }

    @Test
    fun eachRouteKeepsItsOwnScrollKey() {
        assertEquals("Home", routeMemoryKey(Route.Home))
        assertEquals("Journal", routeMemoryKey(Route.Journal))
        assertEquals("week:8", routeMemoryKey(Route.Week(8)))
        assertEquals("week:9", routeMemoryKey(Route.Week(9)))
    }
}
