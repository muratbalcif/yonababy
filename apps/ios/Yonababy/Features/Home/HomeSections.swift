import SwiftUI

struct QuickAction {
    var title: String
    var icon: Image
    var tint: Color
    var wash: Color
    var action: () -> Void
}

struct QuickActionsSection: View {
    var items: [QuickAction]
    @ScaledMetric(relativeTo: .caption) private var textScale: CGFloat = 1
    @State private var width: CGFloat = 0

    var body: some View {
        let columns = HomeCopy.actionColumns(width: width == 0 ? 320 : width, textScale: textScale, count: items.count)
        Grid(horizontalSpacing: 8, verticalSpacing: 8) {
            ForEach(Array(stride(from: 0, to: items.count, by: columns)), id: \.self) { start in
                GridRow {
                    ForEach(start..<min(start + columns, items.count), id: \.self) { QuickActionCard(item: items[$0]) }
                }
            }
        }
        .frame(maxWidth: .infinity)
        .onGeometryChange(for: CGFloat.self) { $0.size.width } action: { width = $0 }
    }
}

struct QuickActionCard: View {
    var item: QuickAction

    var body: some View {
        Button(action: item.action) {
            VStack(spacing: 6) {
                item.icon
                    .font(.system(size: 19))
                    .foregroundStyle(item.tint)
                    .frame(width: 42, height: 42)
                    .background(item.wash, in: Circle())
                Text(item.title)
                    .font(YonababyFont.homeLabel)
                    .foregroundStyle(YonababyColor.homeText)
                    .multilineTextAlignment(.center)
                    .fixedSize(horizontal: false, vertical: true)
            }
            .padding(.horizontal, 4)
            .padding(.vertical, 10)
            .frame(maxWidth: .infinity, maxHeight: .infinity, alignment: .top)
            .homeSurface(radius: 18)
        }
        .buttonStyle(HomePressStyle())
    }
}

/// Aynı kartta ince çizgiyle ayrılan satır. `action` yoksa satır dokunulabilir görünmez.
struct HomeRow: View {
    var icon: Image
    var tint = YonababyColor.homePrimary
    var wash = YonababyColor.homeSurfacePink
    var title: String
    var note: String?
    var action: (() -> Void)?

    var body: some View {
        if let action {
            Button(action: action) { content }.buttonStyle(HomePressStyle())
        } else {
            content.accessibilityElement(children: .combine)
        }
    }

    private var content: some View {
        HStack(spacing: 12) {
            icon
                .font(.system(size: 18))
                .foregroundStyle(tint)
                .frame(width: 40, height: 40)
                .background(wash, in: Circle())
                .accessibilityHidden(true)
            VStack(alignment: .leading, spacing: 2) {
                Text(title).font(YonababyFont.cardTitle).foregroundStyle(YonababyColor.homeText)
                if let note, !note.isEmpty {
                    Text(note).font(YonababyFont.bodySmall).foregroundStyle(YonababyColor.homeTextSecondary).lineLimit(2)
                }
            }
            .multilineTextAlignment(.leading)
            .fixedSize(horizontal: false, vertical: true)
            .frame(maxWidth: .infinity, alignment: .leading)
            if action != nil { RowChevron() }
        }
        .padding(.horizontal, 16)
        .padding(.vertical, 12)
        .contentShape(Rectangle())
    }
}

struct RowChevron: View {
    var body: some View {
        Image(systemName: "chevron.right")
            .font(.system(size: 13, weight: .semibold))
            .foregroundStyle(YonababyColor.homeTextSecondary)
            .accessibilityHidden(true)
    }
}

struct RowDivider: View {
    var body: some View {
        YonababyColor.homeSurfacePink.frame(height: 1).padding(.horizontal, 16)
    }
}

struct PersonalizedArticlesSection: View {
    var title = L10n.homeSeninIcinYazilar
    var showCategory = false
    var cards: [GuideCard]
    var onOpen: (String?) -> Void
    var onSave: (String) -> Void

