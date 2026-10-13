import XCTest
@testable import Yonababy

@MainActor
final class SpiritualJourneyModelTests: XCTestCase {
    func testLoadShowsBusyThenTheServerStops() async {
        let repository = FakeSpiritRepository()
        repository.pages["user"] = sampleJourney()
        let pause = SpiritPause()
        repository.pause = pause
        let screen = SpiritualJourneyViewModel(journey: repository)
        let started = expectation(description: "yükleme başladı")
        repository.onLoad = { started.fulfill() }
        let task = Task { await screen.load(userId: "user", now: istanbul(10)) }
        await fulfillment(of: [started], timeout: 1)
        XCTAssertTrue(screen.busy)
        XCTAssertNil(screen.page)
        pause.resume()
        await task.value
        XCTAssertFalse(screen.busy)
        XCTAssertEqual(screen.weekLine, "12. hafta")
        XCTAssertEqual(screen.stops.first { $0.id == "reading" }?.detail, "Meal metni")
        XCTAssertEqual(screen.stops.first { $0.id == "intention" }?.heading, "Niyet")
        XCTAssertNil(screen.notice)
    }

    func testSameUserAndDaySkipsTheSecondRequest() async {
        let repository = FakeSpiritRepository()
        repository.pages["user"] = sampleJourney()
        let screen = SpiritualJourneyViewModel(journey: repository)
        let day = istanbul(10)
        await screen.load(userId: "user", now: day)
        await screen.load(userId: "user", now: day)
        XCTAssertEqual(repository.calls.count, 1)
    }

    func testDayChangeAndUserChangeReloadWithoutKeepingThePreviousText() async {
        let repository = FakeSpiritRepository()
        repository.pages["ada"] = sampleJourney()
        var other = sampleJourney()
        other.intention = SpiritCard(id: "i2", title: "Başka niyet")
        repository.pages["berk"] = other
        let screen = SpiritualJourneyViewModel(journey: repository)
        await screen.load(userId: "ada", now: istanbul(10))
        await screen.load(userId: "ada", now: istanbul(11))
        XCTAssertEqual(Array(repository.calls.map(\.1).suffix(2)), [dayKey(10), dayKey(11)])
        let pause = SpiritPause()
        repository.pause = pause
        let started = expectation(description: "kullanıcı değişti")
        repository.onLoad = { started.fulfill() }
        let task = Task { await screen.load(userId: "berk", now: istanbul(11)) }
        await fulfillment(of: [started], timeout: 1)
        XCTAssertNil(screen.page)
        pause.resume()
        await task.value
        XCTAssertEqual(screen.stops.first { $0.id == "intention" }?.heading, "Başka niyet")
        XCTAssertFalse(screen.stops.contains { $0.heading == "Niyet" && $0.id == "intention" })
    }

    func testEmptyJourneyStaysEmptyAndFailureDoesNotInventText() async {
        let repository = FakeSpiritRepository()
        repository.pages["user"] = JourneyPage(date: dayKey(10))
        let screen = SpiritualJourneyViewModel(journey: repository)
        await screen.load(userId: "user", now: istanbul(10))
        XCTAssertEqual(screen.stops.first { $0.id == "prayer" }?.heading, SpiritualJourneyCopy.missingPrayer)
        XCTAssertTrue(screen.stops.allSatisfy { $0.empty || $0.id == "baby" })
        XCTAssertNil(screen.notice)

        repository.failure = APIFailure(status: 401, message: "Oturum doğrulanamadı.")
        let denied = SpiritualJourneyViewModel(journey: repository)
        await denied.load(userId: "yeni", now: istanbul(10))
        XCTAssertNil(denied.page)
        XCTAssertEqual(denied.notice, "Oturum doğrulanamadı.")
        XCTAssertTrue(denied.stops.isEmpty)
        XCTAssertEqual(screen.stops.first { $0.id == "baby" }?.heading, SpiritualJourneyCopy.missingStep)
    }

