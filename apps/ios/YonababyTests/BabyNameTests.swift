import XCTest
@testable import Yonababy

@MainActor
final class BabyNameModelTests: XCTestCase {
    func testTraitsLoadOnceAndFailureStaysEmpty() async {
        let repository = FakeBabyNames()
        repository.traitsList = [BabyTrait(key: "wise", name: "Bilge")]
        let screen = BabyNameListViewModel(names: repository)
        await screen.open(currentName: " Nur ")
        XCTAssertEqual(screen.currentName, "Nur")
        XCTAssertEqual(screen.traits.map(\.name), ["Bilge"])
        await screen.open(currentName: "Nur")
        XCTAssertEqual(repository.traitCalls, 1)

        screen.reset()
        repository.failure = APIFailure(status: 503, message: "alınamadı")
        await screen.open(currentName: nil)
        XCTAssertTrue(screen.traits.isEmpty)
        XCTAssertEqual(screen.error, "alınamadı")
        XCTAssertTrue(screen.names.isEmpty)
    }

    func testSearchGenderAndEmptyResult() async {
        let repository = FakeBabyNames()
        repository.traitsList = [BabyTrait(key: "loving", name: "Sevgi Dolu")]
        let screen = BabyNameListViewModel(names: repository)
        await screen.open(currentName: nil)
        screen.toggle("loving")
        XCTAssertEqual(screen.selected, ["loving"])
        await screen.selectGender("female")
        screen.searchText = "yok"
        await screen.discover()
        XCTAssertEqual(screen.names, [])
        XCTAssertEqual(screen.emptyCopy, BabyNameCopy.emptySearch)
        XCTAssertNil(screen.error)
        XCTAssertEqual(repository.queries.last?.gender, "female")
        XCTAssertEqual(repository.queries.last?.search, "yok")
        XCTAssertEqual(repository.queries.last?.traits, ["loving"])
        XCTAssertEqual(repository.queries.last?.limit, 20)
        let calls = repository.queries.count
        await screen.applySearch()
        XCTAssertEqual(repository.queries.count, calls)
    }

    func testPagingDropsDuplicatesAndLateSearchLoses() async {
        let repository = FakeBabyNames()
        repository.traitsList = [BabyTrait(key: "wise", name: "Bilge")]
        repository.pages[""] = BabyNamePage(
            items: [sampleName("a", "Aylin"), sampleName("b", "Bade")],
            nextCursor: "next",
            hasMore: true
        )
        repository.pages["next"] = BabyNamePage(
            items: [sampleName("b", "Bade"), sampleName("c", "Cemre")],
            nextCursor: nil,
            hasMore: false
        )
        let screen = BabyNameListViewModel(names: repository)
        await screen.open(currentName: nil)
        screen.toggle("wise")
        await screen.discover()
        await screen.more()
        XCTAssertEqual(screen.names.map(\.id), ["a", "b", "c"])
        XCTAssertEqual(repository.queries.map(\.limit), [20, 20])

        let pause = BabyNamePause()
        repository.pauseSearch = "ay"
        repository.pause = pause
        repository.named = ["ay": sampleName("1", "Aylin"), "el": sampleName("2", "Elif")]
        screen.searchText = "ay"
        let started = expectation(description: "eski arama")
        repository.onPage = { started.fulfill() }
        let first = Task { await screen.applySearch() }
        await fulfillment(of: [started], timeout: 1)
        repository.onPage = nil
        screen.searchText = "el"
        await screen.applySearch()
        XCTAssertEqual(screen.names.map(\.name), ["Elif"])
        pause.resume()
        await first.value
        XCTAssertEqual(screen.names.map(\.name), ["Elif"])
    }

    func testMeaningTraitsAndFavoriteFailure() async {
        let card = sampleName("1", "Elif")
        let repository = FakeBabyNames()
        let detail = BabyNameDetailViewModel(card: card, names: repository)
        XCTAssertEqual(detail.card.meaning, "ışık")
        XCTAssertEqual(detail.card.origin, "Arapça")
        XCTAssertEqual(detail.marks, ["✨ Işıltılı"])
        XCTAssertEqual(detail.genderText, "Kız")
        XCTAssertNil(BabyNameDetailViewModel(card: sampleName("2", "Boş", meaning: nil, keys: [], names: []), names: repository).card.meaning)

        repository.favoriteError = APIFailure(status: 404, message: "İsim bulunamadı.")
        await detail.toggleFavorite()
        XCTAssertFalse(detail.card.favorited)
        XCTAssertEqual(detail.notice, "İsim bulunamadı.")

        repository.favoriteError = nil
        await detail.toggleFavorite()
        XCTAssertTrue(detail.card.favorited)
    }

    func testTraitLimitAndTypedSave() async {
        let repository = FakeBabyNames()
        repository.traitsList = [
            BabyTrait(key: "wise", name: "Bilge"),
            BabyTrait(key: "brave", name: "Cesur"),
            BabyTrait(key: "free", name: "Özgür"),
            BabyTrait(key: "loving", name: "Sevgi Dolu"),
        ]
        let screen = BabyNameListViewModel(names: repository)
        await screen.open(currentName: nil)
        screen.toggle("wise")
        screen.toggle("brave")
        screen.toggle("free")
        screen.toggle("loving")
        XCTAssertEqual(screen.selected, ["wise", "brave", "free"])
        screen.type("E")
        let rejected = await screen.saveTyped()
        XCTAssertNil(rejected)
        screen.type("Elif")
        let saved = await screen.saveTyped()
        XCTAssertEqual(saved?.babyName, "Elif")
        XCTAssertEqual(screen.step, "chosen")
        XCTAssertEqual(repository.savedName, "Elif")
    }
}

