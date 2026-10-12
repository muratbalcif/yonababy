import Foundation

enum AdAge: Equatable {
    case unknown
    case adult
    case minor
}

enum AdConsent: Equatable {
    case unknown
    case required
    case obtained
    case notRequired
}

enum AdGate: Equatable {
    case allow
    case rewarded
}

enum AdRewardResult: Equatable {
    case earned
    case dismissed
    case unavailable
}

struct InterstitialStep: Equatable {
    var count: Int
    var show: Bool
    var counted: Bool
}

struct AdsSettings: Equatable {
    var enabled = true
    var interstitialEvery = 4
    var topicRewardedEvery = 3
    var replyRewardedEvery = 3
    var homeNativePosition = 2
    var spiritualNativePosition = 2
    var babyNativePosition = 2
    var forumBannerEvery = 3
    var sessionTimeout = 300

    static let standard = AdsSettings()

    func sanitized() -> AdsSettings {
        var next = AdsSettings.standard
        next.enabled = enabled
        next.interstitialEvery = Self.bound(interstitialEvery, 0, 30, 4)
        next.topicRewardedEvery = Self.bound(topicRewardedEvery, 0, 30, 3)
        next.replyRewardedEvery = Self.bound(replyRewardedEvery, 0, 30, 3)
        next.homeNativePosition = Self.bound(homeNativePosition, 0, 30, 2)
        next.spiritualNativePosition = Self.bound(spiritualNativePosition, 0, 30, 2)
        next.babyNativePosition = Self.bound(babyNativePosition, 0, 30, 2)
        next.forumBannerEvery = Self.bound(forumBannerEvery, 0, 30, 3)
        next.sessionTimeout = Self.bound(sessionTimeout, 60, 3600, 300)
        return next
    }

    static func decode(_ raw: String?) -> AdsSettings {
        guard let raw, let data = raw.data(using: .utf8), let decoded = try? JSONDecoder().decode(AdsSettings.self, from: data) else {
            return .standard
        }
        return decoded.sanitized()
    }

    func encoded() -> String {
        guard let data = try? JSONEncoder().encode(self), let text = String(data: data, encoding: .utf8) else { return "{}" }
        return text
    }

    fileprivate static func bound(_ value: Int, _ min: Int, _ max: Int, _ fallback: Int) -> Int {
        (min...max).contains(value) ? value : fallback
    }
}

extension AdsSettings: Codable {
    private enum Key: String, CodingKey {
        case enabled
        case interstitialEvery
        case topicRewardedEvery
        case replyRewardedEvery
        case homeNativePosition
        case spiritualNativePosition
        case babyNativePosition
        case forumBannerEvery
        case sessionTimeout
    }

    init(from decoder: Decoder) throws {
        let box = try decoder.container(keyedBy: Key.self)
        enabled = try box.decodeIfPresent(Bool.self, forKey: .enabled) ?? true
        interstitialEvery = Self.bound(try box.decodeIfPresent(Int.self, forKey: .interstitialEvery) ?? 4, 0, 30, 4)
        topicRewardedEvery = Self.bound(try box.decodeIfPresent(Int.self, forKey: .topicRewardedEvery) ?? 3, 0, 30, 3)
        replyRewardedEvery = Self.bound(try box.decodeIfPresent(Int.self, forKey: .replyRewardedEvery) ?? 3, 0, 30, 3)
        homeNativePosition = Self.bound(try box.decodeIfPresent(Int.self, forKey: .homeNativePosition) ?? 2, 0, 30, 2)
        spiritualNativePosition = Self.bound(try box.decodeIfPresent(Int.self, forKey: .spiritualNativePosition) ?? 2, 0, 30, 2)
        babyNativePosition = Self.bound(try box.decodeIfPresent(Int.self, forKey: .babyNativePosition) ?? 2, 0, 30, 2)
        forumBannerEvery = Self.bound(try box.decodeIfPresent(Int.self, forKey: .forumBannerEvery) ?? 3, 0, 30, 3)
        sessionTimeout = Self.bound(try box.decodeIfPresent(Int.self, forKey: .sessionTimeout) ?? 300, 60, 3600, 300)
    }

    func encode(to encoder: Encoder) throws {
        var box = encoder.container(keyedBy: Key.self)
        try box.encode(enabled, forKey: .enabled)
        try box.encode(interstitialEvery, forKey: .interstitialEvery)
        try box.encode(topicRewardedEvery, forKey: .topicRewardedEvery)
        try box.encode(replyRewardedEvery, forKey: .replyRewardedEvery)
        try box.encode(homeNativePosition, forKey: .homeNativePosition)
        try box.encode(spiritualNativePosition, forKey: .spiritualNativePosition)
        try box.encode(babyNativePosition, forKey: .babyNativePosition)
        try box.encode(forumBannerEvery, forKey: .forumBannerEvery)
        try box.encode(sessionTimeout, forKey: .sessionTimeout)
    }
}

