import SwiftUI
import UIKit

enum YonababyFont {
    static var display: Font { face(36, .bold, .largeTitle) }
    static var heroTitle: Font { face(28, .semibold, .title1) }
    static var screenTitle: Font { face(22, .semibold, .title2) }
    static var sectionTitle: Font { face(18, .semibold, .title3) }
    static var cardTitle: Font { face(16, .semibold, .headline) }
    static var bodyLarge: Font { face(16, .regular, .body) }
    static var body: Font { face(15, .regular, .subheadline) }
    static var bodySmall: Font { face(14, .regular, .footnote) }
    static var button: Font { face(14, .semibold, .subheadline) }
    static var caption: Font { face(12, .regular, .caption1) }
    static var badge: Font { face(11, .semibold, .caption2) }
    static var arabic: Font { face(22, .regular, .title2) }
    static var weekNumber: Font { display }
    static var statValue: Font { screenTitle }
    static var dhikrCounter: Font { face(64, .semibold, .largeTitle) }
    static var notificationBadge: Font { face(9, .bold, .caption2) }
    static var rowChevron: Font { face(18, .regular, .body) }

    static var homeBrand: Font { face(24, .bold, .title2) }
    static var homeGreeting: Font { face(26, .bold, .title1) }
    static var homeWeek: Font { face(50, .heavy, .largeTitle) }
    static var homeWeekUnit: Font { face(24, .semibold, .title2) }
    static var babyWeek: Font { face(32, .heavy, .largeTitle) }
    static var homeSection: Font { face(20, .bold, .title3) }
    static var homeLabel: Font { face(12, .medium, .caption1) }

    private static func face(_ size: CGFloat, _ weight: UIFont.Weight, _ style: UIFont.TextStyle) -> Font {
        let base = UIFont.systemFont(ofSize: size, weight: weight)
        return Font(UIFontMetrics(forTextStyle: style).scaledFont(for: base))
    }
}

enum YonababyColor {
    static let fuchsia = Color(red: 140 / 255, green: 48 / 255, blue: 109 / 255)
    static let deepFuchsia = Color(red: 112 / 255, green: 36 / 255, blue: 87 / 255)
    static let fuchsiaWash = Color(red: 245 / 255, green: 232 / 255, blue: 241 / 255)
    static let softRose = Color(red: 168 / 255, green: 74 / 255, blue: 137 / 255)
    static let sage = Color(red: 120 / 255, green: 150 / 255, blue: 107 / 255)
    static let sageWash = Color(red: 238 / 255, green: 242 / 255, blue: 235 / 255)
    static let white = Color.white
    static let ink = Color(red: 48 / 255, green: 38 / 255, blue: 46 / 255)
    static let muted = Color(red: 116 / 255, green: 106 / 255, blue: 113 / 255)
    static let border = Color(red: 233 / 255, green: 221 / 255, blue: 229 / 255)
    static let lavender = Color(red: 241 / 255, green: 234 / 255, blue: 241 / 255)
    static let spiritual = Color(red: 112 / 255, green: 74 / 255, blue: 107 / 255)
    static let disabled = Color(red: 213 / 255, green: 203 / 255, blue: 209 / 255)
    static let error = Color(red: 185 / 255, green: 87 / 255, blue: 104 / 255)
    static let discovery = Color(red: 250 / 255, green: 241 / 255, blue: 246 / 255)
    static let watchInk = Color(red: 48 / 255, green: 43 / 255, blue: 42 / 255)
    static let watchMuted = Color(red: 113 / 255, green: 99 / 255, blue: 95 / 255)
    static let divider = Color(red: 222 / 255, green: 222 / 255, blue: 222 / 255)

