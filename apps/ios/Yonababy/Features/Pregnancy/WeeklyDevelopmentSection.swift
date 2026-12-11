import SwiftUI

struct DevelopmentSegmentedControl: View {
    @Binding var mother: Bool
    @Environment(\.accessibilityReduceMotion) private var reduceMotion

    var body: some View {
        HStack(spacing: 4) {
            segment(false, L10n.babyBaslik, "heart")
            segment(true, L10n.babyBenimVucudum, "figure.stand")
        }
        .padding(4)
        .fixedSize(horizontal: false, vertical: true)
        .background(YonababyColor.homeSurfaceLavender, in: RoundedRectangle(cornerRadius: 20))
        .animation(reduceMotion ? nil : .easeInOut(duration: 0.2), value: mother)
    }

    private func segment(_ value: Bool, _ label: String, _ symbol: String) -> some View {
        let on = value == mother
        return Button { mother = value } label: {
            HStack(spacing: 6) {
                Image(systemName: symbol).font(.system(size: 16))
                Text(label).font(YonababyFont.button)
            }
            .foregroundStyle(on ? YonababyColor.homePrimary : YonababyColor.homeTextSecondary)
            .padding(.horizontal, 8)
            .frame(maxWidth: .infinity, minHeight: 48, maxHeight: .infinity)
            .background {
                RoundedRectangle(cornerRadius: 16)
                    .fill(YonababyColor.white)
                    .shadow(color: YonababyColor.homePrimary.opacity(0.14), radius: 3, y: 1)
                    .opacity(on ? 1 : 0)
            }
            .contentShape(Rectangle())
        }
        .buttonStyle(.plain)
        .accessibilityAddTraits(on ? .isSelected : [])
    }
}

struct WeeklyDevelopmentSection: View {
    var mother: Bool
    var text: String
    var summary: String?
    @State private var all = false
    private let first = 4

    var body: some View {
        let items = WeekTopic.items(text, topics: mother ? WeekTopic.mother : WeekTopic.baby)
        VStack(alignment: .leading, spacing: 12) {
            Text(mother ? L10n.babyVucudundaNelerOluyor : L10n.homeBuHafta)
                .font(YonababyFont.homeSection)
                .foregroundStyle(YonababyColor.homeText)
                .fixedSize(horizontal: false, vertical: true)
                .accessibilityAddTraits(.isHeader)
            if items.isEmpty {
                Text(mother ? L10n.babyviewBuHaftaIcinAnneNotuYok : L10n.babyviewBuHaftaIcinBebekNotuYok)
                    .font(YonababyFont.bodySmall)
                    .foregroundStyle(YonababyColor.homeTextSecondary)
            } else {
                if !mother, let summary {
                    Text(summary).font(YonababyFont.bodySmall).foregroundStyle(YonababyColor.homeTextSecondary)
                }
                VStack(alignment: .leading, spacing: 0) {
                    ForEach(Array((all ? items : Array(items.prefix(first))).enumerated()), id: \.offset) { DevelopmentInfoItem(item: $1) }
                    if items.count > first {
                        HomeLink(title: all ? L10n.babyDahaAz : L10n.babyDevaminiOku) { all.toggle() }.padding(.horizontal, 16)
                    }
                }
                .padding(.vertical, 4)
                .frame(maxWidth: .infinity, alignment: .leading)
                .homeSurface(radius: 20)
                Text(L10n.babyviewGelisimKisidenKisiyeDegisebilirBuNotTeshisVeya)
                    .font(YonababyFont.homeLabel)
                    .foregroundStyle(YonababyColor.homeTextSecondary)
            }
        }
    }
}

struct HomeLink: View {
    var title: String
    var action: () -> Void

    var body: some View {
        Button(title, action: action)
            .buttonStyle(.plain)
            .font(YonababyFont.button)
            .foregroundStyle(YonababyColor.homePrimary)
            .frame(minHeight: 48)
    }
}

/// Uzun metin üç satırda kısalır; dokununca tamamı açılır.
private struct ExpandableText: View {
    var text: String
    @Binding var open: Bool
    @Binding var long: Bool
    @State private var short: CGFloat = 0
    @State private var full: CGFloat = 0

    var body: some View {
        line
            .lineLimit(open ? nil : 3)
            .onGeometryChange(for: CGFloat.self) { $0.size.height } action: { if !open { short = $0; update() } }
            .background(alignment: .topLeading) {
                line.fixedSize(horizontal: false, vertical: true).hidden()
                    .onGeometryChange(for: CGFloat.self) { $0.size.height } action: { full = $0; update() }
                    .accessibilityHidden(true)
            }
            .frame(maxWidth: .infinity, alignment: .leading)
    }

    private var line: some View {
        Text(text).font(YonababyFont.bodySmall).foregroundStyle(YonababyColor.homeTextSecondary).multilineTextAlignment(.leading)
    }

    private func update() { if short > 0, full > 0 { long = full > short + 1 } }
}

struct DevelopmentInfoItem: View {
    var item: WeekTopic.Item
    @State private var open = false
    @State private var long = false

