import XCTest
@testable import Yonababy

@MainActor
final class ProfileModelTests: XCTestCase {
    func testGuestAndRegisteredAccountsStayDistinct() async {
        let repository = FakeProfileRepository()
        repository.account = ProfileAccount(id: "g1", status: "guest")
        let guest = ProfileViewModel(profile: repository)
        let guestResult = await guest.load()
        XCTAssertEqual(guestResult, .ready)
        XCTAssertTrue(guest.isGuest)
        XCTAssertFalse(guest.showsSignOut)
        XCTAssertTrue(guest.pregnancyMissing)
        XCTAssertNil(guest.account?.email)
        await guest.requestDeletion()
        XCTAssertEqual(repository.deletions, 0)

        repository.account = ProfileAccount(
            id: "u1",
            email: "ada@example.com",
            displayName: "Ada",
            status: "active",
            emailVerified: true,
            hasPassword: true
        )
        repository.pregnancy = PregnancyProfile(week: 12, day: 3, dueDate: "2026-12-01", babyName: "Nur")
        let member = ProfileViewModel(profile: repository)
        let memberResult = await member.load()
        XCTAssertEqual(memberResult, .ready)
        XCTAssertFalse(member.isGuest)
        XCTAssertTrue(member.showsSignOut)
        XCTAssertEqual(member.account?.email, "ada@example.com")
        XCTAssertEqual(member.pregnancy?.week, 12)
        XCTAssertEqual(member.pregnancy?.day, 3)
        XCTAssertFalse(member.pregnancyMissing)
    }

    func testLoadFailureKeepsTheFormEmptyAndUnauthorizedIsSeparate() async {
        let repository = FakeProfileRepository()
        repository.failure = APIFailure(status: nil, message: "ağ")
        let failed = ProfileViewModel(profile: repository)
        let failedResult = await failed.load()
        XCTAssertEqual(failedResult, .failed)
        XCTAssertNil(failed.account)
        XCTAssertNil(failed.preferences)
        XCTAssertEqual(failed.notice, ProfileCopy.sessionHeld)

        repository.failure = APIFailure(status: 401, message: "Oturum doğrulanamadı.")
        let denied = ProfileViewModel(profile: repository)
        let deniedResult = await denied.load()
        XCTAssertEqual(deniedResult, .unauthorized)
        XCTAssertNil(denied.account)
    }

    func testPreferenceSaveUsesTheServerAndFailureDoesNotFlip() async {
        let repository = FakeProfileRepository()
        repository.account = ProfileAccount(id: "u1", displayName: "Ada", status: "active")
        repository.preferences = ProfilePreferences(growth: true, spirit: true, care: true, journal: false)
        let screen = ProfileViewModel(profile: repository)
        _ = await screen.load()
        repository.failure = APIFailure(status: 400, message: "İçerik tercihleri geçersiz.")
        let saved = await screen.savePreferences(ProfilePreferences(growth: false, spirit: true, care: true, journal: true))
        XCTAssertFalse(saved)
        XCTAssertEqual(screen.preferences?.growth, true)
        XCTAssertEqual(screen.preferences?.journal, false)
        XCTAssertEqual(screen.notice, "İçerik tercihleri geçersiz.")

        repository.failure = nil
        let next = ProfilePreferences(growth: false, spirit: false, care: true, journal: true)
        let applied = await screen.savePreferences(next)
        XCTAssertTrue(applied)
        XCTAssertEqual(screen.preferences, next)
        XCTAssertEqual(repository.written?.growth, false)
        XCTAssertEqual(repository.written?.journal, true)
    }

