import SwiftUI

/// Her içerik türünün renk kimliği.
struct SpiritStyle {
    var icon: Image
    var tint: Color
    var wash: Color

    static func of(_ id: String) -> SpiritStyle {
        typealias C = YonababyColor
        switch id {
        case "reading": return SpiritStyle(icon: Image(systemName: "book"), tint: C.homeCalendar, wash: C.homeSurfaceLavender)
        case "prayer": return SpiritStyle(icon: Image("HomeDua"), tint: C.homeHealth, wash: C.homeSurfacePink)
        case "reflection": return SpiritStyle(icon: Image(systemName: "heart"), tint: C.homeBirth, wash: C.homeSurfaceBlueSoft)
        case "dhikr": return SpiritStyle(icon: Image("SpiritBeads"), tint: C.homeSpirit, wash: C.homeSurfaceGreen)
        default: return SpiritStyle(icon: Image(systemName: "leaf"), tint: C.homeNutrition, wash: C.homeSurfaceGreenSoft)
        }
    }
}

/// Günün ayeti öne çıkan kartta, diğer içerikler ortak kartın satırlarında durur.
/// Favori ve paylaşım detay ekranındadır.
struct SpiritMomentView: View {
    var stop: SpiritStop
    var card: SpiritCard?
    var refreshing: Bool
    var session: DhikrSession
    var onRefresh: () -> Void
    var onOpen: () -> Void
    @Environment(\.accessibilityReduceMotion) private var reduceMotion
    @ScaledMetric(relativeTo: .caption) private var textScale: CGFloat = 1
    @State private var width: CGFloat = 0

    private var opens: Bool { stop.id == "dhikr" || card != nil }

    var body: some View {
        Group {
            if stop.id == "reading" { verse } else { row }
        }
        .contentShape(Rectangle())
        .onTapGesture { if opens { onOpen() } }
        .accessibilityElement(children: .contain)
        .animation(reduceMotion ? nil : .easeInOut(duration: 0.25), value: card?.id)
    }

    private var row: some View {
        let style = SpiritStyle.of(stop.id)
        return HStack(spacing: 12) {
            style.icon
                .font(.system(size: 18))
                .foregroundStyle(style.tint)
                .frame(width: 40, height: 40)
                .background(style.wash, in: Circle())
                .accessibilityHidden(true)
            VStack(alignment: .leading, spacing: 2) {
                heading
                preview(rowText, lines: 2).id(card?.id).transition(.opacity)
            }
            .frame(maxWidth: .infinity, alignment: .leading)
            if card != nil, stop.id != "dhikr", stop.id != "baby" { refresh } else if opens { RowChevron().padding(.horizontal, 18) }
        }
        .padding(.leading, 16)
        .padding(.vertical, 12)
        .padding(.trailing, 4)
    }

    private var verse: some View {
        let style = SpiritStyle.of(stop.id)
        // Dar ekranda ve büyük yazıda süs çizimi metne yer bırakmak için çekilir.
        let roomy = width / textScale >= 320
        return VStack(alignment: .leading, spacing: 0) {
            HStack(spacing: 0) {
                heading.frame(maxWidth: .infinity, alignment: .leading)
                if card != nil { refresh }
            }
            .frame(minHeight: 48)
            VStack(alignment: .leading, spacing: 6) {
                if let arabic = stop.arabic, !arabic.isEmpty {
                    Text(SpiritualJourneyCopy.arabicPreview(arabic))
                        .font(YonababyFont.arabic)
                        .lineSpacing(8)
                        .foregroundStyle(YonababyColor.homeText)
                        .multilineTextAlignment(.trailing)
                        .fixedSize(horizontal: false, vertical: true)
                        .frame(maxWidth: .infinity, alignment: .trailing)
                }
                preview(stop.empty ? stop.heading : stop.detail, lines: 3).padding(.trailing, roomy ? 92 : 0)
                if let reference = SpiritualJourneyCopy.verseReference(card) {
                    Text(reference).font(YonababyFont.homeLabel).foregroundStyle(YonababyColor.homeCalendar)
                }
            }
            .padding(.trailing, 16)
            .id(card?.id)
            .transition(.opacity)
        }
        .padding(.leading, 16)
        .padding(.bottom, 16)
        .frame(maxWidth: .infinity, alignment: .leading)
        .background(alignment: .bottomTrailing) {
            if roomy { Image("SpiritArtMosque").resizable().frame(width: 108, height: 99).accessibilityHidden(true) }
        }
        .background(style.wash)
        .clipShape(RoundedRectangle(cornerRadius: 22))
        .onGeometryChange(for: CGFloat.self) { $0.size.width } action: { width = $0 }
    }

    private var heading: some View {
        Text(title)
            .font(YonababyFont.cardTitle)
            .foregroundStyle(YonababyColor.homeText)
            .fixedSize(horizontal: false, vertical: true)
            .accessibilityAddTraits(.isHeader)
    }

    private var rowText: String {
        if stop.empty { return stop.heading }
        if stop.id == "dhikr" {
            // Açık sayaç günün zikriyle aynı olmayabilir; bu yüzden adıyla yazılır.
            if session.count > 0, !session.completed { return "\(session.name) · \(session.count) / \(session.target)" }
            return stop.heading
        }
        return stop.detail.isEmpty ? stop.heading : stop.detail
    }

    /// Kartın tamamı dokunulur; ekran okuyucu eylemi bu düğmeden duyar.
    @ViewBuilder
    private func preview(_ text: String, lines: Int) -> some View {
        let label = Text(text)
            .font(YonababyFont.bodySmall)
            .foregroundStyle(YonababyColor.homeTextSecondary)
            .lineLimit(lines)
            .multilineTextAlignment(.leading)
            .fixedSize(horizontal: false, vertical: true)
        if opens {
            Button(action: onOpen) { label }
                .buttonStyle(.plain)
                .accessibilityHint(stop.id == "dhikr" ? L10n.spiritualjourneyviewZikirmatigiAc : L10n.spiritualjourneyviewDevaminiOku)
                .accessibilityIdentifier(stop.id == "dhikr" ? "spirit.open.dhikr" : "spirit.open.\(stop.id).\(card?.id ?? "")")
        } else {
            label
        }
    }

    private var refresh: some View {
        Button(action: onRefresh) {
            Group {
                if refreshing {
                    ProgressView().controlSize(.small)
                } else {
                    Image(systemName: "arrow.clockwise").font(.system(size: 16)).foregroundStyle(YonababyColor.homeTextSecondary)
                }
            }
            .frame(width: 48, height: 48)
            .contentShape(Rectangle())
        }
        .buttonStyle(.plain)
        .disabled(refreshing)
        .accessibilityLabel(refreshLabel)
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