    func testOfflineAndDecodeStayDistinctFromMissingContent() async {
        let offline = FakeSpiritRepository()
        offline.failure = URLError(.notConnectedToInternet)
        let screen = SpiritualJourneyViewModel(journey: offline)
        await screen.load(userId: "user", now: istanbul(10))
        XCTAssertNil(screen.page)
        XCTAssertEqual(screen.notice, SpiritualJourneyCopy.offline)
        XCTAssertTrue(screen.stops.isEmpty)

        let broken = FakeSpiritRepository()
        broken.failure = APIFailure(status: 200, message: SpiritualJourneyCopy.decode)
        let failed = SpiritualJourneyViewModel(journey: broken)
        await failed.load(userId: "user", now: istanbul(10))
        XCTAssertNil(failed.page)
        XCTAssertEqual(failed.notice, SpiritualJourneyCopy.decode)
    }

    func testRefreshReplacesOnlyTheChosenCard() async {
        let repository = FakeSpiritRepository()
        repository.pages["user"] = sampleJourney()
        repository.nextRefresh = SpiritCard(id: "p2", title: "Yeni dua", summary: nil, body: "Yeni gövde", type: "dua", arabicText: nil, quranVerse: nil)
        let screen = SpiritualJourneyViewModel(journey: repository)
        await screen.load(userId: "user", now: istanbul(10))
        await screen.refresh(role: "prayer", now: istanbul(10))
        XCTAssertEqual(screen.stops.first { $0.id == "prayer" }?.heading, "Yeni dua")
        XCTAssertEqual(screen.stops.first { $0.id == "prayer" }?.detail, "Yeni gövde")
        XCTAssertEqual(screen.stops.first { $0.id == "intention" }?.heading, "Niyet")
        XCTAssertEqual(repository.refreshCalls.map(\.0), ["prayer"])
        XCTAssertEqual(repository.refreshCalls.map(\.1), ["p1"])
        XCTAssertNil(screen.refreshNotice)
        XCTAssertEqual(repository.remembered?.prayer?.id, "p2")
    }

    func testOpeningTheScreenDoesNotRefresh() async {
        let repository = FakeSpiritRepository()
        repository.pages["user"] = sampleJourney()
        let screen = SpiritualJourneyViewModel(journey: repository)
        await screen.load(userId: "user", now: istanbul(10))
        XCTAssertEqual(repository.calls.map(\.0), ["user"])
        XCTAssertTrue(repository.refreshCalls.isEmpty)
        XCTAssertEqual(screen.stops.first { $0.id == "intention" }?.heading, "Niyet")
    }

    func testRefreshFailureKeepsTheCard() async {
        let repository = FakeSpiritRepository()
        repository.pages["user"] = sampleJourney()
        repository.refreshFailure = APIFailure(status: 404, message: "Yeni içerik alınamadı.")
        let screen = SpiritualJourneyViewModel(journey: repository)
        await screen.load(userId: "user", now: istanbul(10))
        await screen.refresh(role: "intention", now: istanbul(10))
        XCTAssertEqual(screen.stops.first { $0.id == "intention" }?.heading, "Niyet")
        XCTAssertEqual(screen.refreshNotice, "Yeni içerik alınamadı.")
        XCTAssertNil(repository.remembered)
        XCTAssertEqual(screen.page?.date, dayKey(10))
    }

    func testClosedSpiritRefreshShowsTheServerMessage() async {
        let repository = FakeSpiritRepository()
        repository.pages["user"] = sampleJourney()
        repository.refreshFailure = APIFailure(status: 404, message: "İçerik yok.", code: "content_not_found")
        let screen = SpiritualJourneyViewModel(journey: repository)
        await screen.load(userId: "user", now: istanbul(10))
        await screen.refresh(role: "prayer", now: istanbul(10))
        XCTAssertEqual(screen.refreshNotice, "İçerik yok.")
        XCTAssertEqual(screen.stops.first { $0.id == "prayer" }?.heading, "Dua")
        XCTAssertNil(repository.remembered)
    }

    func testEmptyPageIsLoadedAgainTheSameDay() async {
        let repository = FakeSpiritRepository()
        let screen = SpiritualJourneyViewModel(journey: repository)
        await screen.load(userId: "user", now: istanbul(10))
        XCTAssertEqual(repository.calls.count, 1)
        XCTAssertTrue(screen.stops.allSatisfy(\.empty))
        repository.pages["user"] = sampleJourney()
        await screen.load(userId: "user", now: istanbul(10))
        XCTAssertEqual(repository.calls.count, 2)
        XCTAssertEqual(screen.stops.first { $0.id == "intention" }?.heading, "Niyet")
    }

