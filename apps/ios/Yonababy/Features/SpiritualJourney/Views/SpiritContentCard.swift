import SwiftUI

/// Her içerik türünün renk kimliği. Çizimler Android'deki `spirit_art_*` ile aynıdır.
struct SpiritStyle {
    var icon: Image
    var art: String
    var tint: Color
    var wash: Color
    var glow: Color

    static func of(_ id: String) -> SpiritStyle {
        typealias C = YonababyColor
        switch id {
        case "reading": return SpiritStyle(icon: Image(systemName: "book"), art: "SpiritArtMosque", tint: C.homeCalendar, wash: C.homeSurfaceLavender, glow: C.homeSurfaceLavender)
        case "prayer": return SpiritStyle(icon: Image("HomeDua"), art: "SpiritArtHands", tint: C.homeHealth, wash: C.homeSurfacePink, glow: C.homeSurfacePeach)
        case "reflection": return SpiritStyle(icon: Image(systemName: "heart"), art: "SpiritArtBook", tint: C.homeBirth, wash: C.homeSurfaceBlueSoft, glow: C.homeSurfaceSpirit)
        case "dhikr": return SpiritStyle(icon: Image("SpiritBeads"), art: "SpiritArtBeads", tint: C.homeSpirit, wash: C.homeSurfaceGreen, glow: C.homeSurfaceGreen)
        default: return SpiritStyle(icon: Image(systemName: "leaf"), art: "SpiritArtLeaf", tint: C.homeNutrition, wash: C.homeSurfaceGreenSoft, glow: C.homeSurfaceGreenSoft)
        }
    }
}

struct SpiritContentCard: View {
    var stop: SpiritStop
    var card: SpiritCard?
    var saved: Bool
    var refreshing: Bool
    var session: DhikrSession
    var onRefresh: () -> Void
    var onFavorite: (String) -> Void
    var onOpen: () -> Void
    @Environment(\.accessibilityReduceMotion) private var reduceMotion
    @ScaledMetric(relativeTo: .caption) private var textScale: CGFloat = 1
    @State private var width: CGFloat = 0

    var body: some View {
        let style = SpiritStyle.of(stop.id)
        // Dar ekranda ve büyük yazıda süs çizimi metne yer bırakmak için çekilir.
        let roomy = width / textScale >= 320
        HStack(alignment: .top, spacing: 12) {
            style.icon
                .font(.system(size: 20))
                .foregroundStyle(style.tint)
                .frame(width: 44, height: 44)
                .background(style.wash, in: Circle())
                .padding(.top, 14)
                .accessibilityHidden(true)
            VStack(alignment: .leading, spacing: 0) {
                HStack(spacing: 0) {
                    Text(title)
                        .font(YonababyFont.cardTitle)
                        .foregroundStyle(YonababyColor.homeText)
                        .fixedSize(horizontal: false, vertical: true)
                        .frame(maxWidth: .infinity, alignment: .leading)
                        .padding(.vertical, 8)
                        .accessibilityAddTraits(.isHeader)
                    actions
                }
                .frame(minHeight: 48)
                ZStack(alignment: .topLeading) {
                    content
                        .id(card?.id)
                        .transition(.opacity)
                }
                .padding(.trailing, roomy ? 84 : 14)
                .animation(reduceMotion ? nil : .easeInOut(duration: 0.25), value: card?.id)
            }
        }
        .padding(.leading, 14)
        .padding(.bottom, 12)
        .frame(maxWidth: .infinity, alignment: .leading)
        .background(alignment: .bottomTrailing) {
            if roomy { Image(style.art).resizable().frame(width: 108, height: 99).accessibilityHidden(true) }
        }
        .background(LinearGradient(stops: [.init(color: YonababyColor.white, location: 0.45), .init(color: style.glow.opacity(0.75), location: 1)], startPoint: .leading, endPoint: .trailing))
        .clipShape(RoundedRectangle(cornerRadius: 22))
        .homeSurface(radius: 22)
        .onGeometryChange(for: CGFloat.self) { $0.size.width } action: { width = $0 }
        .contentShape(RoundedRectangle(cornerRadius: 22))
        .onTapGesture { if opens { onOpen() } }
        .accessibilityElement(children: .contain)
    }

    private var opens: Bool { stop.id == "dhikr" || card != nil }

