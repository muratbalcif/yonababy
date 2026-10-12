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

enum AdsPolicy {
    static let enabled = true
    static let interstitialEvery = 4
    static let topicRewardedEvery = 3
    static let replyRewardedEvery = 3
    static let sessionTimeout: TimeInterval = 300
    static let homeNativePosition = 3
    static let spiritualNativePosition = 2
    static let babyNativePosition = 2
    static let forumBannerEvery = 3
    static let minimumBannerWidth: CGFloat = 320

    static func canShow(premium: Bool, age: AdAge, consent: AdConsent, permitted: Bool) -> Bool {
        !premium && age == .adult && permitted && (consent == .obtained || consent == .notRequired)
    }

    static func allows(premium: Bool, age: AdAge, consent: AdConsent, permitted: Bool, initialized: Bool) -> Bool {
        initialized && canShow(premium: premium, age: age, consent: consent, permitted: permitted)
    }

    static func recordAppSession(count: Int, alreadyRecorded: Bool = false, every: Int = interstitialEvery) -> InterstitialStep {
        if alreadyRecorded {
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
        return shown == position
    }

    static func interstitialReady(due: Bool, adsOn: Bool, adReady: Bool) -> Bool {
        due && adsOn && adReady
    }

    static func previewAction(count: Int, every: Int, adsOn: Bool) -> AdGate {
        guard adsOn else { return .allow }
        return count + 1 >= every ? .rewarded : .allow
    }

    static func advanceAction(count: Int, every: Int, adsOn: Bool, rewarded: Bool) -> Int {
        guard adsOn else { return count }
        return rewarded ? 0 : count + 1
    }

    static func userScopedKey(_ key: String, userId: String) -> Bool {
        key.hasPrefix("ads.\(userId).")
    }
}
