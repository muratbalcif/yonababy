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
    var availableWidth: CGFloat
    @Binding var height: CGFloat

    func makeCoordinator() -> Coordinator { Coordinator(height: $height) }

    func makeUIView(context: Context) -> GoogleBannerContainer {
        let container = GoogleBannerContainer()
        let banner = container.banner
        banner.adUnitID = unitID
        banner.delegate = context.coordinator
        banner.rootViewController = AdHost.controller()
        banner.isHidden = true
        return container
    }

    func updateUIView(_ container: GoogleBannerContainer, context: Context) {
        let banner = container.banner
        banner.rootViewController = AdHost.controller()
        guard !unitID.isEmpty else {
            context.coordinator.setHeight(0)
            return
        }
        let width = floor(availableWidth)
        guard width > 0 else { return }
        guard !context.coordinator.started || width != context.coordinator.loadedWidth || unitID != banner.adUnitID else { return }
        context.coordinator.started = true
        context.coordinator.loadedWidth = width
        banner.adUnitID = unitID
        banner.adSize = currentOrientationAnchoredAdaptiveBanner(width: width)
        banner.load(Request())
    }

    func sizeThatFits(_ proposal: ProposedViewSize, uiView: GoogleBannerContainer, context: Context) -> CGSize? {
        let width = proposal.width ?? availableWidth
        return CGSize(width: max(0, width.isFinite ? width : availableWidth), height: max(0, height))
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

final class GoogleBannerContainer: UIView {
    let banner = BannerView()

    override init(frame: CGRect) {
        super.init(frame: frame)
        banner.translatesAutoresizingMaskIntoConstraints = false
        addSubview(banner)
        NSLayoutConstraint.activate([
            banner.leadingAnchor.constraint(equalTo: leadingAnchor),
            banner.trailingAnchor.constraint(equalTo: trailingAnchor),
            banner.topAnchor.constraint(equalTo: topAnchor),
            banner.bottomAnchor.constraint(equalTo: bottomAnchor),
        ])
    }

    required init?(coder: NSCoder) { nil }
}

struct GoogleNativeRepresentable: UIViewRepresentable {
    var unitID: String
    var placement: String
    var availableWidth: CGFloat
    @Binding var height: CGFloat

    func makeCoordinator() -> Coordinator { Coordinator(height: $height) }

    func makeUIView(context: Context) -> NativeAdView {
        let view = NativeAdChrome()
        return view
    }

    func updateUIView(_ uiView: NativeAdView, context: Context) {
        guard let view = uiView as? NativeAdChrome else { return }
        context.coordinator.update(unitID: unitID, width: availableWidth, into: view)
    }

    func sizeThatFits(_ proposal: ProposedViewSize, uiView: NativeAdView, context: Context) -> CGSize? {
        let width = proposal.width ?? availableWidth
        return CGSize(width: max(0, width.isFinite ? width : availableWidth), height: max(0, height))
    }

    final class Coordinator: NSObject, NativeAdLoaderDelegate {
        private var loader: AdLoader?
        private weak var chrome: NativeAdChrome?
        private var width: CGFloat = 0
        private var loaded = false
        @Binding var height: CGFloat

        init(height: Binding<CGFloat>) {
            _height = height
        }

        func update(unitID: String, width: CGFloat, into view: NativeAdChrome) {
            guard width > 0, !unitID.isEmpty else { return }
            self.width = width
            chrome = view
            if loader == nil {
                load(unitID: unitID, into: view)
            } else if loaded {
                updateHeight()
            }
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
            loaded = true
            updateHeight()
        }

        private func updateHeight() {
            guard let chrome, width > 0 else { return }
            let fitted = chrome.systemLayoutSizeFitting(
                CGSize(width: width, height: UIView.layoutFittingCompressedSize.height),
                withHorizontalFittingPriority: .required,
                verticalFittingPriority: .fittingSizeLevel
            ).height
            let next = max(fitted, 1)
            if height != next { height = next }
        }

        func adLoader(_ adLoader: AdLoader, didFailToReceiveAdWithError error: Error) {
            chrome?.isHidden = true
            height = 0
        }
    }
}

final class NativeAdChrome: NativeAdView {
    private let attribution = AdBadgeLabel()
    private let headline = UILabel()
    private let body = UILabel()

    override init(frame: CGRect) {
        super.init(frame: frame)
        isHidden = true
        // Distinct ad card so ads are not mistaken for app content (AdMob accidental-click policy).
        backgroundColor = UIColor(red: 1, green: 246 / 255, blue: 238 / 255, alpha: 1)
        layer.cornerRadius = 16
        layer.borderWidth = 1
        layer.borderColor = UIColor(red: 217 / 255, green: 184 / 255, blue: 168 / 255, alpha: 1).cgColor
        attribution.text = L10n.googleadsclientReklam
        attribution.font = .systemFont(ofSize: 11, weight: .bold)
        attribution.textColor = .white
        attribution.backgroundColor = UIColor(red: 143 / 255, green: 86 / 255, blue: 72 / 255, alpha: 1)
        attribution.layer.cornerRadius = 4
        attribution.clipsToBounds = true
        headline.font = .preferredFont(forTextStyle: .headline)
        headline.textColor = UIColor(red: 48 / 255, green: 43 / 255, blue: 42 / 255, alpha: 1)
        headline.numberOfLines = 2
        body.font = .preferredFont(forTextStyle: .subheadline)
        body.textColor = UIColor(red: 113 / 255, green: 99 / 255, blue: 95 / 255, alpha: 1)
        body.numberOfLines = 3
        // Spacer keeps the badge hugging its text instead of stretching across the card.
        let badgeRow = UIStackView(arrangedSubviews: [attribution, UIView()])
        attribution.setContentHuggingPriority(.required, for: .horizontal)
        let stack = UIStackView(arrangedSubviews: [badgeRow, headline, body])
        stack.axis = .vertical
        stack.spacing = 4
        stack.alignment = .fill
        stack.setCustomSpacing(8, after: badgeRow)
        stack.translatesAutoresizingMaskIntoConstraints = false
        addSubview(stack)
        NSLayoutConstraint.activate([
            stack.leadingAnchor.constraint(equalTo: leadingAnchor, constant: 16),
            stack.trailingAnchor.constraint(equalTo: trailingAnchor, constant: -16),
            stack.topAnchor.constraint(equalTo: topAnchor, constant: 16),
            stack.bottomAnchor.constraint(equalTo: bottomAnchor, constant: -16),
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

final class AdBadgeLabel: UILabel {
    private let insets = UIEdgeInsets(top: 2, left: 6, bottom: 2, right: 6)
    override func drawText(in rect: CGRect) { super.drawText(in: rect.inset(by: insets)) }
    override var intrinsicContentSize: CGSize {
        let size = super.intrinsicContentSize
        return CGSize(width: size.width + insets.left + insets.right, height: size.height + insets.top + insets.bottom)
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
                    
final class AdBadgeLabel: UILabel {
    private let insets = UIEdgeInsets(top: 2, left: 6, bottom: 2, right: 6)
    override func drawText(in rect: CGRect) { super.drawText(in: rect.inset(by: insets)) }
    override var intrinsicContentSize: CGSize {
        let size = super.intrinsicContentSize
        return CGSize(width: size.width + insets.left + insets.right, height: size.height + insets.top + insets.bottom)
    }
}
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

final class AdBadgeLabel: UILabel {
    private let insets = UIEdgeInsets(top: 2, left: 6, bottom: 2, right: 6)
    override func drawText(in rect: CGRect) { super.drawText(in: rect.inset(by: insets)) }
    override var intrinsicContentSize: CGSize {
        let size = super.intrinsicContentSize
        return CGSize(width: size.width + insets.left + insets.right, height: size.height + insets.top + insets.bottom)
    }
}
#endif
