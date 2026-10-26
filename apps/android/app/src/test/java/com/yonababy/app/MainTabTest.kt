package com.yonababy.app

import com.yonababy.app.ui.MainTab
import com.yonababy.app.ui.activeTab
import com.yonababy.app.ui.Route
import com.yonababy.app.ui.loadsDailyCatalog
import com.yonababy.app.ui.mainTab
import com.yonababy.app.ui.routeTitle
import com.yonababy.app.ui.shellBackTarget
import com.yonababy.app.ui.showsShellToolbar
import com.yonababy.app.ui.tabRoot
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class MainTabTest {
    @Test fun openingTheJournalListClearsStaleCreateEntryAndWeekIntents() {
        val inbox = com.yonababy.app.navigation.LaunchInbox
        inbox.journalCreate = true
        inbox.journalWeek = 24
        inbox.journalEntry = com.yonababy.app.feature.journal.model.JournalEntry(
            "old", "old", "old", "body", "body", "2026-10-25", null, null, null, "note", "", ""
        )
        val previous = inbox.ticks.value
        inbox.showJournalList()
        assertFalse(inbox.journalCreate)
        assertNull(inbox.journalWeek)
        assertNull(inbox.journalEntry)
        assertTrue(inbox.ticks.value > previous)
    }

    @Test fun journalRetainsEachEntryPointsTab() {
        assertEquals(MainTab.Home, activeTab(Route.Journal, journalOrigin = Route.Home))
        assertEquals(MainTab.Content, activeTab(Route.Journal, journalOrigin = Route.Content))
        assertEquals(MainTab.Pregnancy, activeTab(Route.Journal, journalOrigin = Route.Week(24)))
        assertNull(tabRoot(Route.Journal, MainTab.Home, journalOrigin = Route.Home))
        assertEquals(Route.Content, tabRoot(Route.Journal, MainTab.Content, journalOrigin = Route.Home))
    }

    @Test fun journalDefaultsToTheHomeTab() {
        assertEquals(MainTab.Home, Route.Journal.mainTab())
        assertEquals(Route.Home, shellBackTarget(Route.Journal))
    }

    @Test
    fun homeIsTheStartTab() {
        assertEquals(MainTab.Home, Route.Home.mainTab())
    }

    @Test
    fun hospitalBagKeepsTheTabThatOpenedIt() {
        assertEquals(MainTab.Home, activeTab(Route.HospitalBag, bagOrigin = Route.Home))
        assertEquals(MainTab.Profile, activeTab(Route.HospitalBag, bagOrigin = Route.Profile))
        assertEquals(MainTab.Content, activeTab(Route.HospitalBag, bagOrigin = Route.Spirit))
        assertNull(tabRoot(Route.HospitalBag, MainTab.Home, bagOrigin = Route.Home))
    }

    @Test
    fun prenatalKeepsTheTabThatOpenedIt() {
        assertEquals(MainTab.Home, activeTab(Route.Prenatal, prenatalOrigin = Route.Home))
        assertEquals(MainTab.Pregnancy, activeTab(Route.Prenatal, prenatalOrigin = Route.Week(12)))
        assertEquals(MainTab.Profile, activeTab(Route.Prenatal, prenatalOrigin = Route.Settings))
        assertEquals(MainTab.Home, activeTab(Route.Guide, guideOrigin = Route.Home))
        assertEquals(MainTab.Pregnancy, activeTab(Route.Guide, guideOrigin = Route.Week(31)))
        assertEquals(MainTab.Home, activeTab(Route.Guide, guideOrigin = Route.Prenatal, prenatalOrigin = Route.Home))
        assertNull(tabRoot(Route.Guide, MainTab.Home, guideOrigin = Route.Home))
        assertNull(tabRoot(Route.Prenatal, MainTab.Pregnancy, prenatalOrigin = Route.Week(12)))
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
        assertNull(tabRoot(Route.Journal, MainTab.Home))
        assertNull(tabRoot(Route.Reminders, MainTab.Profile))
    }

    @Test
    fun nestedScreensStayOnTheirTab() {
        assertEquals(MainTab.Pregnancy, Route.Week(12).mainTab())
        assertEquals(MainTab.Content, Route.Spirit.mainTab())
        assertEquals(MainTab.Content, Route.Daily.mainTab())
        assertEquals(MainTab.Home, activeTab(Route.Daily, Route.Home))
        assertEquals(MainTab.Home, activeTab(Route.Daily, Route.Readings))
        assertEquals(MainTab.Content, activeTab(Route.Daily, Route.Spirit))
        assertEquals(MainTab.Content, activeTab(Route.Daily, Route.Content))
        assertEquals(MainTab.Content, activeTab(Route.Daily, null))
        assertEquals(MainTab.Home, Route.Readings.mainTab())
        assertEquals(MainTab.Home, Route.Journal.mainTab())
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
    fun shellToolbarNamesTheScreenAndSkipsPagesWithTheirOwnHeader() {
        assertEquals("Profil", routeTitle(Route.Profile))
        assertEquals("8. hafta", routeTitle(Route.Week(8)))
        assertEquals("Anı defteri", routeTitle(Route.Journal))
        assertEquals("Hesap ve güvenlik", routeTitle(Route.Account))
        assertEquals("Parola değiştir", routeTitle(Route.Password))
        assertEquals(true, showsShellToolbar(Route.Password))
        assertEquals(true, showsShellToolbar(Route.Profile))
        assertEquals(false, showsShellToolbar(Route.Home))
        assertEquals(false, showsShellToolbar(Route.Content))
        assertEquals(false, showsShellToolbar(Route.Week(8)))
        assertEquals(false, showsShellToolbar(Route.Journal))
        assertEquals(false, showsShellToolbar(Route.Forum))
    }

    @Test
    fun systemBackReturnsToTheTabRootThenHome() {
        assertNull(shellBackTarget(Route.Home))
        assertNull(shellBackTarget(Route.Forum))
        assertEquals(Route.Home, shellBackTarget(Route.Pregnancy))
        assertEquals(Route.Home, shellBackTarget(Route.Content))
        assertEquals(Route.Home, shellBackTarget(Route.Profile))
        assertEquals(Route.Home, shellBackTarget(Route.Week(8)))
        assertEquals(Route.Home, shellBackTarget(Route.BabyName))
        assertEquals(MainTab.Pregnancy, Route.BabyName.mainTab())
        assertEquals(Route.Home, shellBackTarget(Route.Spirit))
        assertEquals(Route.Content, shellBackTarget(Route.Daily))
        assertEquals(Route.Home, shellBackTarget(Route.Readings))
        assertEquals("Günün İçerikleri", routeTitle(Route.Readings))
        assertEquals(false, showsShellToolbar(Route.Readings))
        assertEquals(false, showsShellToolbar(Route.Daily))
        assertEquals(Route.Home, shellBackTarget(Route.Journal))
        assertEquals(Route.Profile, shellBackTarget(Route.Settings))
        assertEquals(Route.Profile, shellBackTarget(Route.ProfileEdit))
        assertEquals(Route.Settings, shellBackTarget(Route.Notifications))
        assertEquals(Route.Notifications, shellBackTarget(Route.Reminders))
        assertEquals(Route.Account, shellBackTarget(Route.Password))
        assertEquals(Route.Account, shellBackTarget(Route.PasswordReset))
        assertEquals(Route.Account, shellBackTarget(Route.Deletion))
        assertEquals(Route.Account, shellBackTarget(Route.Link))
        assertEquals(Route.Profile, shellBackTarget(Route.Couple))
    }

    @Test
    fun removedHomeSurfacesKeepTheirRoutes() {
        assertFalse(loadsDailyCatalog(Route.Home))
        assertTrue(loadsDailyCatalog(Route.Readings))
        assertTrue(loadsDailyCatalog(Route.Daily))
        assertEquals(MainTab.Community, Route.Forum.mainTab())
        assertEquals("Günün İçerikleri", routeTitle(Route.Readings))
        assertEquals(false, showsShellToolbar(Route.Readings))
        assertEquals(Route.Notifications, shellBackTarget(Route.Reminders))
        assertEquals(Route.Settings, shellBackTarget(Route.Notifications))
    }
}
