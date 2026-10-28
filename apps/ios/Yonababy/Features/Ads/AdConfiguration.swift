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

enum AdReleaseUnits {
    // AdMob also requires the application ID in the built Info.plist.
    static let app = "ca-app-pub-9057596586284356~6463216939"
    static let banner = "ca-app-pub-9057596586284356/2089777529"
    static let interstitial = "ca-app-pub-9057596586284356/3122912737"
    static let rewarded = "ca-app-pub-9057596586284356/1809831060"
    static let homeNative = "ca-app-pub-9057596586284356/9785278608"
    static let babyDevelopNative = "ca-app-pub-9057596586284356/4397220555"
    static let spiritualNative = "ca-app-pub-9057596586284356/4846319258"
    static let forumNative = "ca-app-pub-9057596586284356/3645481905"
}
struct AdConfiguration: Equatable {
    var appID: String
    var banner: String
    var interstitial: String
    var rewarded: String
    var native: String
    var usesTestUnits: Bool
    var nativeUnits: [String: String] = [:]

    func nativeUnitID(for placement: String) -> String {
        nativeUnits[placement] ?? native
    }

    var unitsReady: Bool {
        guard AdsPolicy.enabled else { return false }
        if usesTestUnits { return false }
        return ([banner, interstitial, rewarded, native] + Array(nativeUnits.values)).allSatisfy { !$0.isEmpty }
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
            usesTestUnits: false
        )
        #else
        return .release
        #endif
    }

    static var release: AdConfiguration {
        AdConfiguration(
            appID: AdReleaseUnits.app,
            banner: AdReleaseUnits.banner,
            interstitial: AdReleaseUnits.interstitial,
            rewarded: AdReleaseUnits.rewarded,
            native: AdReleaseUnits.homeNative,
            usesTestUnits: false,
            nativeUnits: [
                "home": AdReleaseUnits.homeNative,
                "baby": AdReleaseUnits.babyDevelopNative,
                "spiritual": AdReleaseUnits.spiritualNative,
                "forum": AdReleaseUnits.forumNative,
            ]
        )
    }

    private static func plist(_ key: String) -> String {
        let value = Bundle.main.object(forInfoDictionaryKey: key) as? String ?? ""
        return value.trimmingCharacters(in: .whitespacesAndNewlines)
    }
}
