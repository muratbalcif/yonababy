import Foundation
import Observation

@MainActor
protocol AdServing: AnyObject {
    var bannerVisible: Bool { get }
    var nativeVisible: Bool { get }
    var privacyOptions: Bool { get }
    var bannerUnitID: String { get }
    func nativeUnitID(for placement: String) -> String
    func bind(userId: String)
    func markNavigationReady()
    func scene(active: Bool, now: Date)
    func topicNeedsAd() -> Bool
    func replyNeedsAd() -> Bool
    func finishTopic(rewarded: Bool)
    func finishReply(rewarded: Bool)
    func watchReward() async -> AdRewardResult
    func watchPhotoReward(customData: String) async -> AdRewardResult
    func showPrivacyOptions() async
}

@MainActor
protocol AdCountStoring: AnyObject {
    func count(_ userId: String, _ name: String) -> Int
    func setCount(_ userId: String, _ name: String, _ value: Int)
    func backgroundAt() -> Date?
    func setBackground(_ date: Date)
}

@MainActor
protocol FullScreenAdClient: AnyObject {
    var interstitialReady: Bool { get }
    var rewardedReady: Bool { get }
    func preload()
    func showInterstitial() async -> Bool
    func showRewarded() async -> AdRewardResult
    func showRewarded(customData: String, userId: String) async -> AdRewardResult
}

extension FullScreenAdClient {
    func showRewarded(customData: String, userId: String) async -> AdRewardResult {
        await showRewarded()
    }
}

@MainActor
protocol AdConsentClient: AnyObject {
    func refresh() async -> AdConsentSnapshot
    func showPrivacy() async -> AdConsentSnapshot
}

struct AdConsentSnapshot: Equatable {
    var status: AdConsent
    var permitted: Bool
    var privacyOptions: Bool
    var retry = false
}

@MainActor
final class MemoryAdCounts: AdCountStoring {
    var values: [String: Int] = [:]
    var background: Date?

    func count(_ userId: String, _ name: String) -> Int {
        values[AdCountKey.make(userId: userId, name: name)] ?? 0
    }

    func setCount(_ userId: String, _ name: String, _ value: Int) {
        values[AdCountKey.make(userId: userId, name: name)] = value
    }

    func backgroundAt() -> Date? { background }

    func setBackground(_ date: Date) { background = date }
}

@MainActor
final class DefaultsAdCounts: AdCountStoring {
    private let defaults: UserDefaults

    init(defaults: UserDefaults = .standard) {
        self.defaults = defaults
    }

    func count(_ userId: String, _ name: String) -> Int {
        defaults.integer(forKey: AdCountKey.make(userId: userId, name: name))
    }

    func setCount(_ userId: String, _ name: String, _ value: Int) {
        defaults.set(value, forKey: AdCountKey.make(userId: userId, name: name))
    }

    func backgroundAt() -> Date? {
        let raw = defaults.double(forKey: AdCountKey.background)
        return raw > 0 ? Date(timeIntervalSince1970: raw) : nil
    }

    func setBackground(_ date: Date) {
        defaults.set(date.timeIntervalSince1970, forKey: AdCountKey.background)
    }
}

enum AdCountKey {
    static let background = "ads.session.backgroundAt"

    static func make(userId: String, name: String) -> String {
        "ads.\(userId).\(name)"
    }
}

@MainActor
final class UnavailableAdClient: FullScreenAdClient {
    var interstitialReady: Bool { false }
    var rewardedReady: Bool { false }
    func preload() {}
    func showInterstitial() async -> Bool { false }
    func showRewarded() async -> AdRewardResult { .unavailable }

    func showRewarded(customData: String, userId: String) async -> AdRewardResult {
        await showRewarded()
    }
}

@MainActor
final class ClosedConsentClient: AdConsentClient {
    func refresh() async -> AdConsentSnapshot {
        AdConsentSnapshot(status: .unknown, permitted: false, privacyOptions: false)
    }

    func showPrivacy() async -> AdConsentSnapshot {
        await refresh()
    }
}

