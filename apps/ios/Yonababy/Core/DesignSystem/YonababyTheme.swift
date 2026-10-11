import SwiftUI
import UIKit

enum YonababyFont {
    static let display = Font.system(.largeTitle, weight: .bold)
    static let heroTitle = Font.system(.title, weight: .semibold)
    static let screenTitle = Font.system(.title2, weight: .semibold)
    static let sectionTitle = Font.system(.title3, weight: .semibold)
    static let cardTitle = Font.system(.headline, weight: .semibold)
    static let bodyLarge = Font.system(.body)
    static let body = Font.system(.subheadline)
    static let bodySmall = Font.system(.footnote)
    static let button = Font.system(.subheadline, weight: .semibold)
    static let caption = Font.system(.caption)
    static let badge = Font.system(.caption2, weight: .semibold)
    static let arabic = Font.system(.title2)
    static let weekNumber = Font.system(.largeTitle, weight: .bold)
    static let statValue = Font.system(.title2, weight: .semibold)
    static let dhikrCounter = Font.system(size: 64, weight: .semibold)
    static let notificationBadge = Font.system(size: 9, weight: .bold)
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
            HStack {
                Text(title)
                    .font(YonababyFont.cardTitle)
                    .foregroundStyle(YonababyColor.ink)
                Spacer()
                Text("›")
                    .font(.system(size: 18))
                    .foregroundStyle(YonababyColor.deepFuchsia)
            }
            .padding(.horizontal, 16)
            .padding(.vertical, 16)
            .frame(maxWidth: .infinity)
            .background(YonababyColor.white)
            .clipShape(RoundedRectangle(cornerRadius: 16))
        }
        .buttonStyle(.plain)
    }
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