    func testNameFailureKeepsTheDraftAndDeletionStaysARequest() async {
        let repository = FakeProfileRepository()
        repository.account = ProfileAccount(id: "u1", displayName: "Ada", status: "active")
        let screen = ProfileViewModel(profile: repository)
        _ = await screen.load()
        screen.name = String(repeating: "a", count: 81)
        let tooLong = await screen.saveName()
        XCTAssertFalse(tooLong)
        XCTAssertEqual(repository.names, 0)
        XCTAssertEqual(screen.name.count, 81)

        screen.name = "Ayşe"
        repository.failure = APIFailure(status: 400, message: "Profil bilgisi geçersiz.")
        let rejected = await screen.saveName()
        XCTAssertFalse(rejected)
        XCTAssertEqual(screen.account?.displayName, "Ada")
        XCTAssertEqual(screen.notice, "Profil bilgisi geçersiz.")

        repository.failure = nil
        repository.renamed = ProfileAccount(id: "u1", displayName: "Ayşe", status: "active")
        let renamed = await screen.saveName()
        XCTAssertTrue(renamed)
        XCTAssertEqual(screen.account?.displayName, "Ayşe")

        repository.deletion = DeletionRequest(id: "d1", status: "pending", requestedAt: "2026-10-10T00:00:00.000Z")
        await screen.requestDeletion()
        XCTAssertEqual(screen.account?.deletionRequest?.status, "pending")
        XCTAssertEqual(screen.notice, ProfileCopy.deletionSent)
        XCTAssertFalse(screen.confirmDeletion)
    }
}