@MainActor
@Observable
final class QuietAds: AdServing {
    var bannerVisible: Bool { false }
    var nativeVisible: Bool { false }
    var privacyOptions: Bool { false }
    var bannerUnitID: String { "" }
    func nativeUnitID(for placement: String) -> String { "" }
    func bind(userId: String) {}
    func markNavigationReady() {}
    func scene(active: Bool, now: Date) {}
    func topicNeedsAd() -> Bool { false }
    func replyNeedsAd() -> Bool { false }
    func finishTopic(rewarded: Bool) {}
    func finishReply(rewarded: Bool) {}
    func watchReward() async -> AdRewardResult { .unavailable }
    func watchPhotoReward(customData: String) async -> AdRewardResult { .unavailable }
    func showPrivacyOptions() async {}
}

@MainActor
@Observable
final class AdManager: AdServing {
    private let store: any AdCountStoring
    private let client: any FullScreenAdClient
    private let consentClient: any AdConsentClient
    private let configuration: AdConfiguration
    private var userId = ""
    private var premium = false
    private var age: AdAge = .adult
    private var consent: AdConsent = .unknown
    private var permitted = false
    private var initialized = false
    private var consentRequested = false
    private var consentTask: Task<Void, Never>?
    private var presentTask: Task<Void, Never>?
    private var consentSettled = false
    private var pendingSession = true
    private var navigationReady = false
    private var foreground = true
    private var presenting = false
    private var rewardConsumed = false

    var bannerVisible = false
    var nativeVisible = false
    var privacyOptions = false
    var settings = AdsSettings.standard
    private var settingsSync: AdsSettingsSync?

    var bannerUnitID: String { configuration.banner }
    func nativeUnitID(for placement: String) -> String { configuration.nativeUnitID(for: placement) }

    init(
        store: any AdCountStoring,
        client: any FullScreenAdClient,
        consent: any AdConsentClient,
        configuration: AdConfiguration
    ) {
        self.store = store
        self.client = client
        self.consentClient = consent
        self.configuration = configuration
    }

    static func live() -> AdManager {
        #if canImport(GoogleMobileAds)
        return AdManager(
            store: DefaultsAdCounts(),
            client: GoogleFullScreenClient(),
            consent: GoogleConsentClient(),
            configuration: .current
        )
        #else
        return AdManager(
            store: DefaultsAdCounts(),
            client: UnavailableAdClient(),
            consent: ClosedConsentClient(),
            configuration: .current
        )
        #endif
    }

    func bind(userId: String) {
        self.userId = userId
        publish()
        consumeSession(now: Date())
    }

    func markNavigationReady() {
        navigationReady = true
        guard !consentRequested else { return }
        consentTask = Task { await refreshConsentIfNeeded() }
        consumeSession(now: Date())
    }

    func waitForConsent() async {
        await consentTask?.value
    }

    func waitForPresentation() async {
        await presentTask?.value
    }

    func scene(active: Bool, now: Date) {
        foreground = active
        if active {
            if navigationReady { markNavigationReady() }
            if pendingSession {
                consumeSession(now: now)
                return
            }
            if AdsPolicy.isNewAppSession(coldStart: false, backgroundAt: store.backgroundAt(), now: now) {
                pendingSession = true
                Task { await pullSettings(force: true) }
            }
            consumeSession(now: now)
        } else {
            store.setBackground(now)
        }
    }

    func attachSettings(read: @escaping () -> String?, write: @escaping (String) -> Void, fetch: @escaping () async -> AdsSettings?) {
        let sync = AdsSettingsSync(readCache: read, writeCache: write, fetch: fetch)
        settingsSync = sync
        sync.restore()
        settings = AdsSettingsBook.current
        Task { await pullSettings(force: false) }
    }

    func showsNative(after shown: Int, placement: String) -> Bool {
        _ = settings
        return AdsPolicy.nativeAfterCard(shown: shown, placement: placement)
    }

    func showsForumBanner(index: Int) -> Bool {
        _ = settings
        return AdsPolicy.forumBannerAfter(index: index)
    }

    private func pullSettings(force: Bool) async {
        guard let settingsSync, await settingsSync.refresh(force: force) else { return }
        settings = AdsSettingsBook.current
        publish()
    }

    func topicNeedsAd() -> Bool {
        gate(name: "topic", every: AdsPolicy.topicRewardedEvery) == .rewarded
    }

    func replyNeedsAd() -> Bool {
        gate(name: "reply", every: AdsPolicy.replyRewardedEvery) == .rewarded
    }

