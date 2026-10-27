import XCTest
@testable import Yonababy

@MainActor
final class AdsPolicyTests: XCTestCase {
    override func tearDown() {
        AdsSettingsBook.reset()
        super.tearDown()
    }

    func testInterstitialOpensOnEveryFourthSession() {
        var count = 0
        var shown: [Int] = []
        for index in 0..<8 {
            let step = AdsPolicy.recordAppSession(count: count)
            count = step.count
            if step.show { shown.append(index + 1) }
        }
        XCTAssertEqual(shown, [4, 8])
        XCTAssertEqual(count, 0)
    }

    func testSameSessionDoesNotCountTwice() {
        let first = AdsPolicy.recordAppSession(count: 0)
        let again = AdsPolicy.recordAppSession(count: first.count, alreadyRecorded: true)
        XCTAssertFalse(again.counted)
        XCTAssertEqual(again.count, 1)
        XCTAssertFalse(again.show)
    }

    func testShortBackgroundDoesNotOpenASession() {
        let now = Date(timeIntervalSince1970: 1_000_000)
        XCTAssertFalse(AdsPolicy.isNewAppSession(coldStart: false, backgroundAt: now, now: now.addingTimeInterval(10)))
        XCTAssertFalse(AdsPolicy.isNewAppSession(coldStart: false, backgroundAt: nil, now: now))
        XCTAssertTrue(AdsPolicy.isNewAppSession(coldStart: true, backgroundAt: now, now: now.addingTimeInterval(10)))
        XCTAssertTrue(AdsPolicy.isNewAppSession(coldStart: false, backgroundAt: now, now: now.addingTimeInterval(AdsPolicy.sessionTimeout)))
    }

    func testFourthSessionWithoutAReadyAdDoesNotShow() {
        let step = AdsPolicy.recordAppSession(count: 3)
        XCTAssertTrue(step.show)
        XCTAssertEqual(step.count, 0)
        XCTAssertFalse(AdsPolicy.interstitialReady(due: step.show, adsOn: true, adReady: false))
        XCTAssertFalse(AdsPolicy.interstitialReady(due: step.show, adsOn: false, adReady: true))
        XCTAssertTrue(AdsPolicy.interstitialReady(due: step.show, adsOn: true, adReady: true))
    }

    func testTopicAndReplyCountersStaySeparate() {
        let topic = AdsPolicy.advanceAction(count: 1, every: AdsPolicy.topicRewardedEvery, adsOn: true, rewarded: false)
        let reply = AdsPolicy.advanceAction(count: 0, every: AdsPolicy.replyRewardedEvery, adsOn: true, rewarded: false)
        XCTAssertEqual(topic, 2)
        XCTAssertEqual(reply, 1)
        XCTAssertEqual(AdsPolicy.previewAction(count: 2, every: AdsPolicy.topicRewardedEvery, adsOn: true), .rewarded)
        XCTAssertEqual(AdsPolicy.previewAction(count: 1, every: AdsPolicy.replyRewardedEvery, adsOn: true), .allow)
    }

    func testPremiumAndMissingConsentBlockAds() {
        XCTAssertFalse(AdsPolicy.allows(premium: true, age: .adult, consent: .obtained, permitted: true, initialized: true))
        XCTAssertFalse(AdsPolicy.canShow(premium: false, age: .minor, consent: .obtained, permitted: true))
        XCTAssertFalse(AdsPolicy.canShow(premium: false, age: .unknown, consent: .notRequired, permitted: true))
        XCTAssertFalse(AdsPolicy.canShow(premium: false, age: .adult, consent: .unknown, permitted: false))
        XCTAssertFalse(AdsPolicy.canShow(premium: false, age: .adult, consent: .required, permitted: false))
        XCTAssertEqual(AdsPolicy.previewAction(count: 2, every: AdsPolicy.topicRewardedEvery, adsOn: false), .allow)
        XCTAssertTrue(AdsPolicy.canShow(premium: false, age: .adult, consent: .obtained, permitted: true))
        XCTAssertTrue(AdsPolicy.canShow(premium: false, age: .adult, consent: .notRequired, permitted: true))
    }