final class ProfileRepositoryTests: XCTestCase {
    func testProfileReadsAndWritesMatchTheContract() async throws {
        let transport = ProfileTransport()
        transport.handlers["GET /api/v1/me"] = (Data(memberJSON.utf8), 200)
        transport.handlers["GET /api/v1/pregnancy"] = (Data(), 204)
        transport.handlers["GET /api/v1/preferences"] = (Data(#"{"growth":true,"spirit":true,"care":true,"journal":false,"spiritTheme":"huzur"}"#.utf8), 200)
        transport.handlers["PATCH /api/v1/preferences"] = (Data(#"{"growth":false,"spirit":true,"care":true,"journal":true}"#.utf8), 200)
        transport.handlers["PATCH /api/v1/users/me"] = (Data(#"{"id":"u1","email":"ada@example.com","displayName":"Ayşe","status":"active","emailVerified":true,"hasPassword":true,"hasGoogle":false}"#.utf8), 200)
        transport.handlers["DELETE /api/v1/me"] = (Data(#"{"id":"d1","status":"pending","requestedAt":"2026-10-10T00:00:00.000Z"}"#.utf8), 200)
        let repository = ProfileRepository(api: APIClient(baseURL: APIConfiguration.fallback, transport: transport, accessToken: { "token" }))
        let account = try await repository.account()
        XCTAssertEqual(account.displayName, "Ada")
        XCTAssertEqual(account.deletionRequest?.status, "pending")
        let pregnancy = try await repository.pregnancy()
        XCTAssertNil(pregnancy)
        let preferences = try await repository.preferences()
        XCTAssertEqual(preferences.journal, false)
        let body = PreferenceWrite(growth: false, spirit: true, care: true, journal: true)
        _ = try await repository.savePreferences(body)
        let encoded = String(data: try JSONEncoder().encode(body), encoding: .utf8) ?? ""
        XCTAssertFalse(encoded.contains("spiritTheme"))
        let renamed = try await repository.saveName(DisplayNameBody(displayName: "Ayşe"))
        XCTAssertEqual(renamed.displayName, "Ayşe")
        let deletion = try await repository.requestDeletion()
        XCTAssertEqual(deletion.status, "pending")
        XCTAssertFalse(transport.calls.contains { $0.contains("/api/v1/home") || $0.contains("/forum/me") })
    }
}

@MainActor
final class ProfileSessionTests: XCTestCase {
    func testLeaveClearsTokensOnlyAfterTheServerOrAnAuthFailure() async {
        let store = MemoryTokenStore()
        store.save(StoredTokens(accessToken: "access-1", refreshToken: "refresh-1"))
        let transport = ProfileTransport()
        transport.handlers["GET /api/v1/me"] = (Data(#"{"id":"u1","status":"active"}"#.utf8), 200)
        transport.handlers["POST /api/v1/auth/logout"] = (Data(), 204)
        let model = AppModel(tokens: store, baseURL: APIConfiguration.fallback, transport: transport)
        await model.restoreSession()
        await model.leave()
        XCTAssertNil(store.read())
        XCTAssertNil(model.session)
        let logout = transport.bodies["POST /api/v1/auth/logout"] ?? ""
        XCTAssertTrue(logout.contains("refresh-1"))
        XCTAssertFalse(transport.calls.contains { $0.contains("refresh-1") && $0.contains("GET") })
    }

    func testLeaveKeepsTheSessionWhenTheNetworkFails() async {
        let store = MemoryTokenStore()
        store.save(StoredTokens(accessToken: "access-1", refreshToken: "refresh-1"))
        let transport = ProfileTransport()
        transport.handlers["GET /api/v1/me"] = (Data(#"{"id":"u1","displayName":"Ada","status":"active"}"#.utf8), 200)
        let model = AppModel(tokens: store, baseURL: APIConfiguration.fallback, transport: transport)
        await model.restoreSession()
        transport.fault = URLError(.notConnectedToInternet)
        await model.leave()
        XCTAssertEqual(store.read()?.accessToken, "access-1")
        XCTAssertEqual(model.session?.userId, "u1")
        XCTAssertEqual(model.profileScreen.notice, ProfileCopy.sessionHeld)
    }
}

private let memberJSON = #"{"id":"u1","email":"ada@example.com","displayName":"Ada","status":"active","emailVerified":true,"hasPassword":true,"hasGoogle":false,"deletionRequest":{"id":"d1","status":"pending","requestedAt":"2026-10-10T00:00:00.000Z"}}"#

private final class FakeProfileRepository: ProfileRepositoryProtocol, @unchecked Sendable {
    var account = ProfileAccount(id: "u1", status: "active")
    var pregnancy: PregnancyProfile?
    var preferences = ProfilePreferences()
    var renamed: ProfileAccount?
    var deletion = DeletionRequest(id: "d1", status: "pending", requestedAt: "2026-10-10T00:00:00.000Z")
    var failure: Error?
    var written: PreferenceWrite?
    var names = 0
    var deletions = 0

    func account() async throws -> ProfileAccount {
        if let failure { throw failure }
        return self.account
    }

    func pregnancy() async throws -> PregnancyProfile? {
        if let failure { throw failure }
        return pregnancy
    }

    func preferences() async throws -> ProfilePreferences {
        if let failure { throw failure }
        return preferences
    }

    func savePreferences(_ body: PreferenceWrite) async throws -> ProfilePreferences {
        written = body
        if let failure { throw failure }
        return ProfilePreferences(growth: body.growth, spirit: body.spirit, care: body.care, journal: body.journal)
    }

    func saveName(_ body: DisplayNameBody) async throws -> ProfileAccount {
        names += 1
        if let failure { throw failure }
        return renamed ?? account
    }

    func requestDeletion() async throws -> DeletionRequest {
        deletions += 1
        if let failure { throw failure }
        return deletion
    }

    func cancelDeletion() async throws -> DeletionRequest {
        DeletionRequest(id: "d1", status: "cancelled", requestedAt: deletion.requestedAt)
    }
}

private final class ProfileTransport: HTTPTransport, @unchecked Sendable {
    var calls: [String] = []
    var bodies: [String: String] = [:]
    var handlers: [String: (Data, Int)] = [:]
    var fault: Error?

    func send(_ request: URLRequest) async throws -> (Data, HTTPURLResponse) {
        if let fault { throw fault }
        let path = request.url?.path ?? ""
        let query = request.url?.query.map { "?\($0)" } ?? ""
        let key = (request.httpMethod ?? "GET") + " " + path + query
        calls.append(key)
        if let body = request.httpBody {
            bodies[key] = String(data: body, encoding: .utf8)
        }
        let (data, status) = handlers[key] ?? (Data(), 404)
        let response = HTTPURLResponse(url: request.url!, statusCode: status, httpVersion: nil, headerFields: nil)!
        return (data, response)
    }
}
