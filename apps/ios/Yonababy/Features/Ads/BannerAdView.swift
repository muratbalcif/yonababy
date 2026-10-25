import Observation
import SwiftUI
import UIKit

@MainActor
@Observable
final class KeyboardObserver {
    var visible = false
    @ObservationIgnored private var tokens: [NSObjectProtocol] = []

    init() {
        let center = NotificationCenter.default
        tokens.append(center.addObserver(forName: UIResponder.keyboardWillShowNotification, object: nil, queue: .main) { [weak self] _ in
            Task { @MainActor in self?.visible = true }
        })
        tokens.append(center.addObserver(forName: UIResponder.keyboardWillHideNotification, object: nil, queue: .main) { [weak self] _ in
            Task { @MainActor in self?.visible = false }
        })
    }
}

extension View {
    func screenBanner(visible: Bool, unitID: String, hideForKeyboard: Bool = false) -> some View {
        modifier(ScreenBannerModifier(visible: visible, unitID: unitID, hideForKeyboard: hideForKeyboard))
    }
}

private struct ScreenBannerModifier: ViewModifier {
    var visible: Bool
    var unitID: String
    var hideForKeyboard: Bool
    @State private var keyboard = KeyboardObserver()

    func body(content: Content) -> some View {
        let show = visible && !unitID.isEmpty && (!hideForKeyboard || !keyboard.visible)
        return content.safeAreaInset(edge: .bottom, spacing: 0) {
            if show {
                BannerAdView(unitID: unitID)
                    .background(YonababyColor.background)
            }
        }
    }
}

struct BannerAdView: View {
    var unitID: String
    @State private var height: CGFloat = 0

    var body: some View {
        Group {
            #if canImport(GoogleMobileAds)
            GoogleBannerRepresentable(unitID: unitID, height: $height)
            #endif
        }
        .frame(maxWidth: .infinity)
        .frame(height: height)
        .accessibilityLabel(L10n.googleadsclientReklam)
        .accessibilityHidden(height == 0)
    }
}

struct NativeAdSlot: View {
    var unitID: String
    var visible: Bool
    var placement: String
    @State private var height: CGFloat = 0

    var body: some View {
        if visible, !placement.isEmpty, !unitID.isEmpty {
            #if canImport(GoogleMobileAds)
            GoogleNativeRepresentable(unitID: unitID, placement: placement, height: $height)
                .frame(height: height)
                .accessibilityLabel(L10n.googleadsclientReklam)
                .accessibilityHidden(height == 0)
            #endif
        }
    }
}
