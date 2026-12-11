import SwiftUI

struct SpiritHeroSection: View {
    var pill: String?
    @ScaledMetric(relativeTo: .caption) private var textScale: CGFloat = 1
    @State private var width: CGFloat = 0

    var body: some View {
        Group {
            if width / textScale >= 330 {
                ZStack(alignment: .leading) {
                    art(width * 0.47, 190).frame(maxWidth: .infinity, alignment: .trailing)
                    text(noteWidth: width * 0.53).frame(width: width * 0.66, alignment: .leading)
                }
                .frame(minHeight: 190)
            } else {
                VStack(alignment: .leading, spacing: 8) {
                    text(noteWidth: nil)
                    art(width, 150)
                }
            }
        }
        .frame(maxWidth: .infinity, alignment: .leading)
        .onGeometryChange(for: CGFloat.self) { $0.size.width } action: { width = $0 }
    }

    private func text(noteWidth: CGFloat?) -> some View {
        VStack(alignment: .leading, spacing: 8) {
            if let pill {
                Text(pill)
                    .font(YonababyFont.homeLabel)
                    .foregroundStyle(YonababyColor.homePrimaryDark)
                    .padding(.horizontal, 12)
                    .padding(.vertical, 6)
                    .background(YonababyColor.white, in: Capsule())
            }
            HStack(alignment: .bottom, spacing: 4) {
                Text(L10n.spiritualjourneyviewBugununNmaneviYolculugu)
                    .font(YonababyFont.homeGreeting)
                    .foregroundStyle(YonababyColor.homeText)
                    .fixedSize(horizontal: false, vertical: true)
                    .accessibilityAddTraits(.isHeader)
                Image(systemName: "heart")
                    .font(.system(size: 20))
                    .foregroundStyle(YonababyColor.homeSecondary)
                    .padding(.bottom, 6)
                    .accessibilityHidden(true)
            }
            Text(L10n.spiritualjourneyviewBugunKendineAyirdiginBirkacDakikaSeninVeBebegin)
                .font(YonababyFont.bodySmall)
                .foregroundStyle(YonababyColor.homeTextSecondary)
                .fixedSize(horizontal: false, vertical: true)
                .frame(width: noteWidth, alignment: .leading)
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
            ViewThatFits(in: .horizontal) {
                HStack(spacing: 8) { cards }.fixedSize(horizontal: false, vertical: true)
                VStack(spacing: 8) { cards }
            }
        }
    }

    @ViewBuilder
    private var cards: some View {
        card(L10n.spiritfavoritessheetKaydettiklerim, Image(systemName: "heart"), YonababyColor.homeHealth, YonababyColor.homeSurfacePink, savedCount, onSaved)
        card(L10n.spiritualjourneyviewZikirmatik, Image("SpiritBeads"), YonababyColor.homeSpirit, YonababyColor.homeSurfaceGreen, 0, onCounter)
    }

    private func card(_ title: String, _ icon: Image, _ tint: Color, _ wash: Color, _ count: Int, _ action: @escaping () -> Void) -> some View {
        Button(action: action) {
            HStack(spacing: 8) {
                icon.font(.system(size: 18)).foregroundStyle(tint).frame(width: 40, height: 40).background(YonababyColor.white.opacity(0.75), in: Circle())
                VStack(alignment: .leading, spacing: 0) {
                    Text(title).font(YonababyFont.button).foregroundStyle(YonababyColor.homeText).lineLimit(1).minimumScaleFactor(0.8)
                    if count > 0 {
                        Text(L10n.spiritKayitSayisi(String(count))).font(YonababyFont.homeLabel).foregroundStyle(YonababyColor.homeTextSecondary).lineLimit(1)
                    }
                }
                Spacer(minLength: 0)
                Image(systemName: "chevron.right").font(.system(size: 12, weight: .semibold)).foregroundStyle(tint).accessibilityHidden(true)
            }
            .padding(10)
            .frame(maxWidth: .infinity, maxHeight: .infinity)
            .background(wash, in: RoundedRectangle(cornerRadius: 20))
        }
        .buttonStyle(HomePressStyle())
    }
}