    func testNativeSlotsMatchAndroid() {
        XCTAssertEqual((0..<9).filter { AdsPolicy.forumBannerAfter(index: $0) }, [2, 5, 8])
        XCTAssertFalse(AdsPolicy.forumBannerAfter(index: 1))
        XCTAssertTrue(AdsPolicy.nativeAfterCard(shown: 2, placement: "home"))
        XCTAssertTrue(AdsPolicy.nativeAfterCard(shown: 2, placement: "spiritual"))
        XCTAssertTrue(AdsPolicy.nativeAfterCard(shown: 2, placement: "baby"))
        XCTAssertFalse(AdsPolicy.nativeAfterCard(shown: 1, placement: "home"))
        XCTAssertFalse(AdsPolicy.nativeAfterCard(shown: 3, placement: "baby"))
    }

    func testNativePositionFollowsTheSharedSetting() {
        for position in [2, 3, 4] {
            AdsSettingsBook.replace(AdsSettings(homeNativePosition: position, spiritualNativePosition: position, babyNativePosition: position))
            XCTAssertTrue(AdsPolicy.nativeAfterCard(shown: position, placement: "home"))
            XCTAssertFalse(AdsPolicy.nativeAfterCard(shown: position - 1, placement: "home"))
            XCTAssertEqual(AdsPolicy.nativeAfterCard(shown: 2, placement: "baby"), position == 2)
        }
        AdsSettingsBook.replace(AdsSettings(interstitialEvery: 0, topicRewardedEvery: 0, homeNativePosition: 0, spiritualNativePosition: 0, babyNativePosition: 0, forumBannerEvery: 0))
        XCTAssertFalse(AdsPolicy.nativeAfterCard(shown: 2, placement: "home"))
        XCTAssertFalse(AdsPolicy.forumBannerAfter(index: 2))
        let step = AdsPolicy.recordAppSession(count: 3)
        XCTAssertFalse(step.show)
        XCTAssertFalse(step.counted)
        XCTAssertEqual(AdsPolicy.previewAction(count: 2, every: AdsPolicy.topicRewardedEvery, adsOn: true), .allow)
        XCTAssertEqual(AdsPolicy.advanceAction(count: 2, every: AdsPolicy.topicRewardedEvery, adsOn: true, rewarded: false), 2)
        AdsSettingsBook.reset()
    }