    func testEmptyCardDoesNotCallRefresh() async {
        let repository = FakeSpiritRepository()
        repository.pages["user"] = JourneyPage(date: dayKey(10), intention: SpiritCard(id: "i1", title: "Niyet", summary: nil, body: "Niyet gövdesi", type: nil, arabicText: nil, quranVerse: nil))
        let screen = SpiritualJourneyViewModel(journey: repository)
        await screen.load(userId: "user", now: istanbul(10))
        await screen.refresh(role: "prayer", now: istanbul(10))
        XCTAssertTrue(repository.refreshCalls.isEmpty)
        XCTAssertEqual(screen.stops.first { $0.id == "intention" }?.heading, "Niyet")
        XCTAssertNil(screen.refreshNotice)
    }

    func testOpeningFavoritesShowsTheSavedList() async {
        let repository = FakeSpiritRepository()
        repository.saved = [SpiritCard(id: "p1", title: "Sabah duası", summary: "Kısa metin", body: nil, type: "dua", arabicText: nil, quranVerse: nil)]
        let screen = SpiritualJourneyViewModel(journey: repository)
        await screen.openFavorites()
        XCTAssertTrue(screen.favoritesOpen)
        XCTAssertEqual(screen.favorites.map(\.title), ["Sabah duası"])
        XCTAssertNil(screen.favoritesNotice)
    }

    func testOpeningFavoritesAgainKeepsTheLoadedList() async {
        let repository = FakeSpiritRepository()
        repository.saved = [SpiritCard(id: "p1", title: "Sabah duası", summary: "Kısa metin", body: nil, type: "dua", arabicText: nil, quranVerse: nil)]
        repository.pages["user"] = sampleJourney()
        let screen = SpiritualJourneyViewModel(journey: repository)
        await screen.load(userId: "user", now: istanbul(10))
        let loaded = repository.favoriteListCalls
        await screen.openFavorites()
        await screen.openFavorites()
        XCTAssertEqual(repository.favoriteListCalls, loaded)
        XCTAssertEqual(screen.favorites.map(\.id), ["p1"])
    }

    func testRemovingAFavoriteUpdatesTheListAndAFailureRestoresIt() async {
        let repository = FakeSpiritRepository()
        repository.saved = [SpiritCard(id: "p1", title: "Sabah duası", summary: "Kısa metin", body: nil, type: "dua", arabicText: nil, quranVerse: nil)]
        let screen = SpiritualJourneyViewModel(journey: repository)
        await screen.openFavorites()
        repository.favoriteFailure = APIFailure(status: 503, message: "Favori kaydedilemedi.")
        await screen.toggleFavorite("p1")
        XCTAssertEqual(screen.favorites.map(\.id), ["p1"])
        XCTAssertTrue(screen.savedIds.contains("p1"))
        XCTAssertEqual(screen.favoritesNotice, "Favori kaydedilemedi.")
        repository.favoriteFailure = nil
        await screen.toggleFavorite("p1")
        XCTAssertTrue(screen.favorites.isEmpty)
        XCTAssertFalse(screen.savedIds.contains("p1"))
        XCTAssertNil(screen.favoritesNotice)
    }

    func testFavoritesFailureKeepsTheScreenAndDoesNotInventRows() async {
        let repository = FakeSpiritRepository()
        repository.favoritesFailure = APIFailure(status: 503, message: "Favoriler alınamadı.")
        let screen = SpiritualJourneyViewModel(journey: repository)
        await screen.openFavorites()
        XCTAssertTrue(screen.favorites.isEmpty)
        XCTAssertEqual(screen.favoritesNotice, "Favoriler alınamadı.")
        repository.favoritesFailure = nil
        repository.saved = [SpiritCard(id: "a1", title: "Ayet", summary: nil, body: "Meal", type: "ayet", arabicText: nil, quranVerse: nil)]
        await screen.reloadFavorites()
        XCTAssertEqual(screen.favorites.map(\.title), ["Ayet"])
        XCTAssertNil(screen.favoritesNotice)
    }

