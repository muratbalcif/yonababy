import Foundation

struct DependencyContainer {
    var tokens: any TokenStore
    var api: APIClient
    var home: HomeRepository
    var spirit: SpiritualJourneyRepository
    var journal: JournalRepository
    var community: CommunityRepository
    var profile: ProfileRepository
    var dhikr: DhikrRepository
    var babyNames: BabyNamesRepository
    var hospitalBag: HospitalBagRepository
    var prenatal: PrenatalRepository
    var guide: GuideRepository
    var auth: AuthRepository

    init(
        tokens: any TokenStore = KeychainTokenStore(),
        baseURL: URL = APIConfiguration.baseURL(),
        transport: any HTTPTransport = URLSessionTransport()
    ) {
        self.tokens = tokens
        let authClient = APIClient(baseURL: baseURL, transport: transport, accessToken: { tokens.read()?.accessToken })
        let gate = RefreshGate(currentTokens: { tokens.read() }) { sessionID in
            guard let previous = tokens.read(), previous.sessionID == sessionID else { throw CancellationError() }
            let session = try await AuthRepository(api: authClient).refresh(refreshToken: previous.refreshToken)
            let rotated = StoredTokens(accessToken: session.accessToken, refreshToken: session.refreshToken, sessionID: previous.sessionID)
            guard tokens.rotate(rotated, matching: previous) else { throw CancellationError() }
            return session.accessToken
        }
        let client = APIClient(baseURL: baseURL, transport: transport, accessToken: { tokens.read()?.accessToken }, refreshGate: gate, sessionTokens: { tokens.read() })
        let cache = JourneyDayCache(defaults: .standard)
        self.api = client
        self.home = HomeRepository(api: client, journeyCache: cache)
        self.spirit = SpiritualJourneyRepository(api: client, journeyCache: cache)
        self.journal = JournalRepository(api: client)
        self.community = CommunityRepository(api: client)
        self.profile = ProfileRepository(api: client)
        self.dhikr = DhikrRepository()
        self.babyNames = BabyNamesRepository(api: client)
        self.hospitalBag = HospitalBagRepository(api: client)
        self.prenatal = PrenatalRepository(api: client)
        self.guide = GuideRepository(api: client)
        self.auth = AuthRepository(api: client)
    }
}

