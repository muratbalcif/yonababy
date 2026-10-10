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
    var auth: AuthRepository

    init(
        tokens: any TokenStore = KeychainTokenStore(),
        baseURL: URL = APIConfiguration.baseURL(),
        transport: any HTTPTransport = URLSessionTransport()
    ) {
        self.tokens = tokens
        let client = APIClient(baseURL: baseURL, transport: transport, accessToken: { tokens.read()?.accessToken })
        client.refreshGate.renew = {
            guard let refresh = tokens.read()?.refreshToken, !refresh.isEmpty else { return nil }
            let session = try await AuthRepository(api: client).refresh(refreshToken: refresh)
            guard tokens.save(StoredTokens(accessToken: session.accessToken, refreshToken: session.refreshToken)) == errSecSuccess else {
                return nil
            }
            return session.accessToken
        }
        let cache = JourneyDayCache()
        self.api = client
        self.home = HomeRepository(api: client, journeyCache: cache)
        self.spirit = SpiritualJourneyRepository(api: client, journeyCache: cache)
        self.journal = JournalRepository(api: client)
        self.community = CommunityRepository(api: client)
        self.profile = ProfileRepository(api: client)
        self.dhikr = DhikrRepository()
        self.babyNames = BabyNamesRepository(api: client)
        self.auth = AuthRepository(api: client)
    }
}