    func testContentDetailKeepsTheJourneyAndShowsTheServerError() async {
        let repository = FakeSpiritRepository()
        repository.pages["user"] = sampleJourney()
        repository.contentFailure = APIFailure(status: 404, message: "İçerik yok.", code: "content_not_found")
        let screen = SpiritualJourneyViewModel(journey: repository)
        await screen.load(userId: "user", now: istanbul(10))
        await screen.loadContent("p1")
        XCTAssertNil(screen.detailNotice)
        XCTAssertEqual(screen.detail?.body, "Dua gövdesi")
        XCTAssertEqual(screen.page?.prayer?.title, "Dua")
        await screen.loadContent("missing")
        XCTAssertEqual(screen.detailNotice, "İçerik yok.")
        XCTAssertNil(screen.detail)
        XCTAssertEqual(screen.page?.prayer?.title, "Dua")
        XCTAssertEqual(repository.calls.count, 1)
    }

    func testContentDetailLoadsThePublishedItem() async {
        let repository = FakeSpiritRepository()
        repository.pages["user"] = sampleJourney()
        repository.saved = [SpiritCard(id: "r1", title: "Ayet", body: "Gövde", type: "ayet", mealSource: "Diyanet")]
        let screen = SpiritualJourneyViewModel(journey: repository)
        await screen.load(userId: "user", now: istanbul(10))
        await screen.loadContent("r1")
        XCTAssertEqual(screen.detail?.mealSource, "Diyanet")
        XCTAssertNil(screen.detailNotice)
        XCTAssertEqual(screen.page?.intention?.title, "Niyet")
    }

    func testFavoriteFailureDoesNotKeepAHeartTheServerRejected() async {
        let repository = FakeSpiritRepository()
        repository.pages["user"] = sampleJourney()
        repository.favoriteFailure = APIFailure(status: 503, message: "Favori kaydedilemedi.")
        let screen = SpiritualJourneyViewModel(journey: repository)
        await screen.load(userId: "user", now: istanbul(10))
        await screen.toggleFavorite("p1")
        XCTAssertFalse(screen.savedIds.contains("p1"))
        XCTAssertEqual(screen.favoritesNotice, "Favori kaydedilemedi.")
    }
}

final class SpiritualJourneyRepositoryTests: XCTestCase {
    func testRepositoryMapsTheJourneyAndSkipsHome() async throws {
        let transport = SpiritTransport()
        transport.handlers["GET /api/v1/content/journey"] = (Data(journeyJSON.utf8), 200)
        let repository = makeRepository(transport)
        let page = try await repository.journey(userId: "user", now: istanbul(10))
        let stops = SpiritualJourneyCopy.stops(from: page)
        XCTAssertEqual(page.week, 12)
        XCTAssertEqual(stops.first { $0.id == "reading" }?.label, "Ayet")
        XCTAssertEqual(stops.first { $0.id == "reading" }?.detail, "Meal metni")
        XCTAssertEqual(stops.first { $0.id == "reading" }?.arabic, "Arapça")
        XCTAssertEqual(stops.first { $0.id == "dhikr" }?.heading, "Zikir")
        XCTAssertEqual(stops.first { $0.id == "baby" }?.detail, "Bebek notu")
        XCTAssertFalse(transport.calls.contains { $0.contains("/api/v1/home") })
    }

    func testSameDayIsCachedAndANewDayOrUserReloads() async throws {
        let transport = SpiritTransport()
        transport.handlers["GET /api/v1/content/journey"] = (Data(journeyJSON.utf8), 200)
        let repository = makeRepository(transport)
        _ = try await repository.journey(userId: "ada", now: istanbul(10))
        _ = try await repository.journey(userId: "ada", now: istanbul(10))
        XCTAssertEqual(transport.calls.count, 1)
        _ = try await repository.journey(userId: "ada", now: istanbul(11))
        _ = try await repository.journey(userId: "berk", now: istanbul(11))
        XCTAssertEqual(transport.calls.count, 3)
    }

