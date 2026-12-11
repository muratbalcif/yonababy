import SwiftUI

struct SpiritDetailView: View {
    var contentId: String
    @Bindable var spirit: SpiritualJourneyViewModel
    var onOpen: (String) -> Void
    @Environment(\.dismiss) private var dismiss
    @State private var item: SpiritCard?
    @State private var notice: String?

    var body: some View {
        VStack(spacing: 0) {
            bar
            ScrollView {
                VStack(alignment: .leading, spacing: 16) {
                    if spirit.detailBusy && item?.id != contentId {
                        ProgressView(L10n.homeviewYukleniyor)
                            .frame(maxWidth: .infinity, alignment: .leading)
                    }
                    if let notice, item?.id != contentId {
                        Text(notice)
                            .font(YonababyFont.bodyLarge)
                            .foregroundStyle(YonababyColor.homeText)
                        Button(L10n.homeviewTekrarDene) {
                            Task { await load() }
                        }
                        .font(YonababyFont.button)
                        .foregroundStyle(YonababyColor.homePrimary)
                    }
                    if let item, item.id == contentId {
                        VStack(alignment: .leading, spacing: 8) {
                            Text(kindLabel(item))
                                .font(YonababyFont.button)
                                .foregroundStyle(YonababyColor.homePrimary)
                                .padding(.horizontal, 12)
                                .padding(.vertical, 6)
                                .background(YonababyColor.homePrimary.opacity(0.12), in: Capsule())
                            Text(item.title.isEmpty ? L10n.spiritfavoritescopyIcerik : item.title)
                                .font(YonababyFont.heroTitle)
                                .foregroundStyle(YonababyColor.homeText)
                        }
                        reading(item)
                        hadiths(item)
                        notes(item)
                        actions(item)
                        if let favoriteNotice = spirit.favoritesNotice?.nilIfEmpty {
                            Text(favoriteNotice)
                                .font(YonababyFont.bodySmall)
                                .foregroundStyle(YonababyColor.error)
                        }
                    }
                }
                .padding(.horizontal, 16)
                .padding(.top, 20)
                .padding(.bottom, 24)
                .frame(maxWidth: .infinity, alignment: .leading)
            }
        }
        .background(
            LinearGradient(colors: [YonababyColor.homeSurfacePink, YonababyColor.homeBackground], startPoint: .top, endPoint: .center)
                .ignoresSafeArea()
        )
        .accessibilityElement(children: .contain)
        .accessibilityIdentifier("spirit.detail.\(contentId)")
        .toolbar(.hidden, for: .navigationBar)
        .task(id: contentId) { await load() }
    }

    private var bar: some View {
        HStack(spacing: 0) {
            Button {
                dismiss()
            } label: {
                Image(systemName: "chevron.left")
                    .font(YonababyFont.sectionTitle)
                    .foregroundStyle(YonababyColor.homeText)
                    .frame(width: 48, height: 48)
            }
            .accessibilityLabel(L10n.hospitalbaglibraryviewGeri)
            .accessibilityIdentifier("spirit.detail.back")
            Text(barTitle(item))
                .font(YonababyFont.cardTitle)
                .foregroundStyle(YonababyColor.homeText)
                .lineLimit(1)
                .frame(maxWidth: .infinity)
            Color.clear.frame(width: 48, height: 48)
        }
        .frame(height: 60)
    }

