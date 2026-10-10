import Foundation

enum AdTestUnits {
    static let app = "ca-app-pub-3940256099942544~1458002511"
    static let banner = "ca-app-pub-3940256099942544/2435281174"
    static let interstitial = "ca-app-pub-3940256099942544/4411468910"
    static let rewarded = "ca-app-pub-3940256099942544/1712485313"
    static let native = "ca-app-pub-3940256099942544/3986624511"
}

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
        if usesTestUnits {
            return appID == AdTestUnits.app
        }
        return unitsReady && appID != AdTestUnits.app
    }

    static var current: AdConfiguration {
        let testUnits = usesTestUnits
        return AdConfiguration(
            appID: plist("GADApplicationIdentifier"),
            banner: unit("YONABABY_ADMOB_BANNER_ID", test: AdTestUnits.banner, testUnits: testUnits),
            interstitial: unit("YONABABY_ADMOB_INTERSTITIAL_ID", test: AdTestUnits.interstitial, testUnits: testUnits),
            rewarded: unit("YONABABY_ADMOB_REWARDED_ID", test: AdTestUnits.rewarded, testUnits: testUnits),
            native: unit("YONABABY_ADMOB_NATIVE_ID", test: AdTestUnits.native, testUnits: testUnits),
            usesTestUnits: testUnits
        )
    }

    static var usesTestUnits: Bool {
        #if DEBUG || targetEnvironment(simulator)
        return true
        #else
        return false
        #endif
    }

    private static func unit(_ key: String, test: String, testUnits: Bool) -> String {
        if testUnits { return test }
        return plist(key)
    }

    private static func plist(_ key: String) -> String {
        let value = Bundle.main.object(forInfoDictionaryKey: key) as? String ?? ""
        return value.trimmingCharacters(in: .whitespacesAndNewlines)
    }
}
