import Foundation
import SwiftUI
import UIKit

#if canImport(GoogleMobileAds)
import GoogleMobileAds

@MainActor
final class GoogleFullScreenClient: NSObject, FullScreenAdClient, FullScreenContentDelegate {
    private var interstitial: InterstitialAd?
    private var rewarded: RewardedInterstitialAd?
    private var interstitialContinuation: CheckedContinuation<Bool, Never>?
    private var rewardContinuation: CheckedContinuation<AdRewardResult, Never>?
    private var earned = false
    private var rewardFinished = false
    private let configuration = AdConfiguration.current

    var interstitialReady: Bool { interstitial != nil }
    var rewardedReady: Bool { rewarded != nil }

    func preload() {
        guard configuration.canStartSDK else { return }
        GoogleAdsBootstrap.start()
        if interstitial == nil {
            InterstitialAd.load(with: configuration.interstitial, request: Request()) { [weak self] ad, _ in
                Task { @MainActor in
                    self?.interstitial = ad
                }
            }
        }
        if rewarded == nil {
            RewardedInterstitialAd.load(with: configuration.rewarded, request: Request()) { [weak self] ad, _ in
                Task { @MainActor in
                    self?.rewarded = ad
                }
            }
        }
    }

    func showInterstitial() async -> Bool {
        guard let interstitial, let host = AdHost.controller() else { return false }
        self.interstitial = nil
        interstitial.fullScreenContentDelegate = self
        return await withCheckedContinuation { continuation in
            interstitialContinuation = continuation
            interstitial.present(from: host)
        }
    }

    func showRewarded() async -> AdRewardResult {
        await presentRewarded(customData: nil, userId: nil)
    }

    func showRewarded(customData: String, userId: String) async -> AdRewardResult {
        await presentRewarded(customData: customData, userId: userId)
    }

    private func presentRewarded(customData: String?, userId: String?) async -> AdRewardResult {
        guard let rewarded, let host = AdHost.controller() else { return .unavailable }
        if let customData, let userId, !customData.isEmpty, !userId.isEmpty {
            let options = ServerSideVerificationOptions()
            options.customRewardText = customData
            options.userIdentifier = userId
            rewarded.serverSideVerificationOptions = options
        }
        self.rewarded = nil
        earned = false
        rewardFinished = false
        rewarded.fullScreenContentDelegate = self
        return await withCheckedContinuation { continuation in
            rewardContinuation = continuation
            rewarded.present(from: host) { [weak self] in
                self?.earned = true
            }
        }
    }

    func adDidDismissFullScreenContent(_ ad: FullScreenPresentingAd) {
        if interstitialContinuation != nil {
            interstitialContinuation?.resume(returning: true)
            interstitialContinuation = nil
            return
        }
        finishReward(earned ? .earned : .dismissed)
    }

    func ad(_ ad: FullScreenPresentingAd, didFailToPresentFullScreenContentWithError error: Error) {
        if interstitialContinuation != nil {
            interstitialContinuation?.resume(returning: false)
            interstitialContinuation = nil
            return
        }
        finishReward(.unavailable)
    }

    private func finishReward(_ result: AdRewardResult) {
        guard !rewardFinished else { return }
        rewardFinished = true
        rewardContinuation?.resume(returning: result)
        rewardContinuation = nil
    }
}

enum GoogleAdsBootstrap {
    private static var started = false

    static func start() {
        guard !started, AdConfiguration.current.canStartSDK else { return }
        started = true
        MobileAds.shared.start { _ in }
    }
}

enum AdHost {
    static func controller() -> UIViewController? {
        let scene = UIApplication.shared.connectedScenes
            .compactMap { $0 as? UIWindowScene }
            .first { $0.activationState == .foregroundActive }
        let root = scene?.windows.first { $0.isKeyWindow }?.rootViewController
        return top(root)
    }

    private static func top(_ controller: UIViewController?) -> UIViewController? {
        if let navigation = controller as? UINavigationController {
            return top(navigation.visibleViewController)
        }
        if let tab = controller as? UITabBarController {
            return top(tab.selectedViewController)
        }
        if let presented = controller?.presentedViewController {
            return top(presented)
        }
        return controller
    }
}

