package com.yonababy.app

import com.yonababy.app.api.ApiException
import com.yonababy.app.api.DeletionGlance
import com.yonababy.app.api.UserGlance
import com.yonababy.app.feature.daily.model.DailyNotificationPref
import com.yonababy.app.feature.notification.domain.DeviceNotifications
import com.yonababy.app.feature.notification.domain.repository.NotificationRepository
import com.yonababy.app.feature.notification.model.InboxNote
import com.yonababy.app.feature.profile.domain.repository.UserRepository
import com.yonababy.app.network.SessionEvents
import com.yonababy.app.session.FakeAuth
import com.yonababy.app.session.MemoryCache
import com.yonababy.app.session.MemoryTokens
import com.yonababy.app.session.RecordingDevices
import com.yonababy.app.session.SessionManager
import com.yonababy.app.session.ShellState
import com.yonababy.app.session.harness
import com.yonababy.app.state.UiState
import com.yonababy.app.ui.Route
import com.yonababy.app.viewmodel.AppViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class AllowNoticesTest {
    @Test fun journalKeepsTheWeekAndClearsItsOriginWhenSwitchingTabs() {
        val (model, shell) = app(ChoiceNotices(null))
        shell.flow.value = UiState(route = Route.Week(24))
        model.openJournal()
        assertEquals(Route.Week(24), model.state.value.journalOrigin)
        model.backWithinShell()
        assertEquals(Route.Week(24), model.state.value.route)
        model.openHome()
        model.openJournal()
        model.openTab(com.yonababy.app.ui.MainTab.Home)
        assertEquals(Route.Journal, model.state.value.route)
        model.openTab(com.yonababy.app.ui.MainTab.Content)
        assertEquals(Route.Content, model.state.value.route)
        assertNull(model.state.value.journalOrigin)
    }

    @Test fun journalReturnsToTheHomeThatOpenedIt() {
        val (model, shell) = app(ChoiceNotices(null))
        shell.flow.value = UiState(route = Route.Home)
        model.openJournal()
        model.openJournal() // A repeated intent keeps the original return destination.
        model.backWithinShell()
        assertEquals(Route.Home, model.state.value.route)
    }

    @Test fun journalReturnsToTheContentThatOpenedIt() {
        val (model, shell) = app(ChoiceNotices(null))
        shell.flow.value = UiState(route = Route.Content)
        model.openJournal()
        model.backWithinShell()
        assertEquals(Route.Content, model.state.value.route)
    }

    @Before
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun failedTypeSaveReachesHomeWithAnError() {
        val notices = ChoiceNotices(ApiException(500, "kaydedilemedi"))
        val (model, shell) = app(notices)
        shell.flow.value = UiState(route = Route.NoticePrompt)
        model.allowNotices()
        assertEquals(Route.Home, model.state.value.route)
        assertEquals("İşlem tamamlanamadı. Biraz sonra yeniden dene.", model.state.value.error)
        assertEquals("allow", notices.choice)
    }

    @Test
    fun expiredSessionLeavesTheOpenShell() = kotlinx.coroutines.runBlocking {
        val tokens = MemoryTokens()
        val events = SessionEvents()
        val sessions = SessionManager(tokens, FakeAuth(), MemoryCache(), events, RecordingDevices())
        val shell = ShellState()
        val model = AppViewModel(sessions, FakeAuth(), IdleUsers(), ChoiceNotices(null), object : DeviceNotifications {
            override fun enabled(): Boolean = false
        }, shell)
        sessions.login("a@b.co", "secret")
        shell.flow.value = UiState(route = Route.Home, userId = "u1", name = "Ada")
        events.expired()
        assertEquals(Route.Welcome, model.state.value.route)
        assertEquals("", model.state.value.userId)
        assertEquals("Oturum yenilenemedi.", model.state.value.error)
        assertEquals(null, tokens.read())
    }

    @Test
    fun signedInLoginBackReturnsToProfile() = kotlinx.coroutines.runBlocking {
        val (sessions, _, auth) = harness()
        val shell = ShellState()
        val model = AppViewModel(sessions, auth, IdleUsers(), ChoiceNotices(null), object : DeviceNotifications {
            override fun enabled(): Boolean = false
        }, shell)
        sessions.continueAsGuest()
        model.openLoginReturning(Route.Profile)
        model.backToWelcome()
        assertEquals(Route.Profile, model.state.value.route)
    }

    @Test
    fun releaseSessionOpensLoginAndBackStaysThere() = kotlinx.coroutines.runBlocking {
        val cache = MemoryCache()
        val tokens = MemoryTokens()
        val sessions = SessionManager(tokens, FakeAuth(), cache, SessionEvents(), RecordingDevices())
        val shell = ShellState()
        val model = AppViewModel(sessions, FakeAuth(), IdleUsers(), ChoiceNotices(null), object : DeviceNotifications {
            override fun enabled(): Boolean = false
        }, shell)
        sessions.login("a@b.co", "secret")
        shell.flow.value = UiState(route = Route.Profile, userId = "u1", name = "Ada")
        model.openLoginReturning(Route.Profile)
        model.releaseSession()
        assertEquals(Route.Login, model.state.value.route)
        assertEquals("", model.state.value.userId)
        assertNull(model.state.value.error)
        assertEquals(true, model.state.value.setupComplete)
        assertEquals(null, tokens.read())
        assertEquals(emptyList<String>(), cache.cleared)
        model.backToWelcome()
        assertEquals(Route.Login, model.state.value.route)
    }

    @Test
    fun coldStartAfterEntryOpensLoginAndFirstRunOpensWelcome() {
        val entered = MemoryCache()
        entered.markEntered()
        val returning = AppViewModel(
            SessionManager(MemoryTokens(), FakeAuth(), entered, SessionEvents(), RecordingDevices()),
            FakeAuth(),
            IdleUsers(),
            ChoiceNotices(null),
            object : DeviceNotifications {
                override fun enabled(): Boolean = false
            },
            ShellState(),
        )
        assertEquals(Route.Login, returning.state.value.route)
        assertEquals(true, returning.state.value.setupComplete)

        val first = AppViewModel(
            SessionManager(MemoryTokens(), FakeAuth(), MemoryCache(), SessionEvents(), RecordingDevices()),
            FakeAuth(),
            IdleUsers(),
            ChoiceNotices(null),
            object : DeviceNotifications {
                override fun enabled(): Boolean = false
            },
            ShellState(),
        )
        assertEquals(Route.Welcome, first.state.value.route)
        assertEquals(false, first.state.value.setupComplete)
    }

    @Test
    fun savedTypeLeavesHomeWithoutAnError() {
        val notices = ChoiceNotices(null)
        val (model, shell) = app(notices)
        shell.flow.value = UiState(route = Route.NoticePrompt)
        model.allowNotices()
        assertEquals(Route.Home, model.state.value.route)
        assertNull(model.state.value.error)
        assertEquals("allow", notices.choice)
    }

    private fun app(notices: NotificationRepository): Pair<AppViewModel, ShellState> {
        val (sessions, _, auth) = harness()
        val shell = ShellState()
        val model = AppViewModel(sessions, auth, IdleUsers(), notices, object : DeviceNotifications {
            override fun enabled(): Boolean = false
        }, shell)
        return model to shell
    }
}

