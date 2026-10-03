package com.yonababy.app

import com.yonababy.app.ui.MainTab
import com.yonababy.app.ui.Route
import com.yonababy.app.ui.mainTab
import com.yonababy.app.ui.shellBackTarget
import com.yonababy.app.ui.tabRoot
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class MainTabTest {
    @Test
    fun homeIsTheStartTab() {
        assertEquals(MainTab.Home, Route.Home.mainTab())
    }

    @Test
    fun eachTabOpensItsRoot() {
        assertEquals(Route.Home, tabRoot(Route.Forum, MainTab.Home))
        assertEquals(Route.Pregnancy, tabRoot(Route.Home, MainTab.Pregnancy))
        assertEquals(Route.Content, tabRoot(Route.Home, MainTab.Content))
        assertEquals(Route.Forum, tabRoot(Route.Home, MainTab.Community))
        assertEquals(Route.Profile, tabRoot(Route.Home, MainTab.Profile))
    }

    @Test
    fun selectingTheCurrentTabDoesNotResetItsScreen() {
        assertNull(tabRoot(Route.Home, MainTab.Home))
        assertNull(tabRoot(Route.Week(8), MainTab.Pregnancy))
        assertNull(tabRoot(Route.Forum, MainTab.Community))
        assertNull(tabRoot(Route.Journal, MainTab.Content))
        assertNull(tabRoot(Route.Reminders, MainTab.Profile))
    }

    @Test
    fun nestedScreensStayOnTheirTab() {
        assertEquals(MainTab.Pregnancy, Route.Week(12).mainTab())
        assertEquals(MainTab.Content, Route.Spirit.mainTab())
        assertEquals(MainTab.Content, Route.Daily.mainTab())
        assertEquals(MainTab.Content, Route.Journal.mainTab())
        assertEquals(MainTab.Community, Route.Forum.mainTab())
        assertEquals(MainTab.Profile, Route.Deletion.mainTab())
        assertEquals(MainTab.Profile, Route.Settings.mainTab())
        assertEquals(MainTab.Profile, Route.PregnancyDates.mainTab())
        assertEquals(MainTab.Profile, Route.Couple.mainTab())
    }

    @Test
    fun authAndDateHideTheBar() {
        assertNull(Route.Loading.mainTab())
        assertNull(Route.Welcome.mainTab())
        assertNull(Route.Login.mainTab())
        assertNull(Route.Register.mainTab())
        assertNull(Route.Date.mainTab())
    }

    @Test
    fun systemBackReturnsToTheTabRootThenHome() {
        assertNull(shellBackTarget(Route.Home))
        assertNull(shellBackTarget(Route.Forum))
        assertEquals(Route.Home, shellBackTarget(Route.Pregnancy))
        assertEquals(Route.Home, shellBackTarget(Route.Content))
        assertEquals(Route.Home, shellBackTarget(Route.Profile))
        assertEquals(Route.Pregnancy, shellBackTarget(Route.Week(8)))
        assertEquals(Route.Content, shellBackTarget(Route.Spirit))
        assertEquals(Route.Content, shellBackTarget(Route.Daily))
        assertEquals(Route.Content, shellBackTarget(Route.Journal))
        assertEquals(Route.Profile, shellBackTarget(Route.Settings))
        assertEquals(Route.Profile, shellBackTarget(Route.ProfileEdit))
        assertEquals(Route.Settings, shellBackTarget(Route.Notifications))
        assertEquals(Route.Notifications, shellBackTarget(Route.Reminders))
        assertEquals(Route.Privacy, shellBackTarget(Route.Deletion))
        assertEquals(Route.Account, shellBackTarget(Route.Link))
        assertEquals(Route.Profile, shellBackTarget(Route.Couple))
    }
}