    // Ana sayfa ve alt gezinme paleti.
    static let homePrimary = Color(red: 139 / 255, green: 38 / 255, blue: 120 / 255)
    static let homePrimaryDark = Color(red: 98 / 255, green: 22 / 255, blue: 92 / 255)
    static let homeSecondary = Color(red: 232 / 255, green: 77 / 255, blue: 135 / 255)
    static let homeBackground = Color(red: 255 / 255, green: 247 / 255, blue: 250 / 255)
    static let homeSurfacePink = Color(red: 252 / 255, green: 234 / 255, blue: 243 / 255)
    static let homeSurfaceLavender = Color(red: 243 / 255, green: 232 / 255, blue: 250 / 255)
    static let homeSurfaceBlue = Color(red: 223 / 255, green: 243 / 255, blue: 252 / 255)
    static let homeSurfaceGreen = Color(red: 223 / 255, green: 245 / 255, blue: 235 / 255)
    static let homeText = Color(red: 33 / 255, green: 19 / 255, blue: 47 / 255)
    static let homeTextSecondary = Color(red: 112 / 255, green: 103 / 255, blue: 117 / 255)
    static let homeBorder = Color(red: 240 / 255, green: 227 / 255, blue: 236 / 255)
    static let homeCalendar = Color(red: 139 / 255, green: 53 / 255, blue: 181 / 255)
    static let homeHealth = Color(red: 214 / 255, green: 51 / 255, blue: 132 / 255)
    static let homeBag = Color(red: 2 / 255, green: 136 / 255, blue: 199 / 255)
    static let homeSpirit = Color(red: 32 / 255, green: 168 / 255, blue: 117 / 255)
    static let homePeach = Color(red: 255 / 255, green: 220 / 255, blue: 197 / 255)
    static let homeCream = Color(red: 255 / 255, green: 243 / 255, blue: 220 / 255)
    static let homeOrange = Color(red: 184 / 255, green: 90 / 255, blue: 30 / 255)
    static let homeAmber = Color(red: 138 / 255, green: 97 / 255, blue: 0 / 255)
    static let babyHeroGradient = [Color(red: 252 / 255, green: 234 / 255, blue: 243 / 255), Color(red: 244 / 255, green: 199 / 255, blue: 223 / 255), Color(red: 232 / 255, green: 180 / 255, blue: 220 / 255)]
    static let homeHeroGradient = [Color(red: 249 / 255, green: 220 / 255, blue: 235 / 255), Color(red: 243 / 255, green: 187 / 255, blue: 216 / 255), Color(red: 218 / 255, green: 130 / 255, blue: 181 / 255), Color(red: 185 / 255, green: 81 / 255, blue: 150 / 255)]
    static let homeSurfaceGreenSoft = Color(red: 237 / 255, green: 244 / 255, blue: 232 / 255)
    static let homeSurfaceBlueSoft = Color(red: 232 / 255, green: 242 / 255, blue: 255 / 255)
    static let homeSurfacePeach = Color(red: 255 / 255, green: 232 / 255, blue: 216 / 255)
    static let homeSurfaceSpirit = Color(red: 240 / 255, green: 232 / 255, blue: 250 / 255)
    static let homeNutrition = Color(red: 82 / 255, green: 138 / 255, blue: 56 / 255)
    static let homeBirth = Color(red: 50 / 255, green: 135 / 255, blue: 200 / 255)
    static let homeBaby = Color(red: 214 / 255, green: 139 / 255, blue: 73 / 255)
    static let homeSpiritSoft = Color(red: 150 / 255, green: 112 / 255, blue: 189 / 255)
    static let homeFabEnd = Color(red: 185 / 255, green: 81 / 255, blue: 150 / 255)

    static let background = white
    static let warmSurface = white
    static let accent = fuchsia
    static let accentWash = fuchsiaWash
}

struct PrimaryButton: View {
    var title: String
    var enabled = true
    var action: () -> Void

    var body: some View {
        Button(action: action) {
            Text(title)
                .font(YonababyFont.button)
                .lineLimit(1)
                .foregroundStyle(YonababyColor.white)
                .frame(maxWidth: .infinity)
                .frame(minHeight: 52)
                .background(enabled ? YonababyColor.fuchsia : YonababyColor.disabled)
                .clipShape(RoundedRectangle(cornerRadius: 14))
        }
        .buttonStyle(.plain)
        .disabled(!enabled)
        .accessibilityLabel(title)
    }
}

struct SecondaryButton: View {
    var title: String
    var enabled = true
    var action: () -> Void

    var body: some View {
        Button(action: action) {
            Text(title)
                .font(YonababyFont.button)
                .lineLimit(1)
                .foregroundStyle(enabled ? YonababyColor.deepFuchsia : YonababyColor.muted)
                .frame(maxWidth: .infinity)
                .frame(minHeight: 52)
                .background(enabled ? YonababyColor.fuchsiaWash : YonababyColor.white)
                .overlay(RoundedRectangle(cornerRadius: 14).stroke(YonababyColor.border, lineWidth: 1))
                .clipShape(RoundedRectangle(cornerRadius: 14))
        }
        .buttonStyle(.plain)
        .disabled(!enabled)
    }
}

struct QuietLink: View {
    var title: String
    var enabled = true
    var action: () -> Void

    var body: some View {
        Button(action: action) {
            Text(title)
                .font(YonababyFont.button)
                .foregroundStyle(enabled ? YonababyColor.deepFuchsia : YonababyColor.muted)
                .frame(minHeight: 44)
        }
        .buttonStyle(.plain)
        .disabled(!enabled)
    }
}

struct YonababyCard<Content: View>: View {
    var fill: Color = YonababyColor.white
    @ViewBuilder var content: () -> Content