    func finishTopic(rewarded: Bool) {
        write("topic", every: AdsPolicy.topicRewardedEvery, rewarded: rewarded)
    }

    func finishReply(rewarded: Bool) {
        write("reply", every: AdsPolicy.replyRewardedEvery, rewarded: rewarded)
    }

    func watchReward() async -> AdRewardResult {
        guard allows, !presenting else { return .unavailable }
        guard client.rewardedReady, AdsPolicy.hostUsable(finishing: !foreground, destroyed: false) else {
            client.preload()
            return .unavailable
        }
        presenting = true
        rewardConsumed = false
        let result = await client.showRewarded()
        presenting = false
        client.preload()
        guard result == .earned else { return result }
        if rewardConsumed { return .dismissed }
        rewardConsumed = true
        return .earned
    }

    func watchPhotoReward(customData: String) async -> AdRewardResult {
        guard allows, !presenting, !customData.isEmpty, !userId.isEmpty else { return .unavailable }
        guard client.rewardedReady, AdsPolicy.hostUsable(finishing: !foreground, destroyed: false) else {
            client.preload()
            return .unavailable
        }
        presenting = true
        rewardConsumed = false
        let result = await client.showRewarded(customData: customData, userId: userId)
        presenting = false
        client.preload()
        guard result == .earned, !rewardConsumed else { return result == .earned ? .dismissed : result }
        rewardConsumed = true
        return .earned
    }

    func showPrivacyOptions() async {
        let snapshot = await consentClient.showPrivacy()
        apply(snapshot)
    }

    func setPremium(_ value: Bool) {
        premium = value
        publish()
    }

    func applyConsentForTesting(_ snapshot: AdConsentSnapshot) {
        apply(snapshot)
    }

    private var allows: Bool {
        AdsPolicy.allows(premium: premium, age: age, consent: consent, permitted: permitted, initialized: initialized)
    }

    private func gate(name: String, every: Int) -> AdGate {
        guard !userId.isEmpty else { return .allow }
        return AdsPolicy.previewAction(count: store.count(userId, name), every: every, adsOn: allows)
    }

    private func write(_ name: String, every: Int, rewarded: Bool) {
        guard !userId.isEmpty else { return }
        let next = AdsPolicy.advanceAction(count: store.count(userId, name), every: every, adsOn: allows, rewarded: rewarded)
        store.setCount(userId, name, next)
    }

    private func refreshConsentIfNeeded() async {
        guard !consentRequested, age == .adult else { return }
        guard configuration.canStartSDK else {
            consentRequested = true
            apply(AdConsentSnapshot(status: .unknown, permitted: false, privacyOptions: false))
            return
        }
        consentRequested = true
        let snapshot = await consentClient.refresh()
        if snapshot.retry {
            consentRequested = false
            return
        }
        apply(snapshot)
    }

    private func apply(_ snapshot: AdConsentSnapshot) {
        consent = snapshot.status
        permitted = snapshot.permitted
        privacyOptions = snapshot.privacyOptions
        consentSettled = true
        if AdsPolicy.canShow(premium: false, age: age, consent: consent, permitted: permitted), configuration.canStartSDK {
            initialized = true
            client.preload()
        } else {
            initialized = false
        }
        publish()
        consumeSession(now: Date())
    }

    private func consumeSession(now: Date) {
        guard pendingSession, navigationReady, consentSettled, !userId.isEmpty else { return }
        let step = AdsPolicy.recordAppSession(count: store.count(userId, "interstitial"))
        guard step.counted else { return }
        pendingSession = false
        store.setCount(userId, "interstitial", step.count)
        guard step.show else { return }
        let ready = client.interstitialReady && AdsPolicy.hostUsable(finishing: !foreground, destroyed: false)
        guard AdsPolicy.interstitialReady(due: true, adsOn: allows, adReady: ready), !presenting else {
            client.preload()
            return
        }
        presenting = true
        presentTask = Task {
            _ = await client.showInterstitial()
            presenting = false
            client.preload()
        }
    }

    private func publish() {
        let showing = allows
        if bannerVisible != showing { bannerVisible = showing }
        if nativeVisible != showing { nativeVisible = showing }
    }
}