    func testPublishedShapeDecodesFiveCards() async throws {
        let transport = SpiritTransport()
        transport.handlers["GET /api/v1/content/journey"] = (Data(publishedJourneyJSON.utf8), 200)
        let page = try await makeRepository(transport).journey(userId: "user", now: istanbul(10))
        let stops = SpiritualJourneyCopy.stops(from: page)
        XCTAssertEqual(stops.first { $0.id == "intention" }?.detail, "Niyet metni")
        XCTAssertEqual(stops.first { $0.id == "prayer" }?.detail, "Dua metni")
        XCTAssertEqual(stops.first { $0.id == "reading" }?.label, "Ayet")
        XCTAssertEqual(stops.first { $0.id == "reading" }?.detail, "Ayet gövdesi")
        XCTAssertEqual(stops.first { $0.id == "reflection" }?.detail, "Düşünce metni")
        XCTAssertEqual(stops.first { $0.id == "baby" }?.detail, "Adım metni")
        XCTAssertFalse(stops.filter { $0.id != "dhikr" }.contains { $0.empty })
    }

    func testDecodeFailureIsNotStored() async throws {
        let transport = SpiritTransport()
        transport.handlers["GET /api/v1/content/journey"] = (Data("{".utf8), 200)
        let repository = makeRepository(transport)
        do {
            _ = try await repository.journey(userId: "ada", now: istanbul(10))
            XCTFail("Bozuk yanıt kabul edildi")
        } catch let failure as APIFailure {
            XCTAssertEqual(failure.message, SpiritualJourneyCopy.decode)
        }
        transport.handlers["GET /api/v1/content/journey"] = (Data(journeyJSON.utf8), 200)
        let page = try await repository.journey(userId: "ada", now: istanbul(10))
        XCTAssertEqual(page.intention?.title, "Niyet")
        XCTAssertEqual(transport.calls.count, 2)
    }