    func testInvalidSettingsFallBackAndAFailedRefreshKeepsTheCache() async {
        let sanitized = AdsSettings.decode(#"{"enabled":false,"homeNativePosition":80,"forumBannerEvery":0,"sessionTimeout":10,"interstitialEvery":4}"#)
        XCTAssertFalse(sanitized.enabled)
        XCTAssertEqual(sanitized.homeNativePosition, 2)
        XCTAssertEqual(sanitized.forumBannerEvery, 0)
        XCTAssertEqual(sanitized.sessionTimeout, 300)
        var cache = AdsSettings(homeNativePosition: 4).encoded()
        var calls = 0
        let sync = AdsSettingsSync(readCache: { cache }, writeCache: { cache = $0 }, fetch: {
            calls += 1
            return nil
        })
        sync.restore()
        let first = await sync.refresh(force: false)
        let second = await sync.refresh(force: false)
        XCTAssertFalse(first)
        XCTAssertFalse(second)
        XCTAssertEqual(calls, 1)
        XCTAssertEqual(AdsSettingsBook.current.homeNativePosition, 4)
        AdsSettingsBook.replace(AdsSettings(enabled: false))
        XCTAssertFalse(AdsPolicy.canShow(premium: false, age: .adult, consent: .obtained, permitted: true))
        XCTAssertFalse(AdsPolicy.canShow(premium: true, age: .adult, consent: .obtained, permitted: true))
        AdsSettingsBook.reset()
    }

    func testOpeningTheSameScreenDoesNotRequestSettingsAgain() async {
        var calls = 0
        let sync = AdsSettingsSync(readCache: { nil }, writeCache: { _ in }, fetch: {
            calls += 1
            return AdsSettings(homeNativePosition: 3)
        })
        let changed = await sync.refresh(force: false)
        let again = await sync.refresh(force: false)
        XCTAssertTrue(changed)
        XCTAssertFalse(again)
        XCTAssertEqual(calls, 1)
        XCTAssertEqual(AdsSettingsBook.current.homeNativePosition, 3)
        AdsSettingsBook.reset()
    }

    func testLogoutKeepsUserCountersSeparateFromTheSessionClock() {
        XCTAssertTrue(AdsPolicy.userScopedKey("ads.guest-1.topic", userId: "guest-1"))
        XCTAssertFalse(AdsPolicy.userScopedKey(AdCountKey.background, userId: "guest-1"))
        XCTAssertFalse(AdsPolicy.userScopedKey("ads.other.topic", userId: "guest-1"))
    }

    func testReleaseWithoutUnitIDsDoesNotStartTheSDK() {
        let missing = AdConfiguration(appID: "", banner: "", interstitial: "", rewarded: "", native: "", usesTestUnits: false)
        XCTAssertFalse(missing.unitsReady)
        XCTAssertFalse(missing.canStartSDK)
        let testAppOnly = AdConfiguration(appID: AdTestUnits.app, banner: "real", interstitial: "real", rewarded: "real", native: "real", usesTestUnits: false)
        XCTAssertFalse(testAppOnly.canStartSDK)
    }

    func testNativeUnitsFollowThePageAndUnknownPagesUseHome() {
        let configuration = AdConfiguration.release
        XCTAssertEqual(configuration.nativeUnitID(for: "home"), AdReleaseUnits.homeNative)
        XCTAssertEqual(configuration.nativeUnitID(for: "baby"), AdReleaseUnits.babyDevelopNative)
        XCTAssertEqual(configuration.nativeUnitID(for: "spiritual"), AdReleaseUnits.spiritualNative)
        XCTAssertEqual(configuration.nativeUnitID(for: "forum"), AdReleaseUnits.forumNative)
        XCTAssertEqual(configuration.nativeUnitID(for: "unknown"), AdReleaseUnits.homeNative)
        XCTAssertEqual(configuration.banner, AdReleaseUnits.banner)
        XCTAssertEqual(configuration.interstitial, AdReleaseUnits.interstitial)
        XCTAssertEqual(configuration.rewarded, AdReleaseUnits.rewarded)
    }

    func testDebugUsesTestNativeUnitsOnEveryPage() {
        for page in ["home", "baby", "spiritual", "forum", "unknown"] {
            XCTAssertEqual(AdConfiguration.current.nativeUnitID(for: page), AdTestUnits.native)
        }
    }

    func testMissingPageUnitMakesReleaseConfigurationUnready() {
        var configuration = AdConfiguration.release
        XCTAssertTrue(configuration.unitsReady)
        configuration.nativeUnits["spiritual"] = ""
        XCTAssertFalse(configuration.unitsReady)
    }
}

@MainActor
final class AdManagerTests: XCTestCase {
    func testForegroundRetriesConsentWhenTheInitialHostWasNotReady() async {
        let consent = ScriptConsent(AdConsentSnapshot(status: .unknown, permitted: false, privacyOptions: false, retry: true))
        let ads = AdManager(store: MemoryAdCounts(), client: ScriptFullScreen(interstitialReady: false, rewardedReady: false), consent: consent, configuration: .current)
        ads.bind(userId: "user")
        ads.markNavigationReady()
        await ads.waitForConsent()
        XCTAssertFalse(ads.nativeVisible)
        consent.snapshot = AdConsentSnapshot(status: .notRequired, permitted: true, privacyOptions: false)
        ads.scene(active: true, now: Date())
        await ads.waitForConsent()
        XCTAssertTrue(ads.nativeVisible)
    }

