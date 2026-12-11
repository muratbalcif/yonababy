import SwiftUI

struct PregnancyHeroCard: View {
    var week: Int
    var day: Int
    var trimester: Int?
    var dueDate: String?
    var daysRemaining: Int?
    var onOpen: () -> Void

    var body: some View {
        Button(action: onOpen) {
            VStack(spacing: 0) {
                facts
                    .padding(16)
                    .frame(maxWidth: .infinity, alignment: .leading)
                    .background { HeroArt(week: week) }
                progress
            }
            .background(LinearGradient(colors: YonababyColor.homeHeroGradient, startPoint: .leading, endPoint: .trailing))
            .clipShape(RoundedRectangle(cornerRadius: 26))
            .shadow(color: YonababyColor.homePrimary.opacity(0.14), radius: 10, y: 4)
        }
        .buttonStyle(HomePressStyle())
        .accessibilityElement(children: .combine)
        .accessibilityAddTraits(.isButton)
        .accessibilityHint(L10n.homeviewBuHaftayiKesfet)
    }

    private var facts: some View {
        VStack(alignment: .leading, spacing: 10) {
            HStack(spacing: 6) {
                Image(systemName: "heart.fill").font(.system(size: 12)).foregroundStyle(YonababyColor.homePrimary)
                Text(L10n.homeviewGebelikYolculugum).font(YonababyFont.homeLabel)
            }
            .padding(.horizontal, 12)
            .padding(.vertical, 6)
            .background(YonababyColor.white.opacity(0.85), in: Capsule())
            VStack(alignment: .leading, spacing: 2) {
                HStack(alignment: .firstTextBaseline, spacing: 4) {
                    Text(L10n.homeHaftaSayisi(String(week))).font(YonababyFont.homeWeek)
                    Text(L10n.homeHaftaBirimi).font(YonababyFont.homeWeekUnit)
                }
                .foregroundStyle(YonababyColor.homeText)
                .lineLimit(1)
                .minimumScaleFactor(0.5)
                if day > 0 {
                    Text(L10n.homeviewGun(String(day))).font(YonababyFont.bodySmall)
                }
                if let trimester, (1...3).contains(trimester) {
                    HStack(spacing: 4) {
                        Image(systemName: "leaf").font(.system(size: 13))
                        Text(L10n.homeviewTrimester(String(trimester))).font(YonababyFont.homeLabel)
                    }
                }
            }
            if let dueDate {
                HStack(spacing: 8) {
                    Image(systemName: "calendar")
                        .font(.system(size: 16))
                        .frame(width: 36, height: 36)
                        .background(YonababyColor.white.opacity(0.55), in: Circle())
                    VStack(alignment: .leading, spacing: 0) {
                        Text(L10n.homeTahminiDogum).font(YonababyFont.homeLabel)
                        Text(dueDate).font(YonababyFont.cardTitle).foregroundStyle(YonababyColor.homeText)
                    }
                }
            }
        }
        .foregroundStyle(YonababyColor.homePrimaryDark)
        .multilineTextAlignment(.leading)
        .containerRelativeFrame(.horizontal, alignment: .leading) { width, _ in max(0, (width - 32) * 0.56) }
    }

    private var progress: some View {
        VStack(alignment: .leading, spacing: 8) {
            ViewThatFits(in: .horizontal) {
                HStack { progressTitle; Spacer(minLength: 8); remaining }
                VStack(alignment: .leading) { progressTitle; remaining }
            }
            PregnancyProgressBar(share: HomeCopy.gestationShare(week: week, day: day))
            HStack(spacing: 4) {
                Image(systemName: "info.circle").font(.system(size: 12))
                Text(L10n.homeviewTakvimIlerlemesiTibbiBirOlcuDegildir)
                    .font(YonababyFont.homeLabel)
                    .multilineTextAlignment(.leading)
            }
        }
        .foregroundStyle(YonababyColor.homePrimaryDark)
        .padding(.horizontal, 16)
        .padding(.vertical, 12)
        .frame(maxWidth: .infinity, alignment: .leading)
        .background(YonababyColor.homeSurfacePink.opacity(0.82))
    }

    private var progressTitle: some View {
        Text(L10n.homeviewYolculugunIlerlemesi).font(YonababyFont.bodySmall).lineLimit(1)
    }

    @ViewBuilder
    private var remaining: some View {
        if let daysRemaining, daysRemaining >= 0 {
            Text(L10n.homeviewGunKaldi(String(daysRemaining)))
                .font(YonababyFont.button)
                .foregroundStyle(YonababyColor.homeText)
                .lineLimit(1)
        }
    }
}

struct PregnancyProgressBar: View {
    var share: Double
    @Environment(\.accessibilityReduceMotion) private var reduceMotion
    @State private var shown = 0.0

    var body: some View {
        HStack(spacing: 8) {
            GeometryReader { geo in
                ZStack(alignment: .leading) {
                    Capsule().fill(YonababyColor.white)
                    Capsule().fill(YonababyColor.homePrimary).frame(width: geo.size.width * shown)
                }
            }
            .frame(height: 10)
            .accessibilityHidden(true)
            Text(L10n.homeYuzde(String(Int((share * 100).rounded()))))
                .font(YonababyFont.homeLabel)
                .padding(.horizontal, 8)
                .padding(.vertical, 3)
                .background(YonababyColor.white, in: Capsule())
        }
        .onAppear { move() }
        .onChange(of: share) { move() }
    }

    private func move() {
        withAnimation(reduceMotion ? nil : .easeOut(duration: 0.3)) { shown = share }
    }
}

/// Koyu zeminli hafta çizimini kart pembesiyle karıştırır ve sol kenarını eritir; yeni görsel gerekmez.
private struct HeroArt: View {
    var week: Int

    var body: some View {
        if let art = YonababyArt.image("week_baby_\(week)") {
            GeometryReader { geo in
                let width = geo.size.width * 0.68
                Color(red: 0.60, green: 0.22, blue: 0.43)
                    .overlay {
                        Image(uiImage: art)
                            .resizable()
                            .scaledToFill()
                            .blendMode(.screen)
                    }
                    .compositingGroup()
                    .frame(width: width, height: geo.size.height)
                    .clipped()
                    .mask(LinearGradient(stops: [.init(color: .clear, location: 0), .init(color: .black, location: 0.45)], startPoint: .leading, endPoint: .trailing))
                    .frame(maxWidth: .infinity, alignment: .trailing)
            }
            .accessibilityHidden(true)
        }
    }
}