    @ViewBuilder
    private var content: some View {
        VStack(alignment: .leading, spacing: 4) {
            if !stop.empty, ["intention", "dhikr", "baby"].contains(stop.id), !stop.heading.isEmpty, stop.heading != title {
                Text(stop.heading).font(YonababyFont.cardTitle).foregroundStyle(YonababyColor.homeText).lineLimit(2)
            }
            if let arabic = stop.arabic, !arabic.isEmpty {
                Text(SpiritualJourneyCopy.arabicPreview(arabic))
                    .font(YonababyFont.arabic)
                    .lineSpacing(8)
                    .foregroundStyle(YonababyColor.homeText)
                    .multilineTextAlignment(.trailing)
                    .fixedSize(horizontal: false, vertical: true)
                    .frame(maxWidth: .infinity, alignment: .trailing)
            }
            if !stop.detail.isEmpty || stop.empty {
                Text(stop.empty ? stop.heading : stop.detail)
                    .font(YonababyFont.bodySmall)
                    .foregroundStyle(YonababyColor.homeTextSecondary)
                    .lineLimit(stop.arabic == nil ? 3 : 2)
                    .fixedSize(horizontal: false, vertical: true)
            }
            if let reference = stop.id == "reading" ? SpiritualJourneyCopy.verseReference(card) : nil {
                Text(reference).font(YonababyFont.homeLabel).foregroundStyle(YonababyColor.homeCalendar)
            }
            if stop.id == "dhikr", session.count > 0 { progress }
            if opens {
                Button(action: onOpen) {
                    Text(follow)
                        .font(YonababyFont.button)
                        .foregroundStyle(YonababyColor.homePrimary)
                        .multilineTextAlignment(.leading)
                }
                .buttonStyle(.plain)
                .accessibilityIdentifier(stop.id == "dhikr" ? "spirit.open.dhikr" : "spirit.open.\(stop.id).\(card?.id ?? "")")
            }
        }
        .frame(maxWidth: .infinity, alignment: .leading)
    }

    private var follow: String {
        switch stop.id {
        case "dhikr": session.count > 0 && !session.completed ? L10n.spiritKaldiginYerden : L10n.spiritualjourneyviewZikirmatigiAc
        case "reflection": L10n.spiritualjourneyviewTumunuOku
        default: L10n.spiritualjourneyviewDevaminiOku
        }
    }

    /// Zikirmatikte açık olan sayacı gösterir; günün zikriyle aynı olmayabileceği için adı da yazar.
    private var progress: some View {
        HStack(spacing: 10) {
            ZStack {
                Circle().stroke(YonababyColor.homeSurfaceGreen, lineWidth: 4)
                Circle()
                    .trim(from: 0, to: session.target > 0 ? CGFloat(session.count) / CGFloat(session.target) : 0)
                    .stroke(YonababyColor.homeSpirit, style: StrokeStyle(lineWidth: 4, lineCap: .round))
                    .rotationEffect(.degrees(-90))
            }
            .frame(width: 30, height: 30)
            .animation(reduceMotion ? nil : .easeOut(duration: 0.25), value: session.count)
            .accessibilityHidden(true)
            VStack(alignment: .leading, spacing: 0) {
                Text(session.name).font(YonababyFont.button).foregroundStyle(YonababyColor.homeText)
                Text(verbatim: "\(session.count) / \(session.target)").font(YonababyFont.homeLabel).foregroundStyle(YonababyColor.homeTextSecondary)
            }
        }
        .padding(.vertical, 4)
        .accessibilityElement(children: .combine)
    }

    @ViewBuilder
    private var actions: some View {
        if let card, stop.id != "dhikr" {
            Button { onFavorite(card.id) } label: {
                Image(systemName: saved ? "heart.fill" : "heart")
                    .font(.system(size: 18))
                    .foregroundStyle(YonababyColor.homePrimary)
                    .contentTransition(reduceMotion ? .identity : .symbolEffect(.replace))
                    .frame(width: 48, height: 48)
                    .contentShape(Rectangle())
            }
            .buttonStyle(.plain)
            .accessibilityLabel(saved ? L10n.spiritualjourneyviewKaydedildiKaldirmakIcinDokun : L10n.hospitalbagviewKaydet)
            Button(action: onRefresh) {
                Group {
                    if refreshing {
                        ProgressView().controlSize(.small)
                    } else {
                        Image(systemName: "arrow.clockwise").font(.system(size: 17)).foregroundStyle(YonababyColor.homeTextSecondary)
                    }
                }
                .frame(width: 48, height: 48)
                .contentShape(Rectangle())
            }
            .buttonStyle(.plain)
            .disabled(refreshing)
            .accessibilityLabel(refreshLabel)
        }
    }

    private var title: String {
        switch stop.id {
        case "intention": L10n.spiritualjourneyviewBugununNiyeti
        case "prayer": L10n.spiritualjourneyviewBugununDuasi
        case "reading": stop.label == L10n.spiritualjourneymodelsAyet ? L10n.spiritualjourneyviewBugununAyeti : L10n.spiritualjourneyviewBugununOkumasi
        case "reflection": L10n.spiritualjourneyviewBugunDusun
        case "dhikr": L10n.spiritGununZikri
        case "baby": L10n.spiritualjourneymodelsKucukAdim
        default: stop.label
        }
    }

    private var refreshLabel: String {
        switch stop.id {
        case "prayer": L10n.spiritualjourneyviewDuayiYenile
        case "reading": L10n.spiritualjourneyviewAyetiYenile
        case "intention": L10n.spiritualjourneyviewNiyetiYenile
        case "reflection": L10n.spiritualjourneyviewBugunDusunIceriginiYenile
        default: L10n.spiritualjourneyviewIcerigiYenile
        }
    }
}