    func testManagerPassesTheRequestedPageToUnitSelection() {
        var configuration = AdConfiguration.current
        configuration.nativeUnits = ["home": "home-unit", "spiritual": "spiritual-unit"]
        let ads = readyAds(client: ScriptFullScreen(interstitialReady: false, rewardedReady: false), configuration: configuration)
        XCTAssertEqual(ads.nativeUnitID(for: "home"), "home-unit")
        XCTAssertEqual(ads.nativeUnitID(for: "spiritual"), "spiritual-unit")
        XCTAssertEqual(ads.nativeUnitID(for: "unknown"), configuration.native)
    }

    func testMissingConfigurationKeepsTheAppAdFree() async {
        let client = ScriptFullScreen(interstitialReady: true, rewardedReady: true)
        let ads = readyAds(client: client, configuration: AdConfiguration(appID: "", banner: "", interstitial: "", rewarded: "", native: "", usesTestUnits: false))
        ads.bind(userId: "user")
        ads.markNavigationReady()
        await ads.waitForConsent()
        XCTAssertFalse(ads.bannerVisible)
        XCTAssertFalse(ads.nativeVisible)
        XCTAssertFalse(ads.topicNeedsAd())
        let reward = await ads.watchReward()
        XCTAssertEqual(reward, .unavailable)
        XCTAssertEqual(client.shownInterstitials, 0)
    }

    func testBannerAppearsOnlyAfterConsentAndInitialization() async {
        let ads = readyAds(client: ScriptFullScreen(interstitialReady: false, rewardedReady: false))
        XCTAssertFalse(ads.bannerVisible)
        ads.bind(userId: "user")
        ads.markNavigationReady()
        await ads.waitForConsent()
        XCTAssertTrue(ads.bannerVisible)
        ads.setPremium(true)
        XCTAssertFalse(ads.bannerVisible)
    }

    func testInterstitialShowsOnTheFourthSessionOnly() async {
        let client = ScriptFullScreen(interstitialReady: true, rewardedReady: false)
        let ads = readyAds(client: client)
        let start = Date(timeIntervalSince1970: 1_000_000)
        ads.bind(userId: "user")
        ads.markNavigationReady()
        await ads.waitForConsent()
        XCTAssertEqual(client.shownInterstitials, 0)
        ads.scene(active: false, now: start)
        ads.scene(active: true, now: start.addingTimeInterval(AdsPolicy.sessionTimeout))
        XCTAssertEqual(client.shownInterstitials, 0)
        ads.scene(active: false, now: start.addingTimeInterval(AdsPolicy.sessionTimeout))
        ads.scene(active: true, now: start.addingTimeInterval(AdsPolicy.sessionTimeout * 2))
        XCTAssertEqual(client.shownInterstitials, 0)
        ads.scene(active: false, now: start.addingTimeInterval(AdsPolicy.sessionTimeout * 2))
        ads.scene(active: true, now: start.addingTimeInterval(AdsPolicy.sessionTimeout * 3))
        await ads.waitForPresentation()
        XCTAssertEqual(client.shownInterstitials, 1)
    }

    func testSameReturnDoesNotShowAnotherInterstitial() async {
        let client = ScriptFullScreen(interstitialReady: true, rewardedReady: false)
        let store = MemoryAdCounts()
        store.setCount("user", "interstitial", 3)
        let ads = readyAds(client: client, store: store)
        let start = Date(timeIntervalSince1970: 1_000_000)
        ads.bind(userId: "user")
        ads.markNavigationReady()
        await ads.waitForConsent()
        await ads.waitForPresentation()
        XCTAssertEqual(client.shownInterstitials, 1)
        ads.scene(active: false, now: start)
        ads.scene(active: true, now: start.addingTimeInterval(10))
        XCTAssertEqual(client.shownInterstitials, 1)
    }

    func testUnloadedInterstitialLeavesNavigationMoving() async {
        let client = ScriptFullScreen(interstitialReady: false, rewardedReady: false)
        let store = MemoryAdCounts()
        store.setCount("user", "interstitial", 3)
        let ads = readyAds(client: client, store: store)
        ads.bind(userId: "user")
        ads.markNavigationReady()
        await ads.waitForConsent()
        XCTAssertEqual(client.shownInterstitials, 0)
        XCTAssertEqual(store.count("user", "interstitial"), 0)
        XCTAssertTrue(ads.bannerVisible)
    }

