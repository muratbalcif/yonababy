package com.yonababy.app.feature

import com.yonababy.app.api.ApiException
import com.yonababy.app.api.DeletionGlance
import com.yonababy.app.api.UserGlance
import com.yonababy.app.feature.babyname.domain.repository.BabyNameRepository
import com.yonababy.app.feature.babyname.model.BabyNameCard
import com.yonababy.app.feature.babyname.model.BabyNamePage
import com.yonababy.app.feature.babyname.model.BabyNameQuery
import com.yonababy.app.feature.babyname.model.BabyTrait
import com.yonababy.app.feature.babyname.viewmodel.BabyNameViewModel
import com.yonababy.app.feature.couple.domain.repository.CoupleRepository
import com.yonababy.app.feature.couple.model.CoupleInviteResult
import com.yonababy.app.feature.couple.model.CouplePreview
import com.yonababy.app.feature.couple.model.CoupleReminderWrite
import com.yonababy.app.feature.couple.model.CoupleSpace
import com.yonababy.app.feature.couple.model.CoupleStatus
import com.yonababy.app.feature.couple.viewmodel.CoupleViewModel
import com.yonababy.app.feature.daily.domain.DailyAlarm
import com.yonababy.app.feature.daily.domain.repository.DailyRepository
import com.yonababy.app.feature.daily.model.DailyCatalog
import com.yonababy.app.feature.daily.model.DailyItem
import com.yonababy.app.feature.daily.model.dailyCatalog
import com.yonababy.app.feature.daily.model.DailyNotificationPref
import com.yonababy.app.feature.daily.model.DailyPage
import com.yonababy.app.feature.daily.viewmodel.DailyViewModel
import com.yonababy.app.feature.dhikr.domain.repository.DhikrRepository
import com.yonababy.app.feature.dhikr.viewmodel.DhikrViewModel
import com.yonababy.app.feature.home.viewmodel.HomeViewModel
import com.yonababy.app.feature.journal.domain.repository.JournalRepository
import com.yonababy.app.feature.journal.model.JournalEntry
import com.yonababy.app.feature.journal.model.JournalPage
import com.yonababy.app.feature.journal.model.JournalWrite
import com.yonababy.app.feature.journal.presentation.JournalEvent
import com.yonababy.app.feature.journal.viewmodel.JournalViewModel
import com.yonababy.app.feature.notification.domain.DeviceNotifications
import com.yonababy.app.feature.notification.domain.repository.NotificationRepository
import com.yonababy.app.feature.notification.model.InboxNote
import com.yonababy.app.feature.notification.viewmodel.NotificationViewModel
import com.yonababy.app.feature.pregnancy.WeekSession
import com.yonababy.app.feature.pregnancy.domain.repository.PregnancyRepository
import com.yonababy.app.feature.pregnancy.model.ContentPreferences
import com.yonababy.app.feature.pregnancy.model.PregnancySnapshot
import com.yonababy.app.feature.pregnancy.model.WeekContent
import com.yonababy.app.feature.pregnancy.model.WeekPayload
import com.yonababy.app.feature.pregnancy.model.WeekSizeView
import com.yonababy.app.feature.pregnancy.model.millisUntilNextIstanbulDay
import com.yonababy.app.feature.pregnancy.viewmodel.PregnancyViewModel
import com.yonababy.app.feature.profile.domain.repository.UserRepository
import com.yonababy.app.feature.profile.viewmodel.ProfileViewModel
import com.yonababy.app.feature.reminder.domain.ReminderScheduler
import com.yonababy.app.feature.reminder.domain.repository.ReminderRepository
import com.yonababy.app.feature.reminder.model.ReminderPlan
import com.yonababy.app.feature.reminder.model.ReminderWrite
import com.yonababy.app.feature.reminder.viewmodel.ReminderViewModel
import com.yonababy.app.feature.spirit.domain.repository.SpiritRepository
import com.yonababy.app.feature.spirit.model.SpiritCatalog
import com.yonababy.app.feature.spirit.model.SpiritItem
import com.yonababy.app.feature.spirit.model.SpiritJourney
import com.yonababy.app.feature.spirit.model.SpiritTheme
import com.yonababy.app.feature.spirit.viewmodel.SpiritViewModel
import com.yonababy.app.session.ShellState
import kotlinx.coroutines.flow.update
import com.yonababy.app.ui.Route
import com.yonababy.app.session.harness
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class PresentationViewModelTest {
    @Test fun loadingTheJournalListClosesTheSavedBookPreview() {
        val model = JournalViewModel(FakeJournal())
        model.onEvent(JournalEvent.OpenBookPreview)
        assertTrue(model.state.value.bookPreview)
        model.load(reset = false)
        assertTrue(model.state.value.bookPreview)
        model.load(reset = true)
        assertFalse(model.state.value.bookPreview)
        model.onEvent(JournalEvent.OpenBookPreview)
        model.onEvent(JournalEvent.StartCreate)
        assertFalse(model.state.value.bookPreview)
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
    fun homeStartsIdleThenShowsLatestJournalAndSurvivesFailure() {
        val journal = FakeJournal()
        val model = HomeViewModel(journal, BrokenSpirit(), IdleNotices(), FakeReminders())
        assertFalse(model.state.value.journalLoading)
        model.loadJournal()
        assertEquals("n1", model.state.value.latestJournal?.id)
        assertFalse(model.state.value.journalLoading)
        journal.fail = ApiException(null, "yok")
        model.loadJournal()
        assertTrue(model.state.value.journalError)
        journal.fail = null
        model.loadJournal()
        assertFalse(model.state.value.journalError)
    }

    @Test
    fun journalLoadsRetriesAndRejectsABlankSave() {
        val journal = FakeJournal()
        val model = JournalViewModel(journal)
        assertTrue(model.state.value.items.isEmpty())
        model.onEvent(JournalEvent.Load(true))
        assertEquals(1, model.state.value.items.size)
        journal.onRead = { assertEquals(1, model.state.value.items.size) }
        model.onEvent(JournalEvent.Load(true))
        assertEquals(1, model.state.value.items.size)
        assertFalse(model.state.value.loading)
        journal.fail = ApiException(500, "alinamadi")
        model.onEvent(JournalEvent.Load(true))
        assertTrue(model.state.value.error != null)
        journal.fail = null
        model.onEvent(JournalEvent.Load(true))
        assertNull(model.state.value.error)
    }

    @Test
    fun dhikrBindsStoredTextAndIgnoresABlankUser() {
        val store = FakeDhikr()
        val model = DhikrViewModel(store)
        model.bind("")
        assertEquals("", store.readUser)
        model.bind("ada")
        assertEquals("ada", store.readUser)
        model.bind("ada")
        assertEquals(1, store.reads)
    }

    @Test
    fun failedBirthKeepsTheTypedValues() {
        val repo = FakePregnancy()
        repo.birthFailure = ApiException(500, "Doğum kaydı tamamlanamadı.")
        val shell = ShellState()
        shell.flow.value = shell.flow.value.copy(
            pregnancy = PregnancySnapshot("2026-07-01", "2027-04-07", 14, 2, null),
        )
        val model = PregnancyViewModel(shell, harness().first, repo, WeekSession())
        model.openBirth(false)
        model.editBirthDate("2026-10-09")
        model.editBirthName("Ada")
        model.submitBirth()
        assertEquals("2026-10-09", model.birth.value.date)
        assertEquals("Ada", model.birth.value.name)
        assertEquals("Doğum kaydı tamamlanamadı.", model.birth.value.error)
        assertEquals(1, repo.birthCalls)
    }

    @Test
    fun pregnancyRejectsABadDateBeforeSaving() {
        val repo = FakePregnancy()
        val model = PregnancyViewModel(ShellState(), harness().first, repo, WeekSession())
        model.saveOnboarding("due", "bugun", ContentPreferences())
        assertEquals(0, repo.saves)
        assertTrue(model.let { repo.saves == 0 })
    }

    @Test
    fun savedWeekIsRefreshedFromTheServerAndOnlyUsedWhenTheRequestFails() {
        val saved = WeekPayload(20, 20, "current", null, null)
        val fresh = saved.copy(size = WeekSizeView("Muz", 25.6, "crown_heel", 300.0, null, "Kaynak"))
        var failure: ApiException? = null
        val repo = object : PregnancyRepository by FakePregnancy() {
            override suspend fun week(week: Int): WeekPayload = failure?.let { throw it } ?: fresh
            override fun readCachedWeek(week: Int): WeekPayload = saved
        }
        val shell = ShellState()
        val model = PregnancyViewModel(shell, harness().first, repo, WeekSession())
        model.changeWeek(20)
        assertEquals(fresh, shell.flow.value.week?.payload)
        failure = ApiException(null, "baglanti")
        model.retryWeek()
        assertEquals(saved, shell.flow.value.week?.payload)
        assertTrue(shell.flow.value.week?.cached == true)
    }

    @Test
    fun profileRejectsAnInvalidNameAndSurfacesADeleteError() {
        val users = FakeUsers()
        val shell = ShellState()
        val model = ProfileViewModel(shell, harness().first, users)
        model.saveProfile("A\u0000", "B")
        assertEquals(0, users.updates)
        assertTrue(shell.state.value.error != null)
        users.fail = ApiException(500, "silinemedi")
        model.requestDeletion()
        assertEquals("İşlem tamamlanamadı. Biraz sonra yeniden dene.", shell.state.value.error)
    }

    @Test
    fun dailyCategorySaveUpdatesShellAndKeepsTheFailure() {
        val daily = FakeDaily()
        val shell = ShellState()
        val model = DailyViewModel(shell, harness().first, daily, IdleNotices(), SilentAlarm())
        model.saveDailyCategory("care", true)
        assertEquals(true, shell.state.value.dailyCategories["care"])
        daily.fail = ApiException(null, "baglanti")
        model.saveDailyCategory("care", false)
        assertTrue(shell.state.value.error != null)
    }

    @Test
    fun openingTodaysReadingReturnsHome() {
        val shell = ShellState()
        val item = DailyItem("d1", "Sessiz bir eşik", "Kısa not", "Uzun metin", "growth", "2026-10-09", emptyList())
        shell.flow.update { it.copy(dailyItem = item) }
        val model = DailyViewModel(shell, harness().first, FakeDaily(), IdleNotices(), SilentAlarm())
        model.openToday()
        assertEquals(Route.Daily, shell.state.value.route)
        assertEquals("d1", shell.state.value.dailyFocus?.id)
        assertEquals(Route.Home, shell.dailyBack)
        assertEquals(Route.Home, shell.state.value.dailyOrigin)
        assertEquals(com.yonababy.app.ui.MainTab.Home, com.yonababy.app.ui.activeTab(Route.Daily, shell.state.value.dailyOrigin))
        model.openToday()
        shell.flow.update { it.copy(dailyItem = null, route = Route.Home) }
        model.openToday()
        assertEquals(Route.Home, shell.state.value.route)
    }

    @Test
    fun dailyListOpensFromCacheAndMarksAMissingReading() {
        val daily = FakeDaily()
        val shell = ShellState()
        val today = DailyItem("d1", "Sessiz bir eşik", "Kısa not", "Uzun metin", "growth", "2026-10-09", emptyList())
        val other = DailyItem("d2", "İkinci not", "Özet", "Gövde", "care", "2026-10-08", emptyList())
        shell.flow.update { it.copy(dailyItem = today, dailyReadings = listOf(today, other), dailyDate = "2026-10-09") }
        val model = DailyViewModel(shell, harness().first, daily, IdleNotices(), SilentAlarm())
        model.openReadings()
        assertEquals(Route.Readings, shell.state.value.route)
        assertEquals(0, daily.pages)
        model.openListedReading("d2")
        assertEquals(Route.Daily, shell.state.value.route)
        assertEquals("Gövde", shell.state.value.dailyFocus?.body)
        assertEquals(Route.Readings, shell.dailyBack)
        assertEquals(Route.Readings, shell.state.value.dailyOrigin)
        assertEquals(com.yonababy.app.ui.MainTab.Home, com.yonababy.app.ui.activeTab(Route.Daily, shell.state.value.dailyOrigin))
        assertEquals(0, daily.lookups)
        model.openListedReading("yok")
        assertEquals(1, daily.lookups)
        assertEquals(true, shell.state.value.dailyMissing)
        assertEquals(DailyCatalog.Ready, dailyCatalog("2026-10-09", null, 2))
        assertEquals(DailyCatalog.Loading, dailyCatalog(null, null, 0))
        assertEquals(DailyCatalog.Failed, dailyCatalog(null, "Bağlantı yok.", 0))
        assertEquals(DailyCatalog.Empty, dailyCatalog("2026-10-09", null, 0))
        shell.flow.update { it.copy(route = Route.Spirit, dailyReadings = listOf(other), dailyFocus = null) }
        model.openListedReading("d2")
        assertEquals(Route.Spirit, shell.state.value.dailyOrigin)
        assertEquals(com.yonababy.app.ui.MainTab.Content, com.yonababy.app.ui.activeTab(Route.Daily, shell.state.value.dailyOrigin))
    }

    @Test
    fun spiritOpenKeepsTheLoadedDayAndSkipsAnotherRequest() {
        val spirit = CountingSpirit()
        val model = SpiritViewModel(spirit, FakePregnancy(), FakeJournal())
        model.open(true, "user-1")
        model.open(true, "user-1")
        assertEquals(1, spirit.catalogs)
        assertEquals(
            java.time.LocalDate.now(java.time.ZoneId.of("Europe/Istanbul")).toString(),
            model.state.value.journey?.date,
        )
        model.open(true, "user-2")
        assertEquals(2, spirit.catalogs)
    }

    @Test
    fun spiritReloadsOnlyTheJourneyWhenTheIstanbulDayChanges() {
        val spirit = CountingSpirit()
        val model = SpiritViewModel(spirit, FakePregnancy(), FakeJournal())
        model.today = { "2026-10-11" }
        spirit.journeyDate = "2026-10-11"
        model.open(true, "user-1")
        model.open(true, "user-1")
        assertEquals(1, spirit.catalogs)
        assertEquals(1, spirit.journeys)
        assertEquals("2026-10-11", model.state.value.journey?.date)
        model.today = { "2026-10-12" }
        spirit.journeyDate = "2026-10-12"
        model.open(true, "user-1")
        assertEquals(1, spirit.catalogs)
        assertEquals(2, spirit.journeys)
        assertEquals("2026-10-12", model.state.value.journey?.date)
        spirit.failJourney = true
        model.today = { "2026-10-13" }
        model.open(true, "user-1")
        assertEquals(1, spirit.catalogs)
        assertNull(model.state.value.journey)
        assertTrue(model.state.value.error != null)
    }

    @Test
    fun nextIstanbulDayWaitsUntilMidnight() {
        val zone = java.time.ZoneId.of("Europe/Istanbul")
        val now = java.time.ZonedDateTime.of(2026, 10, 11, 23, 0, 0, 0, zone)
        assertEquals(60 * 60 * 1000L, millisUntilNextIstanbulDay(now))
    }

    @Test
    fun spiritStaysEmptyWhenDisabledAndShowsALoadError() {
        val spirit = FakeSpirit()
        val model = SpiritViewModel(spirit, FakePregnancy(), FakeJournal())
        assertFalse(model.state.value.loading)
        model.open(false)
        assertEquals(0, spirit.catalogs)
        model.open(true)
        assertTrue(model.state.value.error != null)
        assertFalse(model.state.value.loading)
    }

    @Test
    fun notificationOpenFailsThenRetries() {
        val notices = IdleNotices()
        val model = NotificationViewModel(notices, object : DeviceNotifications {
            override fun enabled(): Boolean = false
        })
        notices.fail = ApiException(500, "kutu")
        model.open()
        assertEquals("kutu", model.state.value.error)
        notices.fail = null
        model.open()
        assertNull(model.state.value.error)
        assertFalse(model.state.value.loading)
    }

    @Test
    fun reminderLoadShowsPlansAndAnError() {
        val reminders = FakeReminders()
        val model = ReminderViewModel(reminders, SilentScheduler())
        assertFalse(model.state.value.loading)
        model.load()
        assertEquals(1, model.state.value.items.size)
        reminders.fail = ApiException(500, "hatirlatma")
        model.load()
        assertEquals("hatirlatma", model.state.value.error)
    }

    @Test
    fun coupleLoadShowsStatusAndAnError() {
        val couples = FakeCouples()
        val model = CoupleViewModel(couples)
        model.load()
        assertEquals("pending", model.state.value.status?.ownedStatus)
        assertFalse(model.state.value.loading)
        couples.fail = ApiException(500, "cift")
        model.load()
        assertEquals("cift", model.state.value.error)
    }

    @Test
    fun babyNamesLoadOnOpenFilterAndSurfaceFailure() {
        val names = FakeNames()
        val model = BabyNameViewModel(names)
        model.open(" Ada ")
        assertEquals("Ada", model.state.value.currentName)
        assertEquals(1, model.state.value.traits.size)
        assertEquals(listOf("Nehir"), model.state.value.names.map { it.name })

        model.toggle("calm")
        model.gender("female")
        assertEquals(listOf("calm"), names.queries.last().traits)
        assertEquals("female", names.queries.last().gender)

        model.showFavorites(true)
        assertTrue(names.queries.last().favorites)
        assertTrue(names.queries.last().traits.isEmpty())

        model.openDetail("n1")
        var saved: PregnancySnapshot? = null
        model.choose("Nehir") { saved = it }
        assertNull(saved)
        assertEquals("yok", model.state.value.error)
        assertEquals("n1", model.state.value.detail?.id)
        assertFalse(model.state.value.saving)

        names.fail = ApiException(500, "isim")
        val again = BabyNameViewModel(names)
        again.open(null)
        assertEquals("isim", again.state.value.error)
    }
}

private fun entry(id: String) = JournalEntry(id, "Not", "Not", "metin", "metin", "2026-01-01", 12, 3, null, "note", "t", "t")

private class FakeJournal : JournalRepository {
    var fail: ApiException? = null
    var onRead: () -> Unit = {}
    override suspend fun journal(page: Int, week: Int?): JournalPage {
        onRead()
        return fail?.let { throw it } ?: JournalPage(listOf(entry("n1")), page, false)
    }
    override suspend fun createJournal(body: JournalWrite): JournalEntry = entry("new")
    override suspend fun updateJournal(id: String, body: JournalWrite): JournalEntry = entry(id)
    override suspend fun deleteJournal(id: String) = Unit
}

private class BrokenSpirit : SpiritRepository {
    override suspend fun preloadSpirit() = Unit
    override suspend fun spiritCatalog(): SpiritCatalog = throw ApiException(500, "yok")
    override suspend fun spiritContent(id: String): SpiritItem? = null
    override suspend fun spiritJourney(): SpiritJourney = journey()
    override suspend fun spiritJourneyCached(): SpiritJourney = journey()
    override suspend fun refreshSpiritJourney(role: String, exclude: String): SpiritItem? = null
    override suspend fun journeyDone(date: String): Set<String> = emptySet()
    override suspend fun storeJourneyDone(date: String, done: Set<String>) = Unit
    override suspend fun storeSpiritJourney(journey: SpiritJourney) = Unit
    override suspend fun birthPreparation(): SpiritJourney = journey()
    override suspend fun spiritThemes(): List<SpiritTheme> = emptyList()
    override suspend fun spiritFavorites(): List<SpiritItem> = emptyList()
    override suspend fun spiritHistory(): List<SpiritItem> = emptyList()
    override suspend fun addSpiritFavorite(id: String) = Unit
    override suspend fun removeSpiritFavorite(id: String) = Unit
}

private class CountingSpirit : SpiritRepository by BrokenSpirit() {
    var catalogs = 0
    var journeys = 0
    var journeyDate = java.time.LocalDate.now(java.time.ZoneId.of("Europe/Istanbul")).toString()
    var failJourney = false
    override suspend fun spiritCatalog(): SpiritCatalog {
        catalogs += 1
        return SpiritCatalog(emptyList(), null)
    }

    override suspend fun spiritJourneyCached(): SpiritJourney {
        journeys += 1
        if (failJourney) {
            throw ApiException(503, "yok")
        }
        return journey().copy(date = journeyDate)
    }
}

private class FakeSpirit : SpiritRepository by BrokenSpirit() {
    var catalogs = 0
    override suspend fun spiritCatalog(): SpiritCatalog {
        catalogs += 1
        throw ApiException(500, "katalog")
    }
}

private fun journey() = SpiritJourney("2026-01-01", null, null, null, null, null, null, "", null)

private class FakePregnancy : PregnancyRepository {
    var saves = 0
    override suspend fun pregnancy(): PregnancySnapshot? = null
    override suspend fun savePregnancy(kind: String, date: String): PregnancySnapshot { saves += 1; throw ApiException(400, "tarih") }
    override suspend fun preferences(): ContentPreferences = ContentPreferences()
    override suspend fun savePreferences(preferences: ContentPreferences): ContentPreferences = preferences
    override suspend fun closePregnancy() = Unit
    var birthFailure: ApiException? = null
    var birthCalls = 0
    override suspend fun recordBirth(birthDate: String, babyName: String?): PregnancySnapshot {
        birthCalls += 1
        birthFailure?.let { throw it }
        return PregnancySnapshot(startDate = "2026-07-01", dueDate = "2027-04-07", week = null, day = null, message = null, status = "born", birthDate = birthDate, babyName = babyName)
    }
    override suspend fun correctBirth(birthDate: String, babyName: String?): PregnancySnapshot = recordBirth(birthDate, babyName)
    override suspend fun undoBirth(): PregnancySnapshot =
        PregnancySnapshot(startDate = "2026-07-01", dueDate = "2027-04-07", week = 14, day = 2, message = null)
    override fun readStoryTitle(): String = "Benim Hamilelik Hikâyem"
    override fun saveStoryTitle(title: String) = Unit
    override suspend fun week(week: Int): WeekPayload = throw ApiException(500, "hafta")
    override fun saveOnboarding(pregnancy: PregnancySnapshot, preferences: ContentPreferences) = Unit
    override fun readOnboarding(): Pair<PregnancySnapshot, ContentPreferences>? = null
    override fun saveWeek(payload: WeekPayload) = Unit
    override fun readWeek(week: Int): WeekContent? = null
    override fun readCachedWeek(week: Int): WeekPayload? = null
    override fun clearWeek(week: Int) = Unit
}

private class FakeUsers : UserRepository {
    var updates = 0
    var fail: ApiException? = null
    override suspend fun profile(): UserGlance = throw ApiException(500, "profil")
    override suspend fun updateProfile(displayName: String): UserGlance { updates += 1; throw ApiException(500, "yok") }
    override suspend fun requestDeletion(): DeletionGlance = fail?.let { throw it } ?: throw ApiException(500, "yok")
    override suspend fun cancelDeletion(): DeletionGlance = throw ApiException(500, "yok")
}

private class FakeDaily : DailyRepository {
    var fail: ApiException? = null
    var pages = 0
    var lookups = 0
    override suspend fun daily(): DailyPage {
        pages += 1
        return DailyPage("2026-01-01", null)
    }
    override suspend fun dailyNotice(): DailyPage = DailyPage("2026-01-01", null)
    override suspend fun dailyById(id: String): DailyItem? {
        lookups += 1
        return null
    }
    override suspend fun dailyCategories(): Map<String, Boolean> = emptyMap()
    override suspend fun saveDailyCategories(categories: Map<String, Boolean>): Map<String, Boolean> =
        fail?.let { throw it } ?: categories
}

private class SilentAlarm : DailyAlarm {
    override fun sync(enabled: Boolean, time: String?, item: DailyItem?) = Unit
}

private class IdleNotices : NotificationRepository {
    var fail: ApiException? = null
    override suspend fun dailyNotification(): DailyNotificationPref = DailyNotificationPref(false, null)
    override suspend fun saveDailyNotification(enabled: Boolean, time: String?): DailyNotificationPref = DailyNotificationPref(enabled, time)
    override suspend fun notificationTypes(): Map<String, Boolean> = fail?.let { throw it } ?: emptyMap()
    override suspend fun saveNotificationTypes(pushEnabled: Boolean?, types: Map<String, Boolean>?): Map<String, Boolean> = emptyMap()
    override fun hiddenNoticeIds(): Set<String> = emptySet()
    override fun hideNotices(ids: Collection<String>) = Unit
    override suspend fun notifications(unread: Boolean): List<InboxNote> = fail?.let { throw it } ?: emptyList()
    override suspend fun unreadNotificationCount(): Int = 0
    override suspend fun readNotification(id: String) = Unit
    override suspend fun readAllNotifications() = Unit
    override fun noticeChoice(): String? = null
    override fun saveNoticeChoice(choice: String) = Unit
    override suspend fun registerStoredPushToken(fresh: String?): Boolean = false
}

private class FakeReminders : ReminderRepository {
    var fail: ApiException? = null
    override suspend fun reminders(): List<ReminderPlan> = fail?.let { throw it } ?: listOf(
        ReminderPlan("r1", "Su", null, "water", "09:00", "daily", emptyList(), null, null, null, true),
    )
    override suspend fun createReminder(body: ReminderWrite): ReminderPlan = throw ApiException(500, "yok")
    override suspend fun updateReminder(id: String, body: ReminderWrite): ReminderPlan = throw ApiException(500, "yok")
    override suspend fun deleteReminder(id: String) = Unit
}

private class SilentScheduler : ReminderScheduler {
    override fun showPreview(): Boolean = false
    override fun firedIds(): Set<String> = emptySet()
    override fun clearFired(id: String) = Unit
    override fun sync(plans: List<ReminderPlan>, showPreview: Boolean) = Unit
}

private class FakeCouples : CoupleRepository {
    var fail: ApiException? = null
    private val status = CoupleStatus(false, "pending", null, null, false, "Ada")
    override suspend fun coupleStatus(): CoupleStatus = fail?.let { throw it } ?: status
    override suspend fun coupleInvite(email: String, message: String): CoupleInviteResult = throw ApiException(500, "yok")
    override suspend fun couplePreview(token: String): CouplePreview = throw ApiException(500, "yok")
    override suspend fun coupleAccept(id: String, token: String) = Unit
    override suspend fun coupleDecline(id: String, token: String) = Unit
    override suspend fun coupleRevoke(id: String) = Unit
    override suspend fun coupleEnd() = Unit
    override suspend fun coupleLeave() = Unit
    override suspend fun coupleSpace(): CoupleSpace = throw ApiException(500, "yok")
    override suspend fun coupleMemory(body: String) = Unit
    override suspend fun coupleDeleteMemory(id: String) = Unit
    override suspend fun coupleReminder(body: CoupleReminderWrite) = Unit
}

private class FakeNames : BabyNameRepository {
    var fail: ApiException? = null
    override suspend fun babyNameTraits(): List<BabyTrait> = fail?.let { throw it } ?: listOf(BabyTrait("calm", "Sakin"))
    val queries = mutableListOf<BabyNameQuery>()
    override suspend fun babyNames(query: BabyNameQuery, cursor: String?): BabyNamePage {
        fail?.let { throw it }
        queries += query
        return BabyNamePage(listOf(BabyNameCard("n1", "Nehir", "female", null, null, emptyList(), false)), null, false)
    }
    override suspend fun favoriteBabyName(id: String, favorite: Boolean) = Unit
    override suspend fun saveBabyName(name: String): PregnancySnapshot = throw ApiException(500, "yok")
}

private class FakeDhikr : DhikrRepository {
    var reads = 0
    var readUser = ""
    override fun read(userId: String): String? {
        reads += 1
        readUser = userId
        return null
    }
    override fun write(userId: String, raw: String) = Unit
}