enum AdsSettingsBook {
    static var current = AdsSettings.standard

    static func replace(_ next: AdsSettings) {
        current = next.sanitized()
    }

    static func reset() {
        current = .standard
    }
}

final class AdsSettingsSync {
    private let readCache: () -> String?
    private let writeCache: (String) -> Void
    private let fetch: () async -> AdsSettings?
    private var fetched = false

    init(readCache: @escaping () -> String?, writeCache: @escaping (String) -> Void, fetch: @escaping () async -> AdsSettings?) {
        self.readCache = readCache
        self.writeCache = writeCache
        self.fetch = fetch
    }

    func restore() {
        AdsSettingsBook.replace(AdsSettings.decode(readCache()))
    }

    func refresh(force: Bool) async -> Bool {
        if fetched && !force { return false }
        fetched = true
        guard let loaded = await fetch() else { return false }
        let next = loaded.sanitized()
        writeCache(next.encoded())
        AdsSettingsBook.replace(next)
        return true
    }
}

enum AdsPolicy {
    static var enabled: Bool { AdsSettingsBook.current.enabled }
    static var interstitialEvery: Int { AdsSettingsBook.current.interstitialEvery }
    static var topicRewardedEvery: Int { AdsSettingsBook.current.topicRewardedEvery }
    static var replyRewardedEvery: Int { AdsSettingsBook.current.replyRewardedEvery }
    static var sessionTimeout: TimeInterval { TimeInterval(AdsSettingsBook.current.sessionTimeout) }
    static var homeNativePosition: Int { AdsSettingsBook.current.homeNativePosition }
    static var spiritualNativePosition: Int { AdsSettingsBook.current.spiritualNativePosition }
    static var babyNativePosition: Int { AdsSettingsBook.current.babyNativePosition }
    static var forumBannerEvery: Int { AdsSettingsBook.current.forumBannerEvery }
    static let minimumBannerWidth: CGFloat = 320

    static func canShow(premium: Bool, age: AdAge, consent: AdConsent, permitted: Bool) -> Bool {
        enabled && !premium && age == .adult && permitted && (consent == .obtained || consent == .notRequired)
    }

    static func allows(premium: Bool, age: AdAge, consent: AdConsent, permitted: Bool, initialized: Bool) -> Bool {
        initialized && canShow(premium: premium, age: age, consent: consent, permitted: permitted)
    }

    static func recordAppSession(count: Int, alreadyRecorded: Bool = false, every: Int = interstitialEvery) -> InterstitialStep {
        if alreadyRecorded || every <= 0 {
            return InterstitialStep(count: count, show: false, counted: false)
        }
        let next = count + 1
        let due = next >= every
        return InterstitialStep(count: due ? 0 : next, show: due, counted: true)
    }

    static func isNewAppSession(coldStart: Bool, backgroundAt: Date?, now: Date, timeout: TimeInterval = sessionTimeout) -> Bool {
        if coldStart {
            return true
        }
        guard let backgroundAt else { return false }
        return now.timeIntervalSince(backgroundAt) >= timeout
    }

    static func hostUsable(finishing: Bool, destroyed: Bool) -> Bool {
        !finishing && !destroyed
    }

    static func forumBannerAfter(index: Int, every: Int = forumBannerEvery) -> Bool {
        every > 0 && index >= 0 && (index + 1) % every == 0
    }

    static func nativeAfterCard(shown: Int, placement: String) -> Bool {
        let position: Int
        switch placement {
        case "spiritual": position = spiritualNativePosition
        case "baby": position = babyNativePosition
        default: position = homeNativePosition
        }
        return position > 0 && shown == position
    }

    static func interstitialReady(due: Bool, adsOn: Bool, adReady: Bool) -> Bool {
        due && adsOn && adReady
    }

    static func previewAction(count: Int, every: Int, adsOn: Bool) -> AdGate {
        guard adsOn, every > 0 else { return .allow }
        return count + 1 >= every ? .rewarded : .allow
    }

    static func advanceAction(count: Int, every: Int, adsOn: Bool, rewarded: Bool) -> Int {
        guard adsOn, every > 0 else { return count }
        return rewarded ? 0 : count + 1
    }

    static func userScopedKey(_ key: String, userId: String) -> Bool {
        key.hasPrefix("ads.\(userId).")
    }
}
