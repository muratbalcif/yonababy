import SwiftUI

struct HomeHeader: View {
    var unread: Int
    var onNotifications: () -> Void
    var onProfile: () -> Void

    var body: some View {
        HStack(spacing: 8) {
            BrandMark()
                .stroke(YonababyColor.homeSecondary, style: StrokeStyle(lineWidth: 2.4, lineCap: .round, lineJoin: .round))
                .frame(width: 32, height: 32)
                .accessibilityHidden(true)
            (Text(L10n.homeBrandFirst).foregroundColor(YonababyColor.homePrimaryDark)
                + Text(L10n.homeBrandSecond).foregroundColor(YonababyColor.homeSecondary))
                .font(YonababyFont.homeBrand)
                .lineLimit(1)
                .minimumScaleFactor(0.6)
            Spacer(minLength: 0)
            button("bell", unread > 0 ? L10n.communityviewBildirimlerOkunmamis(String(unread)) : L10n.yonababyappBildirimler, onNotifications)
                .overlay(alignment: .topTrailing) {
                    if unread > 0 {
                        Circle().fill(YonababyColor.homeSecondary)
                            .stroke(YonababyColor.white, lineWidth: 1.5)
                            .frame(width: 10, height: 10)
                            .padding(6)
                            .transition(.opacity)
                            .allowsHitTesting(false)
                    }
                }
                .animation(.easeOut(duration: 0.2), value: unread > 0)
            button("person", L10n.yonababyappProfil, onProfile)
        }
    }

    private func button(_ symbol: String, _ label: String, _ action: @escaping () -> Void) -> some View {
        Button(action: action) {
            Image(systemName: symbol)
                .font(.system(size: 18))
                .foregroundStyle(YonababyColor.homeText)
                .frame(width: 40, height: 40)
                .homeSurface(radius: 20)
                .frame(width: 48, height: 48)
        }
        .buttonStyle(HomePressStyle())
        .accessibilityLabel(label)
    }
}

struct PersonalizedGreeting: View {
    var hello: String

    var body: some View {
        VStack(alignment: .leading, spacing: 4) {
            Text(hello)
                .font(YonababyFont.homeGreeting)
                .foregroundStyle(YonababyColor.homeText)
                .accessibilityAddTraits(.isHeader)
            Text(L10n.homeYolculuk)
                .font(YonababyFont.bodySmall)
                .foregroundStyle(YonababyColor.homeTextSecondary)
        }
        .fixedSize(horizontal: false, vertical: true)
    }
}

/// Android'deki `ic_home_brand` ile aynı 24 birimlik çizim.
private struct BrandMark: Shape {
    func path(in rect: CGRect) -> Path {
        func p(_ x: CGFloat, _ y: CGFloat) -> CGPoint { CGPoint(x: rect.minX + x / 24 * rect.width, y: rect.minY + y / 24 * rect.height) }
        var path = Path()
        path.move(to: p(12, 21))
        path.addCurve(to: p(2, 8.4), control1: p(5, 16.2), control2: p(2, 12.6))
        path.addCurve(to: p(7, 3), control1: p(2, 5), control2: p(4.4, 3))
        path.addCurve(to: p(12, 6), control1: p(9.2, 3), control2: p(11, 4.2))
        path.addCurve(to: p(17, 3), control1: p(13, 4.2), control2: p(14.8, 3))
        path.addCurve(to: p(22, 8.4), control1: p(19.6, 3), control2: p(22, 5))
        path.addCurve(to: p(12, 21), control1: p(22, 12.6), control2: p(19, 16.2))
        path.closeSubpath()
        path.move(to: p(6.2, 15.6))
        path.addCurve(to: p(12.6, 10.8), control1: p(6.6, 12.2), control2: p(9.6, 10.2))
        path.addCurve(to: p(14.8, 15.8), control1: p(15.4, 11.4), control2: p(16.4, 14))
        path.addCurve(to: p(9.6, 15.6), control1: p(13.4, 17.4), control2: p(10.8, 17.2))
        return path
    }
}