    private func reading(_ item: SpiritCard) -> some View {
        HStack(alignment: .top, spacing: 14) {
            VStack(alignment: .leading, spacing: 12) {
                if let verse = item.quranVerse {
                    if let arabic = SpiritReadingText.plain(verse.arabicText).nilIfEmpty {
                        Text(arabic)
                            .font(YonababyFont.arabic)
                            .lineSpacing(8)
                            .foregroundStyle(YonababyColor.homeText)
                            .multilineTextAlignment(.trailing)
                            .frame(maxWidth: .infinity, alignment: .trailing)
                    }
                    RowDivider()
                    if let meal = SpiritReadingText.plain(verse.translationText).nilIfEmpty {
                        bodyText(meal)
                    }
                    let body = SpiritReadingText.plain(item.body)
                    if let shown = body.nilIfEmpty, shown != SpiritReadingText.plain(verse.translationText) {
                        bodyText(shown)
                    }
                    Text(reference(verse.chapterName?.nilIfEmpty ?? item.surahName, verse.verseNumber))
                        .font(YonababyFont.button)
                        .foregroundStyle(YonababyColor.homePrimary)
                } else if item.type == "ayet", item.arabicText?.nilIfEmpty == nil, item.body?.nilIfEmpty == nil {
                    bodyText(L10n.spiritdetailviewBuIcerikSuAndaGoruntulenemiyor)
                } else {
                    if item.type == "hadis" {
                        if let citation = SpiritReadingText.verseCitation(chapter: item.surahName, verse: item.ayahNumber) {
                            Text(citation)
                                .font(YonababyFont.bodySmall)
                                .foregroundStyle(YonababyColor.homeTextSecondary)
                        }
                    } else {
                        let place = [item.surahName?.nilIfEmpty, item.ayahNumber.map { L10n.spiritdetailviewAyet(String(describing: $0)) }]
                            .compactMap { $0 }
                            .joined(separator: " · ")
                        if !place.isEmpty {
                            Text(place)
                                .font(YonababyFont.bodySmall)
                                .foregroundStyle(YonababyColor.homeTextSecondary)
                        }
                    }
                    if let arabic = SpiritReadingText.plain(item.arabicText).nilIfEmpty {
                        Text(arabic)
                            .font(YonababyFont.arabic)
                            .lineSpacing(8)
                            .foregroundStyle(YonababyColor.homeText)
                            .multilineTextAlignment(.trailing)
                            .frame(maxWidth: .infinity, alignment: .trailing)
                    }
                    if let transliteration = SpiritReadingText.plain(item.transliteration).nilIfEmpty {
                        Text(transliteration)
                            .font(YonababyFont.bodyLarge)
                            .foregroundStyle(YonababyColor.homeTextSecondary)
                    }
                    if let body = SpiritReadingText.plain(item.body).nilIfEmpty {
                        bodyText(body)
                    }
                }
            }
            .frame(maxWidth: .infinity, alignment: .leading)
        }
        .padding(20)
        .homeSurface(radius: 24)
    }

    private func bodyText(_ text: String) -> some View {
        Text(text)
            .font(YonababyFont.bodyLarge)
            .foregroundStyle(YonababyColor.homeText)
            .frame(maxWidth: .infinity, alignment: .leading)
            .fixedSize(horizontal: false, vertical: true)
    }

    @ViewBuilder
    private func hadiths(_ item: SpiritCard) -> some View {
        let rows = item.relatedHadiths ?? []
        if !rows.isEmpty {
            VStack(alignment: .leading, spacing: 8) {
                Text(L10n.spiritdetailviewIlgiliHadisler)
                    .font(YonababyFont.sectionTitle)
                    .foregroundStyle(YonababyColor.homeText)
                ForEach(rows, id: \.id) { row in
                    Button {
                        onOpen(row.id)
                    } label: {
                        Text([row.title, row.collection, row.hadithNumber].compactMap { SpiritReadingText.plain($0).nilIfEmpty }.joined(separator: " · "))
                            .font(YonababyFont.bodyLarge)
                            .foregroundStyle(YonababyColor.homePrimary)
                            .multilineTextAlignment(.leading)
                            .frame(maxWidth: .infinity, alignment: .leading)
                    }
                    .buttonStyle(.plain)
                }
            }
        }
    }

    @ViewBuilder
    private func notes(_ item: SpiritCard) -> some View {
        let lines = editorial(item)
        if !lines.isEmpty {
            VStack(alignment: .leading, spacing: 8) {
                HStack(spacing: 6) {
                    Image(systemName: "info.circle")
                        .font(YonababyFont.body)
                        .foregroundStyle(YonababyColor.homeTextSecondary)
                    Text(L10n.spiritdetailviewEditoryalNot)
                        .font(YonababyFont.cardTitle)
                        .foregroundStyle(YonababyColor.homeTextSecondary)
                }
                ForEach(lines, id: \.self) { line in
                    Text(line)
                        .font(YonababyFont.bodySmall)
                        .foregroundStyle(YonababyColor.homeTextSecondary)
                        .fixedSize(horizontal: false, vertical: true)
                }
            }
            .padding(16)
            .frame(maxWidth: .infinity, alignment: .leading)
            .background(YonababyColor.white.opacity(0.6), in: RoundedRectangle(cornerRadius: 18))
        }
    }

    private func actions(_ item: SpiritCard) -> some View {
        let saved = spirit.savedIds.contains(item.id)
        return HStack(spacing: 12) {
            Button {
                Task { await spirit.toggleFavorite(item.id) }
            } label: {
                Label(saved ? L10n.spiritdetailviewFavorilerdenCikar : L10n.spiritdetailviewFavorilereEkle, systemImage: saved ? "heart.fill" : "heart")
                    .font(YonababyFont.cardTitle)
                    .foregroundStyle(saved ? YonababyColor.homePrimary : YonababyColor.white)
                    .frame(maxWidth: .infinity, minHeight: 52)
                    .padding(.horizontal, 12)
                    .background(saved ? YonababyColor.homePrimary.opacity(0.14) : YonababyColor.homePrimary, in: Capsule())
            }
            .buttonStyle(.plain)
            .accessibilityIdentifier("spirit.detail.favorite")
            ShareLink(item: shareText(item)) {
                Label(L10n.guideviewPaylas, systemImage: "square.and.arrow.up")
                    .font(YonababyFont.cardTitle)
                    .foregroundStyle(YonababyColor.homeText)
                    .frame(maxWidth: .infinity, minHeight: 52)
                    .padding(.horizontal, 12)
                    .background(YonababyColor.white, in: Capsule())
            }
            .buttonStyle(.plain)
            .accessibilityIdentifier("spirit.detail.share")
        }
    }

