import Foundation

#if DEBUG || targetEnvironment(simulator)
enum AdTestUnits {
    static let app = "ca-app-pub-3940256099942544~1458002511"
    static let banner = "ca-app-pub-3940256099942544/2435281174"
    static let interstitial = "ca-app-pub-3940256099942544/4411468910"
    static let rewarded = "ca-app-pub-3940256099942544/1712485313"
    static let native = "ca-app-pub-3940256099942544/3986624511"
}
#endif

struct AdConfiguration: Equatable {
    var appID: String
    var banner: String
    var interstitial: String
    var rewarded: String
    var native: String
    var usesTestUnits: Bool

    var unitsReady: Bool {
        guard AdsPolicy.enabled else { return false }
        if usesTestUnits { return true }
        return [banner, interstitial, rewarded, native].allSatisfy { !$0.isEmpty }
    }

    var canStartSDK: Bool {
        guard AdsPolicy.enabled, !appID.isEmpty else { return false }
        #if DEBUG || targetEnvironment(simulator)
        return usesTestUnits && appID == AdTestUnits.app
        #else
        return unitsReady
        #endif
    }

    static var current: AdConfiguration {
        #if DEBUG || targetEnvironment(simulator)
        return AdConfiguration(
            appID: plist("GADApplicationIdentifier"),
            banner: AdTestUnits.banner,
            interstitial: AdTestUnits.interstitial,
            rewarded: AdTestUnits.rewarded,
            native: AdTestUnits.native,
            usesTestUnits: true
        )
        #else
        return AdConfiguration(
            appID: plist("GADApplicationIdentifier"),
            banner: plist("YONABABY_ADMOB_BANNER_ID"),
            interstitial: plist("YONABABY_ADMOB_INTERSTITIAL_ID"),
            rewarded: plist("YONABABY_ADMOB_REWARDED_ID"),
            native: plist("YONABABY_ADMOB_NATIVE_ID"),
            usesTestUnits: false
        )
        #endif
    }

    private static func plist(_ key: String) -> String {
        let value = Bundle.main.object(forInfoDictionaryKey: key) as? String ?? ""
        return value.trimmingCharacters(in: .whitespacesAndNewlines)
    }
}