private class IdleUsers : UserRepository {
    override suspend fun profile(): UserGlance = UserGlance("u1", null, null, "active", true, true, false, null)
    override suspend fun updateProfile(displayName: String): UserGlance = profile()
    override suspend fun requestDeletion(): DeletionGlance = DeletionGlance("none", "")
    override suspend fun cancelDeletion(): DeletionGlance = DeletionGlance("none", "")
}

private class ChoiceNotices(private val fail: ApiException?) : NotificationRepository {
    var choice: String? = null
    override suspend fun dailyNotification(): DailyNotificationPref = DailyNotificationPref(false, null)
    override suspend fun saveDailyNotification(enabled: Boolean, time: String?): DailyNotificationPref =
        DailyNotificationPref(enabled, time)
    override suspend fun notificationTypes(): Map<String, Boolean> = emptyMap()
    override suspend fun saveNotificationTypes(pushEnabled: Boolean?, types: Map<String, Boolean>?): Map<String, Boolean> =
        fail?.let { throw it } ?: emptyMap()
    override fun hiddenNoticeIds(): Set<String> = emptySet()
    override fun hideNotices(ids: Collection<String>) = Unit
    override suspend fun notifications(unread: Boolean): List<InboxNote> = emptyList()
    override suspend fun unreadNotificationCount(): Int = 0
    override suspend fun readNotification(id: String) = Unit
    override suspend fun readAllNotifications() = Unit
    override fun noticeChoice(): String? = choice
    override fun saveNoticeChoice(choice: String) {
        this.choice = choice
    }
    override suspend fun registerStoredPushToken(fresh: String?): Boolean = false
}