final class BabyNameRepositoryTests: XCTestCase {
    func testRepositoryMapsMeaningAndKeepsAnEmptyPage() async throws {
        let transport = BabyNameTransport()
        let query = BabyNameQuery(seed: "abcdefgh", gender: "female", traits: ["bright"], search: "elif", cursor: nil)
        transport.pages = [
            (Data("""
            {"items":[{"id":"1","name":"Elif","gender":"female","origin":"Arapça","meaning":"ışık","traitKeys":["bright"],"traitNames":["Işıltılı"],"callout":"Işıltılı bir karakter çağrışımı.","favorited":false},{"id":"","name":"Yok"}],"nextCursor":null,"hasMore":false}
            """.utf8), 200),
            (Data(#"{"items":[],"nextCursor":null,"hasMore":false}"#.utf8), 200),
            (Data(#"{"message":"Sayfa imi geçersiz."}"#.utf8), 400),
        ]
        transport.traits = (Data(#"{"items":[{"key":"bright","name":"Işıltılı"},{"key":"","name":""}]}"#.utf8), 200)
        let repository = BabyNamesRepository(api: APIClient(baseURL: URL(string: "https://api.yonababy.com")!, transport: transport, accessToken: { "token" }))
        let traits = try await repository.traits()
        XCTAssertEqual(traits.map(\.key), ["bright"])
        let page = try await repository.names(query)
        XCTAssertEqual(page.items.map(\.name), ["Elif"])
        XCTAssertEqual(page.items.first?.meaning, "ışık")
        XCTAssertEqual(page.items.first?.traitNames, ["Işıltılı"])
        XCTAssertFalse(page.hasMore)
        XCTAssertTrue(transport.calls.contains { $0.contains("limit=20") && $0.contains("gender=female") && $0.contains("search=elif") && $0.contains("traits=bright") })

        let empty = try await repository.names(query)
        XCTAssertTrue(empty.items.isEmpty)

        do {
            _ = try await repository.names(query)
            XCTFail("hata beklenirdi")
        } catch let failure as APIFailure {
            XCTAssertEqual(failure.message, "Sayfa imi geçersiz.")
        }
    }
}

private func sampleName(
    _ id: String,
    _ name: String,
    meaning: String? = "ışık",
    keys: [String] = ["bright"],
    names: [String] = ["Işıltılı"]
) -> BabyNameCard {
    BabyNameCard(
        id: id,
        name: name,
        gender: "female",
        origin: meaning == nil ? nil : "Arapça",
        meaning: meaning,
        traitKeys: keys,
        traitNames: names,
        callout: meaning == nil ? nil : "Işıltılı bir karakter çağrışımı."
    )
}

private final class FakeBabyNames: BabyNamesRepositoryProtocol, @unchecked Sendable {
    var traitsList: [BabyTrait] = []
    var traitCalls = 0
    var pages: [String: BabyNamePage] = [:]
    var named: [String: BabyNameCard] = [:]
    var queries: [BabyNameQuery] = []
    var failure: Error?
    var favoriteError: Error?
    var pauseSearch: String?
    var pause: BabyNamePause?
    var onPage: (@Sendable () -> Void)?
    var savedName: String?

    func traits() async throws -> [BabyTrait] {
        traitCalls += 1
        if let failure { throw failure }
        return traitsList
    }

    func names(_ query: BabyNameQuery) async throws -> BabyNamePage {
        queries.append(query)
        onPage?()
        if query.search == pauseSearch {
            await pause?.wait()
        }
        if let failure { throw failure }
        if let card = named[query.search] {
            return BabyNamePage(items: [card], nextCursor: nil, hasMore: false)
        }
        return pages[query.cursor ?? ""] ?? BabyNamePage(items: [], nextCursor: nil, hasMore: false)
    }

    func favorite(id: String, favorite: Bool) async throws -> Bool {
        if let favoriteError { throw favoriteError }
        return favorite
    }

    func save(name: String) async throws -> PregnancyProfile {
        savedName = name
        return PregnancyProfile(week: 12, day: 1, babyName: name)
    }
}

private final class BabyNamePause: @unchecked Sendable {
    private var continuation: CheckedContinuation<Void, Never>?

    func wait() async {
        await withCheckedContinuation { continuation = $0 }
    }

    func resume() {
        continuation?.resume()
        continuation = nil
    }
}

private final class BabyNameTransport: HTTPTransport, @unchecked Sendable {
    var calls: [String] = []
    var pages: [(Data, Int)] = []
    var traits: (Data, Int) = (Data(), 404)

    func send(_ request: URLRequest) async throws -> (Data, HTTPURLResponse) {
        let path = request.url?.path ?? ""
        let query = request.url?.query.map { "?\($0)" } ?? ""
        calls.append((request.httpMethod ?? "GET") + " " + path + query)
        let payload: (Data, Int)
        if path.hasSuffix("/traits") {
            payload = traits
        } else if pages.isEmpty {
            payload = (Data(), 404)
        } else {
            payload = pages.removeFirst()
        }
        let response = HTTPURLResponse(url: request.url ?? URL(string: "https://api.yonababy.com")!, statusCode: payload.1, httpVersion: nil, headerFields: nil)!
        return (payload.0, response)
    }
}
