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

struct WeeklyDevelopmentCard: View {
    var week: Int
    var text: String
    var onOpen: () -> Void

    var body: some View {
        Button(action: onOpen) {
            VStack(alignment: .leading, spacing: 12) {
                Text(L10n.homeBuHafta)
                    .font(YonababyFont.homeSection)
                    .foregroundStyle(YonababyColor.homeText)
                HStack(spacing: 12) {
                    if let art = YonababyArt.image("week_baby_\(week)") {
                        Image(uiImage: art)
                            .resizable()
                            .scaledToFill()
                            .frame(width: 72, height: 72)
                            .clipShape(RoundedRectangle(cornerRadius: 16))
                            .accessibilityHidden(true)
                    }
                    VStack(alignment: .leading, spacing: 2) {
                        Text(L10n.homeHaftaGelisimi(String(week)))
                            .font(YonababyFont.cardTitle)
                            .foregroundStyle(YonababyColor.homePrimary)
                        Text(text)
                            .font(YonababyFont.bodySmall)
                            .foregroundStyle(YonababyColor.homeTextSecondary)
                            .lineLimit(2)
                    }
                    .frame(maxWidth: .infinity, alignment: .leading)
                    HomeChevron()
                }
            }
            .multilineTextAlignment(.leading)
            .padding(16)
            .frame(maxWidth: .infinity, alignment: .leading)
            .homeSurface(radius: 26)
        }
        .buttonStyle(HomePressStyle())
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

/// iOS'ta günlük yazının ayrı ekranı yok; kart bu yüzden dokunulabilir görünmez.
struct DailySuggestionCard: View {
    var title: String
    var summary: String

    var body: some View {
        HStack(spacing: 12) {
            Image(systemName: "sparkles")
                .font(.system(size: 18))
                .foregroundStyle(YonababyColor.homePrimary)
                .frame(width: 42, height: 42)
                .background(YonababyColor.homeSurfacePink, in: Circle())
                .accessibilityHidden(true)
            VStack(alignment: .leading, spacing: 2) {
                Text(L10n.homeBugununOnerisi).font(YonababyFont.homeLabel).foregroundStyle(YonababyColor.homeTextSecondary)
                Text(title).font(YonababyFont.cardTitle).foregroundStyle(YonababyColor.homeText).lineLimit(2)
                if !summary.isEmpty {
                    Text(summary).font(YonababyFont.bodySmall).foregroundStyle(YonababyColor.homeTextSecondary).lineLimit(2)
                }
            }
            .frame(maxWidth: .infinity, alignment: .leading)
        }
        .padding(12)
        .homeSurface(radius: 18)
        .accessibilityElement(children: .combine)
    }
}
