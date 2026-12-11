import SwiftUI

struct SpiritHeroSection: View {
    var pill: String?
    @ScaledMetric(relativeTo: .caption) private var textScale: CGFloat = 1
    @State private var width: CGFloat = 0

    var body: some View {
        Group {
            if width / textScale >= 330 {
                ZStack(alignment: .leading) {
                    art(width * 0.47, 160).frame(maxWidth: .infinity, alignment: .trailing)
                    text.frame(width: width * 0.66, alignment: .leading)
                }
                .frame(minHeight: 160)
            } else {
                VStack(alignment: .leading, spacing: 8) {
                    text
                    art(width, 130)
                }
            }
        }
        .frame(maxWidth: .infinity, alignment: .leading)
        .onGeometryChange(for: CGFloat.self) { $0.size.width } action: { width = $0 }
    }

    private var text: some View {
        VStack(alignment: .leading, spacing: 8) {
            if let pill {
                Text(pill)
                    .font(YonababyFont.homeLabel)
                    .foregroundStyle(YonababyColor.homePrimaryDark)
                    .padding(.horizontal, 12)
                    .padding(.vertical, 6)
                    .background(YonababyColor.white, in: Capsule())
            }
            Text(L10n.spiritualjourneyviewBugununNmaneviYolculugu)
                .font(YonababyFont.homeGreeting)
                .foregroundStyle(YonababyColor.homeText)
                .fixedSize(horizontal: false, vertical: true)
                .accessibilityAddTraits(.isHeader)
        }
    }

    /// Kenarları eriyen çizim; ekran zemininden ayrı bir kutu gibi durmaz.
    @ViewBuilder
    private func art(_ width: CGFloat, _ height: CGFloat) -> some View {
        if width > 0, let image = YonababyArt.image("manevi_yolculuk") {
            let scaled = max(width, height * image.size.width / image.size.height)
            Image(uiImage: image)
                .resizable()
                .scaledToFill()
                .frame(width: scaled, height: height)
                .offset(x: (width - scaled) * 0.2)
                .frame(width: width, height: height)
                .clipShape(UnevenRoundedRectangle(topLeadingRadius: 88, bottomLeadingRadius: 28, bottomTrailingRadius: 28, topTrailingRadius: 88))
                .mask(LinearGradient(stops: [.init(color: .clear, location: 0), .init(color: .black, location: 0.28), .init(color: .black, location: 0.9), .init(color: .black.opacity(0.4), location: 1)], startPoint: .leading, endPoint: .trailing))
                .mask(LinearGradient(stops: [.init(color: .black.opacity(0.5), location: 0), .init(color: .black, location: 0.12), .init(color: .black, location: 0.82), .init(color: .clear, location: 1)], startPoint: .top, endPoint: .bottom))
                .accessibilityElement()
                .accessibilityLabel(L10n.spiritualjourneyviewSakinBirAnneCizimi)
                .accessibilityAddTraits(.isImage)
        }
    }
}

/// iOS'ta keşfet, geçmiş ve okuma ayarı ekranı yoktur; yalnız çalışan araçlar listelenir.
struct SpiritLibrarySection: View {
    var savedCount: Int
    var onSaved: () -> Void
    var onCounter: () -> Void

    var body: some View {
        VStack(alignment: .leading, spacing: 12) {
            Text(L10n.spiritKutuphanem)
                .font(YonababyFont.homeSection)
                .foregroundStyle(YonababyColor.homeText)
                .accessibilityAddTraits(.isHeader)
            VStack(spacing: 0) {
                row(L10n.spiritfavoritessheetKaydettiklerim, Image(systemName: "heart"), savedCount, onSaved)
                RowDivider()
                row(L10n.spiritualjourneyviewZikirmatik, Image("SpiritBeads"), 0, onCounter)
            }
            .homeSurface(radius: 18)
        }
    }

    private func row(_ title: String, _ icon: Image, _ count: Int, _ action: @escaping () -> Void) -> some View {
        Button(action: action) {
            HStack(spacing: 12) {
                icon.font(.system(size: 18)).foregroundStyle(YonababyColor.homePrimary).frame(width: 24).accessibilityHidden(true)
                Text(title).font(YonababyFont.cardTitle).foregroundStyle(YonababyColor.homeText).frame(maxWidth: .infinity, alignment: .leading)
                if count > 0 {
                    Text(L10n.spiritKayitSayisi(String(count))).font(YonababyFont.homeLabel).foregroundStyle(YonababyColor.homeTextSecondary)
                }
                RowChevron()
            }
            .multilineTextAlignment(.leading)
            .padding(.horizontal, 16)
            .padding(.vertical, 12)
            .frame(minHeight: 52)
        }
        .buttonStyle(HomePressStyle())
    }
}