struct GoogleBannerRepresentable: UIViewRepresentable {
    var unitID: String
    @Binding var height: CGFloat

    func makeCoordinator() -> Coordinator { Coordinator(height: $height) }

    func makeUIView(context: Context) -> BannerView {
        let banner = BannerView()
        banner.adUnitID = unitID
        banner.delegate = context.coordinator
        banner.rootViewController = AdHost.controller()
        banner.isHidden = true
        return banner
    }

    func updateUIView(_ banner: BannerView, context: Context) {
        banner.rootViewController = AdHost.controller()
        guard !unitID.isEmpty else {
            context.coordinator.setHeight(0)
            return
        }
        let width = max(banner.bounds.width, AdsPolicy.minimumBannerWidth)
        guard !context.coordinator.started || width != context.coordinator.loadedWidth else { return }
        context.coordinator.started = true
        context.coordinator.loadedWidth = width
        banner.adSize = currentOrientationAnchoredAdaptiveBanner(width: width)
        banner.load(Request())
    }

    final class Coordinator: NSObject, BannerViewDelegate {
        var loadedWidth: CGFloat = 0
        var started = false
        @Binding var height: CGFloat

        init(height: Binding<CGFloat>) {
            _height = height
        }

        func bannerViewDidReceiveAd(_ bannerView: BannerView) {
            bannerView.isHidden = false
            setHeight(bannerView.adSize.size.height)
        }

        func bannerView(_ bannerView: BannerView, didFailToReceiveAdWithError error: Error) {
            bannerView.isHidden = true
            setHeight(0)
        }

        func setHeight(_ value: CGFloat) {
            if height != value { height = value }
        }
    }
}

struct GoogleNativeRepresentable: UIViewRepresentable {
    var unitID: String
    var placement: String
    @Binding var height: CGFloat

    func makeCoordinator() -> Coordinator { Coordinator(height: $height) }

    func makeUIView(context: Context) -> NativeAdView {
        let view = NativeAdChrome()
        context.coordinator.load(unitID: unitID, into: view)
        return view
    }

    func updateUIView(_ uiView: NativeAdView, context: Context) {}

    final class Coordinator: NSObject, NativeAdLoaderDelegate {
        private var loader: AdLoader?
        private weak var chrome: NativeAdChrome?
        @Binding var height: CGFloat

        init(height: Binding<CGFloat>) {
            _height = height
        }

        func load(unitID: String, into view: NativeAdChrome) {
            chrome = view
            guard let host = AdHost.controller() else {
                view.isHidden = true
                height = 0
                return
            }
            let loader = AdLoader(adUnitID: unitID, rootViewController: host, adTypes: [.native], options: nil)
            loader.delegate = self
            self.loader = loader
            loader.load(Request())
        }

        func adLoader(_ adLoader: AdLoader, didReceive nativeAd: NativeAd) {
            chrome?.bind(nativeAd)
            chrome?.isHidden = false
            let fitted = chrome?.systemLayoutSizeFitting(UIView.layoutFittingCompressedSize).height ?? 0
            height = max(fitted, 1)
        }

        func adLoader(_ adLoader: AdLoader, didFailToReceiveAdWithError error: Error) {
            chrome?.isHidden = true
            height = 0
        }
    }
}

final class NativeAdChrome: NativeAdView {
    private let attribution = UILabel()
    private let headline = UILabel()
    private let body = UILabel()