    private func load() async {
        await spirit.loadContent(contentId)
        item = spirit.detail
        notice = spirit.detailNotice
    }
}

private func barTitle(_ item: SpiritCard?) -> String {
    guard let item else { return L10n.yonababyappManevi }
    if item.quranVerse != nil || item.type == "ayet" { return L10n.spiritualjourneymodelsAyet }
    if item.type == "dua" { return L10n.spiritualjourneymodelsDua }
    if item.type == "zikir" { return L10n.spiritualjourneymodelsZikir }
    if item.type == "hadis" { return L10n.spiritfavoritescopyHadis }
    if item.title.localizedCaseInsensitiveContains("niyet") { return L10n.spiritualjourneymodelsNiyet }
    return L10n.yonababyappManevi
}

private func kindLabel(_ item: SpiritCard) -> String {
    if item.quranVerse != nil || item.type == "ayet" { return L10n.spiritdetailviewBirAyet }
    if item.type == "dua" { return L10n.spiritdetailviewBirDua }
    if item.type == "zikir" { return L10n.spiritualjourneymodelsZikir }
    if item.type == "hadis" { return L10n.spiritfavoritescopyHadis }
    if item.title.localizedCaseInsensitiveContains("niyet") { return L10n.spiritualjourneyviewBugununNiyeti }
    if item.type == "editorial" { return L10n.spiritfavoritescopyYazi }
    return L10n.yonababyappManevi
}

private func reference(_ chapter: String?, _ verse: Int?) -> String {
    let name = chapter?.trimmingCharacters(in: .whitespacesAndNewlines) ?? ""
    let titled = name.isEmpty ? "" : (name.hasSuffix("Suresi") ? name : L10n.spiritreadingtextSuresi(String(describing: name)))
    if let verse {
        return titled.isEmpty ? L10n.spiritdetailviewAyete7d54c(String(describing: verse)) : L10n.spiritdetailviewAyetfef4b2(String(describing: titled), String(describing: verse))
    }
    return titled
}

private func editorial(_ item: SpiritCard) -> [String] {
    var lines: [String] = []
    if let meal = SpiritReadingText.plain(item.mealSource).nilIfEmpty {
        lines.append(L10n.spiritdetailviewMealKaynagiBuMealTekYorumDegildir(String(describing: meal)))
    }
    if item.quranVerse != nil {
        lines.append(L10n.spiritdetailviewKaynakQuranFoundation)
    }
    for source in item.sources ?? [] {
        let line = [source.title, source.organization].compactMap { SpiritReadingText.plain($0).nilIfEmpty }.joined(separator: " · ")
        if !line.isEmpty {
            lines.append(line)
        }
    }
    return lines
}

private func shareText(_ item: SpiritCard) -> String {
    let citation = item.type == "hadis"
        ? SpiritReadingText.verseCitation(chapter: item.surahName, verse: item.ayahNumber)
        : [item.surahName, item.surahNumber.map(String.init), item.ayahNumber.map { L10n.spiritdetailviewAyet0ada93(String(describing: $0)) }]
            .compactMap { $0?.nilIfEmpty }
            .joined(separator: " ")
            .nilIfEmpty
    var parts = [
        SpiritReadingText.plain(item.title),
        citation,
        SpiritReadingText.plain(item.arabicText),
        SpiritReadingText.plain(item.transliteration),
        SpiritReadingText.plain(item.body),
    ]
    if let meal = SpiritReadingText.plain(item.mealSource).nilIfEmpty {
        parts.append(L10n.spiritdetailviewMealKaynagiBuMealTekYorumDegildir(String(describing: meal)))
    }
    let sources = (item.sources ?? []).map { source in
        [source.title, source.organization, source.url].compactMap { SpiritReadingText.plain($0).nilIfEmpty }.joined(separator: " · ")
    }.filter { !$0.isEmpty }.joined(separator: "\n")
    if !sources.isEmpty {
        parts.append(sources)
    }
    return parts.compactMap { $0?.nilIfEmpty }.joined(separator: "\n\n")
}