    var body: some View {
        content()
            .frame(maxWidth: .infinity, alignment: .leading)
            .padding(16)
            .background(fill)
            .clipShape(RoundedRectangle(cornerRadius: 20))
            .overlay(RoundedRectangle(cornerRadius: 20).stroke(YonababyColor.border, lineWidth: 1))
    }
}

struct MenuRow: View {
    var title: String
    var action: () -> Void

    var body: some View {
        Button(action: action) {
            menuLabel(title)
        }
        .buttonStyle(.plain)
    }
}

func menuLabel(_ title: String) -> some View {
    VStack(spacing: 0) {
        HStack {
            Text(title)
                .font(YonababyFont.body)
                .foregroundStyle(YonababyColor.ink)
            Spacer()
            Text(L10n.commonDisclosure)
                .font(YonababyFont.rowChevron)
                .foregroundStyle(YonababyColor.deepFuchsia)
        }
        .padding(.horizontal, 16)
        .padding(.vertical, 16)
        Rectangle().fill(YonababyColor.divider).frame(height: 1)
    }
    .frame(maxWidth: .infinity)
    .background(YonababyColor.white)
    .clipShape(RoundedRectangle(cornerRadius: 16))
    .accessibilityLabel(title)
}

struct YonababyField: ViewModifier {
    func body(content: Content) -> some View {
        content
            .font(YonababyFont.bodyLarge)
            .padding(12)
            .background(YonababyColor.white)
            .overlay(RoundedRectangle(cornerRadius: 12).stroke(YonababyColor.border, lineWidth: 1))
    }
}

extension View {
    func yonababyField() -> some View {
        modifier(YonababyField())
    }
}

enum YonababyChrome {
    static func install() {
        let muted = UIColor(red: 116 / 255, green: 106 / 255, blue: 113 / 255, alpha: 1)
        let tabMuted = UIColor(YonababyColor.homeTextSecondary)
        let selected = UIColor(YonababyColor.homePrimary)
        let icon = UIColor(red: 140 / 255, green: 48 / 255, blue: 109 / 255, alpha: 1)
        let ink = UIColor(red: 48 / 255, green: 38 / 255, blue: 46 / 255, alpha: 1)
        let border = UIColor(red: 233 / 255, green: 221 / 255, blue: 229 / 255, alpha: 1)
        let caption = UIFont.systemFont(ofSize: 12, weight: .medium)
        let bar = UITabBarAppearance()
        bar.configureWithOpaqueBackground()
        bar.backgroundColor = .white
        bar.backgroundEffect = nil
        bar.shadowColor = border
        let item = UITabBarItemAppearance()
        item.normal.iconColor = tabMuted
        item.normal.titleTextAttributes = [.foregroundColor: tabMuted, .font: caption]
        item.selected.iconColor = selected
        item.selected.titleTextAttributes = [.foregroundColor: selected, .font: caption]
        bar.stackedLayoutAppearance = item
        bar.inlineLayoutAppearance = item
        bar.compactInlineLayoutAppearance = item
        let tab = UITabBar.appearance()
        tab.standardAppearance = bar
        tab.scrollEdgeAppearance = bar
        tab.isTranslucent = false
        tab.barTintColor = .white
        tab.unselectedItemTintColor = tabMuted
        tab.tintColor = selected
        tab.overrideUserInterfaceStyle = .light

        let nav = UINavigationBarAppearance()
        nav.configureWithOpaqueBackground()
        nav.backgroundColor = .white
        nav.backgroundEffect = nil
        nav.shadowColor = border
        nav.titleTextAttributes = [.foregroundColor: ink]
        let navigation = UINavigationBar.appearance()
        navigation.standardAppearance = nav
        navigation.scrollEdgeAppearance = nav
        navigation.compactAppearance = nav
        navigation.tintColor = muted
        navigation.isTranslucent = false
        navigation.overrideUserInterfaceStyle = .light

        UISwitch.appearance().onTintColor = icon
    }
}

extension View {
    func yonababyBars() -> some View {
        toolbarBackground(YonababyColor.white, for: .tabBar)
            .toolbarBackground(.visible, for: .tabBar)
            .toolbarColorScheme(.light, for: .tabBar)
            .toolbarBackground(YonababyColor.white, for: .navigationBar)
            .toolbarBackground(.visible, for: .navigationBar)
            .toolbarColorScheme(.light, for: .navigationBar)
    }
}

enum YonababyArt {
    static func image(_ name: String) -> UIImage? {
        for ext in ["png", "jpg"] {
            let url = Bundle.main.url(forResource: name, withExtension: ext, subdirectory: "Art")
                ?? Bundle.main.url(forResource: name, withExtension: ext)
            if let url, let image = UIImage(contentsOfFile: url.path) {
                return image
            }
        }
        return UIImage(named: name)
    }
}