    var body: some View {
        VStack(alignment: .leading, spacing: 4) {
            HStack(spacing: 8) {
                Image(systemName: "book").font(.system(size: 18)).foregroundStyle(YonababyColor.homePrimary).accessibilityHidden(true)
                Text(title)
                    .font(YonababyFont.homeSection)
                    .foregroundStyle(YonababyColor.homeText)
                    .fixedSize(horizontal: false, vertical: true)
                    .accessibilityAddTraits(.isHeader)
                Spacer(minLength: 0)
                Button(L10n.homeTumunuGor) { onOpen(nil) }
                    .font(YonababyFont.button)
                    .foregroundStyle(YonababyColor.homePrimary)
                    .frame(minHeight: 48)
            }
            ScrollView(.horizontal, showsIndicators: false) {
                HStack(spacing: 12) {
                    ForEach(cards) { card in
                        ArticleCard(card: card, showCategory: showCategory, onOpen: { onOpen(card.slug) }, onSave: { onSave(card.slug) })
                    }
                }
                .fixedSize(horizontal: false, vertical: true)
                .padding(.horizontal, 16)
                .padding(.bottom, 12)
            }
            .padding(.horizontal, -16)
        }
    }
}

private struct ArticleCard: View {
    var card: GuideCard
    var showCategory: Bool
    var onOpen: () -> Void
    var onSave: () -> Void

    var body: some View {
        Button(action: onOpen) {
            HStack(spacing: 12) {
                cover
                VStack(alignment: .leading, spacing: 6) {
                    if showCategory, !card.categoryTitleTr.isEmpty {
                        Text(card.categoryTitleTr).font(YonababyFont.homeLabel).foregroundStyle(YonababyColor.homePrimary).lineLimit(1)
                    }
                    Text(card.titleTr)
                        .font(YonababyFont.button)
                        .foregroundStyle(YonababyColor.homeText)
                        .lineLimit(3)
                        .multilineTextAlignment(.leading)
                    Label(L10n.guideviewDkOkuma(String(card.readingMinutes)), systemImage: "clock")
                        .font(YonababyFont.homeLabel)
                        .foregroundStyle(YonababyColor.homeTextSecondary)
                }
                .frame(maxWidth: .infinity, alignment: .leading)
                .padding(.trailing, 44)
            }
            .padding(10)
            .frame(width: 272)
            .frame(maxHeight: .infinity)
            .homeSurface(radius: 18)
        }
        .buttonStyle(HomePressStyle())
        .overlay(alignment: .topTrailing) {
            Button(action: onSave) {
                Image(systemName: card.saved ? "bookmark.fill" : "bookmark")
                    .font(.system(size: 16))
                    .foregroundStyle(YonababyColor.homePrimary)
                    .frame(width: 48, height: 48)
                    .contentShape(Rectangle())
            }
            .buttonStyle(.plain)
            .accessibilityLabel(card.saved ? L10n.homeYaziyiCikar(card.titleTr) : L10n.homeYaziyiKaydet(card.titleTr))
        }
    }

    private var cover: some View {
        let art = Self.art(card.categorySlug)
        let placeholder = Image(systemName: art.symbol).font(.system(size: 28)).foregroundStyle(art.tint)
        return art.wash
            .overlay {
                if let key = card.coverImageKey, key.hasPrefix("https://"), let url = URL(string: key) {
                    AsyncImage(url: url) { $0.resizable().scaledToFill() } placeholder: { placeholder }
                } else {
                    placeholder
                }
            }
            .frame(width: 76, height: 76)
            .clipShape(RoundedRectangle(cornerRadius: 12))
            .accessibilityHidden(true)
    }

    private static func art(_ slug: String) -> (symbol: String, tint: Color, wash: Color) {
        if slug.contains("beslenme") { return ("leaf", YonababyColor.homeSpirit, YonababyColor.homeSurfaceGreen) }
        if slug.contains("anne") { return ("heart", YonababyColor.homeHealth, YonababyColor.homeSurfacePink) }
        if slug.contains("tahlil") || slug.contains("test") || slug.contains("kontrol") { return ("checklist", YonababyColor.homeBag, YonababyColor.homeSurfaceBlue) }
        if slug.contains("dogum") || slug.contains("gebelik") { return ("calendar", YonababyColor.homeCalendar, YonababyColor.homeSurfaceLavender) }
        return ("book", YonababyColor.homePrimary, YonababyColor.homeSurfacePink)
    }
}