    func testOnboardingDoesNotRecordASession() async {
        let client = ScriptFullScreen(interstitialReady: true, rewardedReady: false)
        let store = MemoryAdCounts()
        let ads = readyAds(client: client, store: store)
        ads.bind(userId: "user")
        ads.scene(active: true, now: Date())
        XCTAssertEqual(client.shownInterstitials, 0)
        XCTAssertEqual(store.count("user", "interstitial"), 0)
    }

    func testRewardIsGrantedOnlyAfterTheEarnedCallback() async {
        let client = ScriptFullScreen(interstitialReady: false, rewardedReady: true, rewards: [.dismissed, .earned])
        let ads = readyAds(client: client)
        ads.bind(userId: "user")
        ads.markNavigationReady()
        await ads.waitForConsent()
        ads.finishTopic(rewarded: false)
        ads.finishTopic(rewarded: false)
        XCTAssertTrue(ads.topicNeedsAd())
        let dismissed = await ads.watchReward()
        XCTAssertEqual(dismissed, .dismissed)
        XCTAssertTrue(ads.topicNeedsAd())
        let earned = await ads.watchReward()
        XCTAssertEqual(earned, .earned)
        ads.finishTopic(rewarded: true)
        XCTAssertFalse(ads.topicNeedsAd())
    }

    func testUnavailableRewardDoesNotReportEarned() async {
        let client = ScriptFullScreen(interstitialReady: false, rewardedReady: false)
        let ads = readyAds(client: client)
        ads.bind(userId: "user")
        ads.markNavigationReady()
        await ads.waitForConsent()
        let first = await ads.watchReward()
        let second = await ads.watchReward()
        XCTAssertEqual(first, .unavailable)
        XCTAssertNotEqual(second, .earned)
    }

    func testComposerDoesNotPostTwiceForOneReward() async {
        let client = ScriptFullScreen(interstitialReady: false, rewardedReady: true, rewards: [.earned, .earned])
        let ads = readyAds(client: client)
        ads.bind(userId: "guest-1")
        ads.markNavigationReady()
        await ads.waitForConsent()
        let community = RewardCommunity()
        let composer = TopicComposerViewModel(community: community, ads: ads)
        composer.categoryId = "c1"
        composer.title = "Uyku"
        composer.body = "Bugün yoruldum"
        for _ in 0..<2 {
            let topic = await composer.save()
            XCTAssertNotNil(topic)
        }
        let held = await composer.save()
        XCTAssertNil(held)
        XCTAssertTrue(composer.rewardPrompt)
        XCTAssertEqual(community.created, 2)
        let skipped = await composer.confirmReward()
        XCTAssertNotNil(skipped)
        XCTAssertEqual(community.created, 3)
        let extra = await composer.confirmReward()
        XCTAssertNil(extra)
        XCTAssertEqual(community.created, 3)
    }

    func testGuestAndRegisteredCountersDoNotCross() async {
        let ads = readyAds(client: ScriptFullScreen(interstitialReady: false, rewardedReady: false))
        ads.bind(userId: "guest")
        ads.markNavigationReady()
        await ads.waitForConsent()
        ads.finishTopic(rewarded: false)
        ads.finishTopic(rewarded: false)
        XCTAssertTrue(ads.topicNeedsAd())
        ads.bind(userId: "registered")
        XCTAssertFalse(ads.topicNeedsAd())
    }