    func testDiskCacheSurvivesRelaunchAndAFailedResponse() async throws {
        let suite = "yonababy.journey.\(UUID().uuidString)"
        let defaults = UserDefaults(suiteName: suite)!
        defaults.removePersistentDomain(forName: suite)
        defer { defaults.removePersistentDomain(forName: suite) }
        let transport = SpiritTransport()
        transport.handlers["GET /api/v1/content/journey"] = (Data(journeyJSON.utf8), 200)
        let first = makeRepository(transport, defaults: defaults)
        _ = try await first.journey(userId: "ada", now: istanbul(10))
        XCTAssertEqual(transport.calls.count, 1)

        transport.fault = URLError(.notConnectedToInternet)
        transport.handlers["GET /api/v1/content/journey"] = (Data(#"{"date":"2026-10-10"}"#.utf8), 200)
        let second = makeRepository(transport, defaults: defaults)
        let cached = try await second.journey(userId: "ada", now: istanbul(10))
        XCTAssertEqual(cached.intention?.title, "Niyet")
        XCTAssertEqual(transport.calls.count, 1)
        do {
            _ = try await second.journey(userId: "berk", now: istanbul(10))
            XCTFail("Başka kullanıcının önbelleği okundu")
        } catch {
            XCTAssertTrue(error is URLError)
        }
        let kept = try await second.journey(userId: "ada", now: istanbul(10))
        XCTAssertEqual(kept.intention?.title, "Niyet")

        second.journeyCache.clear(userId: "ada")
        transport.fault = nil
        transport.handlers["GET /api/v1/content/journey"] = (Data(#"{"date":"2026-10-10","intention":{"id":"i9","title":"Yeni niyet","body":"Yeni"}}"#.utf8), 200)
        let third = makeRepository(transport, defaults: defaults)
        let replaced = try await third.journey(userId: "ada", now: istanbul(10))
        XCTAssertEqual(replaced.intention?.title, "Yeni niyet")
    }

    func testEmptyJourneyIsNotKeptForTheDay() async throws {
        let transport = SpiritTransport()
        transport.handlers["GET /api/v1/content/journey"] = (Data(#"{"date":"2026-10-10"}"#.utf8), 200)
        let repository = makeRepository(transport)
        let empty = try await repository.journey(userId: "ada", now: istanbul(10))
        XCTAssertNil(empty.intention)
        transport.handlers["GET /api/v1/content/journey"] = (Data(journeyJSON.utf8), 200)
        let page = try await repository.journey(userId: "ada", now: istanbul(10))
        XCTAssertEqual(page.intention?.title, "Niyet")
        XCTAssertEqual(transport.calls.count, 2)
    }

    func testEmptyResponseDoesNotReplaceAStoredDay() async throws {
        let suite = "yonababy.journey.\(UUID().uuidString)"
        let defaults = UserDefaults(suiteName: suite)!
        defaults.removePersistentDomain(forName: suite)
        defer { defaults.removePersistentDomain(forName: suite) }
        let transport = SpiritTransport()
        transport.handlers["GET /api/v1/content/journey"] = (Data(journeyJSON.utf8), 200)
        let repository = makeRepository(transport, defaults: defaults)
        _ = try await repository.journey(userId: "ada", now: istanbul(10))
        repository.remember(userId: "ada", page: JourneyPage(date: dayKey(10)), now: istanbul(10))
        let reopened = makeRepository(transport, defaults: defaults)
        let page = try await reopened.journey(userId: "ada", now: istanbul(10))
        XCTAssertEqual(page.intention?.title, "Niyet")
        XCTAssertEqual(transport.calls.count, 1)
    }

    func testConcurrentOpensShareOneRequest() async throws {
        let transport = SpiritTransport()
        let pause = SpiritPause()
        transport.pause = pause
        transport.handlers["GET /api/v1/content/journey"] = (Data(journeyJSON.utf8), 200)
        let repository = makeRepository(transport)
        let started = expectation(description: "istek başladı")
        transport.onSend = { started.fulfill() }
        let first = Task { try await repository.journey(userId: "user", now: istanbul(10)) }
        await fulfillment(of: [started], timeout: 1)
        let second = Task { try await repository.journey(userId: "user", now: istanbul(10)) }
        pause.resume()
        let left = try await first.value
        let right = try await second.value
        XCTAssertEqual(left, right)
        XCTAssertEqual(transport.calls.count, 1)
    }

    func testNetworkErrorKeepsTheCachedUserAndDoesNotShowTheOtherUser() async {
        let transport = SpiritTransport()
        transport.handlers["GET /api/v1/content/journey"] = (Data(journeyJSON.utf8), 200)
        let cache = JourneyDayCache()
        let repository = SpiritualJourneyRepository(
            api: APIClient(baseURL: APIConfiguration.fallback, transport: transport, accessToken: { "token" }),
            journeyCache: cache
        )
        let stored = try? await repository.journey(userId: "ada", now: istanbul(10))
        XCTAssertEqual(stored?.intention?.title, "Niyet")
        transport.fault = URLError(.notConnectedToInternet)
        do {
            _ = try await repository.journey(userId: "berk", now: istanbul(10))
            XCTFail("Ağ hatası başka kullanıcının yolculuğunu verdi")
        } catch {
            XCTAssertTrue(error is URLError)
        }
        XCTAssertEqual(cache.read(userId: "ada", day: dayKey(10))?.intention?.title, "Niyet")
        XCTAssertNil(cache.read(userId: "berk", day: dayKey(10)))
        let calls = transport.calls.count
        transport.fault = nil
        let again = try? await repository.journey(userId: "ada", now: istanbul(10))
        XCTAssertEqual(again?.intention?.title, "Niyet")
        XCTAssertEqual(transport.calls.count, calls)
    }

    func testRefreshWritesTheNewCardIntoTheDayCache() async throws {
        let transport = SpiritTransport()
        let path = Endpoint.journeyRefresh(role: "prayer", exclude: "p1")
        transport.handlers["GET " + path] = (Data(#"{"item":{"id":"p2","title":"Yeni dua","body":"Yeni gövde"}}"#.utf8), 200)
        let repository = makeRepository(transport)
        let item = try await repository.refresh(userId: "ada", role: "prayer", exclude: "p1")
        XCTAssertEqual(item?.title, "Yeni dua")
        var page = sampleJourney()
        page.prayer = item
        repository.remember(userId: "ada", page: page, now: istanbul(10))
        let cached = try await repository.journey(userId: "ada", now: istanbul(10))
        XCTAssertEqual(cached.prayer?.id, "p2")
        XCTAssertEqual(cached.intention?.title, "Niyet")
        XCTAssertEqual(transport.calls.filter { $0.contains("/api/v1/content/journey") && !$0.contains("refresh") }.count, 0)
    }

    func testFavoriteHistoryAndContentUseTheAndroidPaths() async throws {
        let transport = SpiritTransport()
        transport.handlers["POST /api/v1/content/p1/favorite"] = (Data("{}".utf8), 201)
        transport.handlers["DELETE /api/v1/content/p1/favorite"] = (Data("{}".utf8), 200)
        transport.handlers["GET /api/v1/content/history"] = (Data(#"{"items":[{"id":"p1","title":"Dua"}]}"#.utf8), 200)
        transport.handlers["GET /api/v1/content/p1"] = (Data(#"{"id":"p1","title":"Dua","body":"Gövde"}"#.utf8), 200)
        let repository = makeRepository(transport)
        try await repository.setFavorite(id: "p1", saved: true)
        try await repository.setFavorite(id: "p1", saved: false)
        let history = try await repository.history()
        let item = try await repository.content(id: "p1")
        XCTAssertEqual(history.map(\.title), ["Dua"])
        XCTAssertEqual(item?.body, "Gövde")
        transport.handlers["GET /api/v1/content/r1"] = (Data(#"{"id":"r1","title":"Ayet","body":"Meal","type":"ayet","mealSource":"Diyanet","surahName":"İnşirah","ayahNumber":5,"sources":[{"title":"Kur'an","organization":"Quran Foundation"}],"relatedHadiths":[{"id":"h1","title":"Hadis","collection":"Buhari","hadithNumber":"1"}],"quranVerse":{"arabicText":"Arapça","translationText":"Meal metni","chapterName":"İnşirah","verseNumber":5}}"#.utf8), 200)
        let verse = try await repository.content(id: "r1")
        XCTAssertEqual(verse?.quranVerse?.translationText, "Meal metni")
        XCTAssertEqual(verse?.sources?.first?.title, "Kur'an")
        XCTAssertEqual(verse?.relatedHadiths?.first?.id, "h1")
        XCTAssertEqual(verse?.mealSource, "Diyanet")
        XCTAssertEqual(transport.calls, [
            "POST /api/v1/content/p1/favorite",
            "DELETE /api/v1/content/p1/favorite",
            "GET /api/v1/content/history",
            "GET /api/v1/content/p1",
            "GET /api/v1/content/r1",
        ])
    }
}

private func sampleJourney() -> JourneyPage {
    JourneyPage(
        date: dayKey(10),
        week: 12,
        intention: SpiritCard(id: "i1", title: "Niyet", summary: nil, body: "Niyet gövdesi", type: nil, arabicText: nil, quranVerse: nil),
        prayer: SpiritCard(id: "p1", title: "Dua", summary: nil, body: "Dua gövdesi", type: "dua", arabicText: nil, quranVerse: nil),
        reading: SpiritCard(
            id: "r1",
            title: "Ayet",
            summary: nil,
            body: "Ayet gövdesi",
            type: "ayet",
            arabicText: nil,
            quranVerse: SpiritVerseCard(arabicText: "Arapça", translationText: "Meal metni", chapterName: nil, verseNumber: nil)
        ),
        reflection: SpiritCard(id: "f1", title: "Tefekkür", summary: "Düşünce", body: nil, type: nil, arabicText: nil, quranVerse: nil)
    )
}

private let journeyJSON = """
{"date":"2026-10-10","week":12,"intention":{"id":"i1","title":"Niyet","body":"Niyet gövdesi"},"prayer":{"id":"p1","title":"Dua","body":"Dua gövdesi"},"reading":{"id":"r1","type":"ayet","title":"Ayet","body":"Ayet gövdesi","quranVerse":{"translationText":"Meal metni","arabicText":"Arapça"}},"reflection":{"id":"f1","title":"Tefekkür","summary":"Düşünce"},"dhikr":{"id":"d1","title":"Zikir","body":"Sübhanallah"},"babyNote":"Bebek notu"}
"""

private let publishedJourneyJSON = """
{"date":"2026-10-10","week":24,"intention":{"id":"i","type":"editorial","title":"Niyet","summary":"","body":"Niyet metni","purpose":"intention","sources":[{"title":"Kaynak","url":null}],"quranVerse":null},"prayer":{"id":"p","type":"dua","title":"Dua","summary":"","body":"Dua metni","sources":[],"quranVerse":null},"reading":{"id":"r","type":"ayet","title":"Ayet","summary":"","body":"Ayet gövdesi","arabicText":"Arapça","quranVerse":null,"sources":[]},"reflection":{"id":"f","type":"hadis","title":"Düşün","summary":"","body":"Düşünce metni","sources":[],"quranVerse":null},"dhikr":{"id":"d","title":"Zikir","body":"Sübhanallah"},"babyPrompt":{"id":"b","type":"editorial","title":"Küçük adım","summary":"","body":"Adım metni","purpose":"baby_note_prompt","sources":[],"quranVerse":null},"babyNote":null}
"""

private func makeRepository(_ transport: SpiritTransport, defaults: UserDefaults? = nil) -> SpiritualJourneyRepository {
    SpiritualJourneyRepository(
        api: APIClient(baseURL: APIConfiguration.fallback, transport: transport, accessToken: { "token" }),
        journeyCache: JourneyDayCache(defaults: defaults)
    )
}

private func istanbul(_ day: Int) -> Date {
    var calendar = Calendar(identifier: .gregorian)
    calendar.timeZone = TimeZone(identifier: "Europe/Istanbul")!
    return calendar.date(from: DateComponents(year: 2026, month: 10, day: day, hour: 9))!
}

private func dayKey(_ day: Int) -> String {
    IstanbulDay.key(for: istanbul(day))
}

private final class FakeSpiritRepository: SpiritualJourneyRepositoryProtocol, @unchecked Sendable {
    var pages: [String: JourneyPage] = [:]
    var failure: Error?
    var calls: [(String, String)] = []
    var pause: SpiritPause?
    var onLoad: (@Sendable () -> Void)?
    var nextRefresh: SpiritCard?
    var refreshFailure: Error?
    var refreshCalls: [(String, String)] = []
    var remembered: JourneyPage?

    func journey(userId: String, now: Date) async throws -> JourneyPage {
        calls.append((userId, IstanbulDay.key(for: now)))
        onLoad?()
        await pause?.wait()
        if let failure { throw failure }
        return pages[userId] ?? JourneyPage(date: IstanbulDay.key(for: now))
    }

    func refresh(userId: String, role: String, exclude: String) async throws -> SpiritCard? {
        refreshCalls.append((role, exclude))
        if let refreshFailure { throw refreshFailure }
        return nextRefresh
    }

    var saved: [SpiritCard] = []
    var favoritesFailure: Error?
    var favoriteListCalls = 0

    func favorites() async throws -> [SpiritCard] {
        favoriteListCalls += 1
        if let favoritesFailure { throw favoritesFailure }
        return saved
    }

    func remember(userId: String, page: JourneyPage, now: Date) {
        remembered = page
    }

    var favoriteCalls: [(String, Bool)] = []
    var favoriteFailure: Error?
    func setFavorite(id: String, saved: Bool) async throws {
        if let favoriteFailure { throw favoriteFailure }
        favoriteCalls.append((id, saved))
    }

    func history() async throws -> [SpiritCard] { saved }
    func themes() async throws -> [SpiritTheme] { [] }
    var contentFailure: Error?
    func content(id: String) async throws -> SpiritCard? {
        if let contentFailure { throw contentFailure }
        return saved.first { $0.id == id }
    }
    func catalog() async throws -> [SpiritCard] { saved }
    func birthPreparation() async throws -> JourneyPage { JourneyPage(date: dayKey(10)) }
}

private final class SpiritPause: @unchecked Sendable {
    private var continuation: CheckedContinuation<Void, Never>?

    func wait() async {
        await withCheckedContinuation { continuation = $0 }
    }

    func resume() {
        continuation?.resume()
        continuation = nil
    }
}

private final class SpiritTransport: HTTPTransport, @unchecked Sendable {
    var calls: [String] = []
    var handlers: [String: (Data, Int)] = [:]
    var fault: Error?
    var pause: SpiritPause?
    var onSend: (@Sendable () -> Void)?

    func send(_ request: URLRequest) async throws -> (Data, HTTPURLResponse) {
        let path = request.url?.path ?? ""
        let query = request.url?.query.map { "?\($0)" } ?? ""
        calls.append((request.httpMethod ?? "GET") + " " + path + query)
        onSend?()
        await pause?.wait()
        if let fault { throw fault }
        let key = calls.last ?? ""
        let (data, status) = handlers[key] ?? (Data(), 404)
        let response = HTTPURLResponse(url: request.url!, statusCode: status, httpVersion: nil, headerFields: nil)!
        return (data, response)
    }
}
