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
        VStack(alignment: .leading, spacing: 2) {
            HStack(alignment: .firstTextBaseline, spacing: 4) {
                Text(L10n.homeHaftaSayisi(String(week))).font(YonababyFont.homeWeek)
                Text(L10n.homeHaftaBirimi).font(YonababyFont.homeWeekUnit)
            }
            .foregroundStyle(YonababyColor.homeText)
            .lineLimit(1)
            .minimumScaleFactor(0.5)
            if !detail.isEmpty { Text(detail).font(YonababyFont.bodySmall) }
        }
        .padding(.vertical, 28)
        .foregroundStyle(YonababyColor.homePrimaryDark)
        .multilineTextAlignment(.leading)
        .containerRelativeFrame(.horizontal, alignment: .leading) { width, _ in max(0, (width - 32) * 0.56) }
    }

    private var detail: String {
        [
            day > 0 ? L10n.homeviewGun(String(day)) : nil,
            trimester.flatMap { (1...3).contains($0) ? L10n.homeviewTrimester(String($0)) : nil },
        ].compactMap { $0 }.joined(separator: " · ")
    }

    private var progress: some View {
        VStack(alignment: .leading, spacing: 10) {
            PregnancyProgressBar(share: HomeCopy.gestationShare(week: week, day: day))
            ViewThatFits(in: .horizontal) {
                HStack { due; Spacer(minLength: 8); remaining }
                VStack(alignment: .leading) { due; remaining }
            }
        }
        .foregroundStyle(YonababyColor.homePrimaryDark)
        .padding(16)
        .frame(maxWidth: .infinity, alignment: .leading)
        .background(YonababyColor.homeSurfacePink.opacity(0.82))
    }

    @ViewBuilder
    private var due: some View {
        if let dueDate { Text(verbatim: "\(L10n.homeTahminiDogum): \(dueDate)").font(YonababyFont.bodySmall) }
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
        GeometryReader { geo in
            ZStack(alignment: .leading) {
                Capsule().fill(YonababyColor.white)
                Capsule().fill(YonababyColor.homePrimary).frame(width: geo.size.width * shown)
            }
        }
        .frame(height: 8)
        .accessibilityHidden(true)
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