    func testClosedConsentDoesNotChangeTheScreenFlow() async {
        let ads = readyAds(
            client: ScriptFullScreen(interstitialReady: true, rewardedReady: true),
            consent: AdConsentSnapshot(status: .required, permitted: false, privacyOptions: true)
        )
        ads.bind(userId: "user")
        ads.markNavigationReady()
        await ads.waitForConsent()
        XCTAssertFalse(ads.bannerVisible)
        XCTAssertFalse(ads.topicNeedsAd())
        XCTAssertTrue(ads.privacyOptions)
    }
}

@MainActor
private func readyAds(
    client: ScriptFullScreen,
    consent: AdConsentSnapshot = AdConsentSnapshot(status: .notRequired, permitted: true, privacyOptions: false),
    store: MemoryAdCounts? = nil,
    configuration: AdConfiguration = AdConfiguration(
        appID: AdTestUnits.app,
        banner: AdTestUnits.banner,
        interstitial: AdTestUnits.interstitial,
        rewarded: AdTestUnits.rewarded,
        native: AdTestUnits.native,
        usesTestUnits: true
    )
) -> AdManager {
    AdManager(store: store ?? MemoryAdCounts(), client: client, consent: ScriptConsent(consent), configuration: configuration)
}

@MainActor
private final class ScriptFullScreen: FullScreenAdClient {
    var interstitialReady: Bool
    var rewardedReady: Bool
    var shownInterstitials = 0
    var rewards: [AdRewardResult]

    init(interstitialReady: Bool, rewardedReady: Bool, rewards: [AdRewardResult] = []) {
        self.interstitialReady = interstitialReady
        self.rewardedReady = rewardedReady
        self.rewards = rewards
    }

    func preload() {}

    func showInterstitial() async -> Bool {
        shownInterstitials += 1
        return true
    }

    func showRewarded() async -> AdRewardResult {
        rewards.isEmpty ? .unavailable : rewards.removeFirst()
    }
}

@MainActor
private final class ScriptConsent: AdConsentClient {
    var snapshot: AdConsentSnapshot
    init(_ snapshot: AdConsentSnapshot) { self.snapshot = snapshot }
    func refresh() async -> AdConsentSnapshot { snapshot }
    func showPrivacy() async -> AdConsentSnapshot { snapshot }
}

private struct RewardStubError: Error {}

private final class RewardCommunity: CommunityRepositoryProtocol, @unchecked Sendable {
    var created = 0

    func createTopic(_ body: ForumTopicBody) async throws -> ForumTopic {
        created += 1
        return ForumTopic(id: "t\(created)", title: body.title, body: body.body)
    }

    func createReply(topicId: String, body: ForumReplyBody) async throws -> ForumReply {
        ForumReply(id: "r1", body: body.body)
    }

    func categories() async throws -> ForumCatalog { throw RewardStubError() }
    func topics(page: Int, categoryId: String?, sort: String, query: String?) async throws -> ForumTopicPage { throw RewardStubError() }
    func following(page: Int, query: String?) async throws -> ForumTopicPage { throw RewardStubError() }
    func topic(id: String, page: Int) async throws -> ForumTopicDetail { throw RewardStubError() }
    func replies(topicId: String, page: Int) async throws -> ForumReplyPage { throw RewardStubError() }
    func updateTopic(id: String, body: ForumTopicPatch) async throws -> ForumTopic { throw RewardStubError() }
    func deleteTopic(id: String) async throws { throw RewardStubError() }
    func updateReply(id: String, body: ForumReplyBody) async throws -> ForumReply { throw RewardStubError() }
    func deleteReply(id: String) async throws { throw RewardStubError() }
    func like(_ body: ForumTargetBody) async throws -> ForumLikeResult { throw RewardStubError() }
    func unlike(_ body: ForumTargetBody) async throws -> ForumLikeResult { throw RewardStubError() }
    func report(_ body: ForumReportBody) async throws -> ForumReportResult { throw RewardStubError() }
    func follow(topicId: String) async throws -> ForumFollowResult { throw RewardStubError() }
    func unfollow(topicId: String) async throws -> ForumFollowResult { throw RewardStubError() }
    func profile() async throws -> ForumSelf { throw RewardStubError() }
    func ownPosts() async throws -> ForumSelf { throw RewardStubError() }
    func saveNickname(_ body: ForumNicknameBody) async throws -> ForumSelf { throw RewardStubError() }
}