    var body: some View {
        let art = Self.art(item.topic)
        Button { if long { open.toggle() } } label: {
            HStack(alignment: .top, spacing: 12) {
                Image(systemName: art.symbol)
                    .font(.system(size: 19))
                    .foregroundStyle(art.tint)
                    .frame(width: 44, height: 44)
                    .background(art.wash, in: Circle())
                    .accessibilityHidden(true)
                VStack(alignment: .leading, spacing: 0) {
                    Text(art.title).font(YonababyFont.cardTitle).foregroundStyle(YonababyColor.homeText)
                    ExpandableText(text: item.text, open: $open, long: $long)
                }
                if long {
                    Image(systemName: open ? "chevron.up" : "chevron.down")
                        .font(.system(size: 13, weight: .semibold))
                        .foregroundStyle(YonababyColor.homePrimary)
                        .frame(maxHeight: .infinity)
                        .accessibilityHidden(true)
                }
            }
            .padding(.horizontal, 16)
            .padding(.vertical, 10)
            .contentShape(Rectangle())
        }
        .buttonStyle(.plain)
        .accessibilityElement(children: .combine)
        .accessibilityRemoveTraits(long ? [] : .isButton)
    }

    private static func art(_ topic: WeekTopic) -> (title: String, symbol: String, tint: Color, wash: Color) {
        typealias C = YonababyColor
        switch topic {
        case .brain: return (L10n.topicBeyin, "brain.head.profile", C.homeCalendar, C.homeSurfaceLavender)
        case .heart: return (L10n.topicKalp, "heart", C.homeHealth, C.homeSurfacePink)
        case .bones: return (L10n.topicKemik, "figure.arms.open", C.homeBag, C.homeSurfaceBlue)
        case .face: return (L10n.topicYuz, "face.smiling", C.homePrimary, C.homeSurfacePink)
        case .senses: return (L10n.topicDuyular, "ear", C.homeSpirit, C.homeSurfaceGreen)
        case .movement: return (L10n.topicHareketler, "hand.wave", C.homeOrange, C.homePeach)
        case .growth: return (L10n.topicGelisim, "sparkles", C.homePrimary, C.homeSurfaceLavender)
        case .attention: return (L10n.topicDikkat, "exclamationmark.triangle", C.homeAmber, C.homeCream)
        case .nutrition: return (L10n.topicBeslenme, "fork.knife", C.homeSpirit, C.homeSurfaceGreen)
        case .care: return (L10n.topicIyiBak, "moon", C.homeCalendar, C.homeSurfaceLavender)
        case .symptoms: return (L10n.topicDegisimler, "waveform.path", C.homeOrange, C.homePeach)
        case .body: return (L10n.topicVucut, "figure.stand", C.homeHealth, C.homeSurfacePink)
        }
    }
}

/// Yönetim panelindeki "Ek açıklamalar" alanı. Öneri olduğu bilinmediği için not olarak adlandırılır.
struct WeeklyTipCard: View {
    var text: String
    @State private var open = false
    @State private var long = false

    var body: some View {
        HStack(alignment: .top, spacing: 12) {
            Image(systemName: "lightbulb").font(.system(size: 22)).foregroundStyle(YonababyColor.homeAmber).accessibilityHidden(true)
            VStack(alignment: .leading, spacing: 0) {
                Text(L10n.babyHaftaninNotu).font(YonababyFont.cardTitle).foregroundStyle(YonababyColor.homeText)
                ExpandableText(text: text, open: $open, long: $long)
                if long { HomeLink(title: open ? L10n.babyDahaAz : L10n.babyDevaminiOku) { open.toggle() } }
            }
        }
        .padding(16)
        .background(YonababyColor.homeCream, in: RoundedRectangle(cornerRadius: 20))
    }
}

struct WeekNavigationBar: View {
    var week: Int
    var current: Int?
    var onWeek: (Int) -> Void

    var body: some View {
        VStack(spacing: 0) {
            HStack(spacing: 12) {
                step(week - 1, L10n.babyOncekiHafta, next: false)
                step(week + 1, L10n.babySonrakiHafta, next: true)
            }
            .fixedSize(horizontal: false, vertical: true)
            if let current, current != week {
                HomeLink(title: L10n.babyKendiHaftamaDon) { onWeek(current) }
            }
        }
        .frame(maxWidth: .infinity)
    }

    @ViewBuilder
    private func step(_ target: Int, _ label: String, next: Bool) -> some View {
        if PregnancyWeekSelector.weeks.contains(target) {
            Button { onWeek(target) } label: {
                HStack(spacing: 8) {
                    if !next { Image(systemName: "chevron.left") }
                    VStack(alignment: next ? .trailing : .leading, spacing: 0) {
                        Text(label).font(YonababyFont.homeLabel).foregroundStyle(YonababyColor.homeTextSecondary)
                        Text(L10n.babyviewHaftab922ed(String(target))).font(YonababyFont.cardTitle).foregroundStyle(YonababyColor.homeText)
                    }
                    .multilineTextAlignment(next ? .trailing : .leading)
                    .frame(maxWidth: .infinity, alignment: next ? .trailing : .leading)
                    if next { Image(systemName: "chevron.right") }
                }
                .font(.system(size: 14, weight: .semibold))
                .foregroundStyle(YonababyColor.homePrimary)
                .padding(12)
                .frame(maxHeight: .infinity)
                .homeSurface(radius: 20)
            }
            .buttonStyle(HomePressStyle())
        } else {
            Color.clear.frame(maxWidth: .infinity)
        }
    }
}