    override init(frame: CGRect) {
        super.init(frame: frame)
        isHidden = true
        backgroundColor = UIColor(red: 1, green: 1, blue: 1, alpha: 1)
        layer.cornerRadius = 16
        attribution.text = L10n.googleadsclientReklam
        attribution.font = .preferredFont(forTextStyle: .caption1)
        attribution.textColor = UIColor(red: 113 / 255, green: 99 / 255, blue: 95 / 255, alpha: 1)
        headline.font = .preferredFont(forTextStyle: .headline)
        headline.textColor = UIColor(red: 48 / 255, green: 43 / 255, blue: 42 / 255, alpha: 1)
        headline.numberOfLines = 2
        body.font = .preferredFont(forTextStyle: .subheadline)
        body.textColor = UIColor(red: 113 / 255, green: 99 / 255, blue: 95 / 255, alpha: 1)
        body.numberOfLines = 3
        let stack = UIStackView(arrangedSubviews: [attribution, headline, body])
        stack.axis = .vertical
        stack.spacing = 4
        stack.translatesAutoresizingMaskIntoConstraints = false
        addSubview(stack)
        NSLayoutConstraint.activate([
            stack.leadingAnchor.constraint(equalTo: leadingAnchor, constant: 14),
            stack.trailingAnchor.constraint(equalTo: trailingAnchor, constant: -14),
            stack.topAnchor.constraint(equalTo: topAnchor, constant: 14),
            stack.bottomAnchor.constraint(equalTo: bottomAnchor, constant: -14),
        ])
        headlineView = headline
        bodyView = body
    }

    required init?(coder: NSCoder) { nil }

    func bind(_ nativeAd: NativeAd) {
        headline.text = nativeAd.headline
        body.text = nativeAd.body
        body.isHidden = nativeAd.body?.isEmpty != false
        self.nativeAd = nativeAd
    }
}
#endif

#if canImport(UserMessagingPlatform)
import UserMessagingPlatform

@MainActor
final class GoogleConsentClient: AdConsentClient {
    func refresh() async -> AdConsentSnapshot {
        guard AdConfiguration.current.canStartSDK else {
            return AdConsentSnapshot(status: .unknown, permitted: false, privacyOptions: false)
        }
        let parameters = RequestParameters()
        parameters.isTaggedForUnderAgeOfConsent = false
        let updated = await withCheckedContinuation { (continuation: CheckedContinuation<Bool, Never>) in
            ConsentInformation.shared.requestConsentInfoUpdate(with: parameters) { error in
                if let error {
                    NSLog("YonaBabyAds UMP_UPDATE_FAILED domain=%@ code=%ld", (error as NSError).domain, (error as NSError).code)
                    #if DEBUG
                    NSLog("YonaBabyAds UMP_UPDATE_DETAIL %@", error.localizedDescription)
                    #endif
                }
                continuation.resume(returning: error == nil)
            }
        }
        guard updated else {
            return AdConsentSnapshot(status: .unknown, permitted: false, privacyOptions: false)
        }
        await withCheckedContinuation { (continuation: CheckedContinuation<Void, Never>) in
            // UMP can resolve the main window itself while SwiftUI is activating its scene.
            ConsentForm.loadAndPresentIfRequired(from: AdHost.controller()) { error in
                if let error {
                    NSLog("YonaBabyAds UMP_FORM_FAILED domain=%@ code=%ld", (error as NSError).domain, (error as NSError).code)
                }
                continuation.resume()
            }
        }
        return snapshot()
    }

    func showPrivacy() async -> AdConsentSnapshot {
        guard let host = AdHost.controller(),
              ConsentInformation.shared.privacyOptionsRequirementStatus == .required else {
            return snapshot()
        }
        await withCheckedContinuation { (continuation: CheckedContinuation<Void, Never>) in
            ConsentForm.presentPrivacyOptionsForm(from: host) { _ in
                continuation.resume()
            }
        }
        return snapshot()
    }

    private func snapshot() -> AdConsentSnapshot {
        let status: AdConsent
        switch ConsentInformation.shared.consentStatus {
        case .required: status = .required
        case .obtained: status = .obtained
        case .notRequired: status = .notRequired
        default: status = .unknown
        }
        return AdConsentSnapshot(
            status: status,
            permitted: ConsentInformation.shared.canRequestAds,
            privacyOptions: ConsentInformation.shared.privacyOptionsRequirementStatus == .required
        )
    }
}
#else
@MainActor
final class GoogleConsentClient: AdConsentClient {
    func refresh() async -> AdConsentSnapshot {
        AdConsentSnapshot(status: .unknown, permitted: false, privacyOptions: false)
    }

    func showPrivacy() async -> AdConsentSnapshot {
        await refresh()
    }
}
#endif
