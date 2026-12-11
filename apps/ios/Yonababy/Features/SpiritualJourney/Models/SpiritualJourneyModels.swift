import Foundation

struct SpiritStop: Equatable, Identifiable {
    var id: String
    var label: String
    var heading: String
    var detail: String
    var arabic: String?
    var empty: Bool
}

enum SpiritualJourneyCopy {
    static let missingIntention = HomeCopy.missingIntention
    static let missingPrayer = L10n.spiritualjourneymodelsBugunIcinYayimlanmisBirDuaYok
    static let missingReading = L10n.spiritualjourneymodelsBugunIcinYayimlanmisBirAyetYok
    static let missingReflection = L10n.spiritualjourneymodelsBugunIcinYayimlanmisBirTefekkurYok
    static let missingStep = L10n.spiritualjourneymodelsBugunIcinYayimlanmisBirKucukAdimYok
    static let failed = L10n.spiritualjourneymodelsManeviYolculukAlinamadi
    static let offline = L10n.spiritualjourneymodelsInternetBaglantisiYok
    static let decode = L10n.apiclientYanitOkunamadi

    static func weekLine(_ week: Int?) -> String? {
        guard let week else { return nil }
        return L10n.homeviewHaftad56d40(String(describing: week))
    }

    static func stops(from page: JourneyPage) -> [SpiritStop] {
        var items = [
            stop("intention", L10n.spiritualjourneymodelsNiyet, page.intention, empty: missingIntention),
            stop("prayer", L10n.spiritualjourneymodelsDua, page.prayer, empty: missingPrayer),
            stop("reading", readingLabel(page.reading), page.reading, empty: missingReading),
            stop("reflection", L10n.spiritualjourneymodelsTefekkur, page.reflection, empty: missingReflection),
        ]
        items.append(baby(page))
        if let dhikr = page.dhikr {
            items.append(stop("dhikr", L10n.spiritualjourneymodelsZikir, dhikr, empty: ""))
        }
        return items
    }

    /// Ekrandaki sıra. Küçük adım günlük içeriğin sonunda durur.
    static func homeStops(_ stops: [SpiritStop]) -> [SpiritStop] {
        ["intention", "reading", "prayer", "reflection", "dhikr", "baby"].compactMap { id in stops.first { $0.id == id } }
    }

    /// Uzun ayet kartta yalnız kelime arasında kısalır; harekeler bozulmaz, tamamı okuma ekranındadır.
    static func arabicPreview(_ text: String, limit: Int = 80) -> String {
        guard text.unicodeScalars.count > limit else { return text }
        var kept = ""
        for word in text.split(whereSeparator: \.isWhitespace) {
            let next = kept.isEmpty ? String(word) : kept + " " + word
            if !kept.isEmpty, next.unicodeScalars.count > limit { break }
            kept = next
        }
        return kept + "…"
    }

    static func verseReference(_ card: SpiritCard?) -> String? {
        guard let card, card.type == "ayet" || card.quranVerse != nil,
              let name = card.surahName?.nilIfEmpty ?? card.quranVerse?.chapterName?.nilIfEmpty,
              let verse = card.ayahNumber ?? card.quranVerse?.verseNumber else { return nil }
        return card.surahNumber.map { "\(name), \($0)/\(verse)" } ?? "\(name), \(verse)"
    }

    private static func readingLabel(_ item: SpiritCard?) -> String {
        if item?.type == "ayet" || item?.quranVerse != nil {
            return L10n.spiritualjourneymodelsAyet
        }
        return item == nil ? L10n.spiritualjourneymodelsAyet : L10n.spiritualjourneymodelsOkuma
    }

    private static func stop(_ id: String, _ label: String, _ item: SpiritCard?, empty: String) -> SpiritStop {
        guard let item else {
            return SpiritStop(id: id, label: label, heading: empty, detail: "", arabic: nil, empty: true)
        }
        return SpiritStop(
            id: id,
            label: label,
            heading: item.title,
            detail: detail(item),
            arabic: arabic(item),
            empty: false
        )
    }

    
    private static func baby(_ page: JourneyPage) -> SpiritStop {
        let detail = page.babyPrompt?.body?.nilIfEmpty ?? page.babyPrompt?.summary?.nilIfEmpty ?? page.babyNote?.nilIfEmpty ?? ""
        if page.babyPrompt == nil, detail.isEmpty {
            return SpiritStop(id: "baby", label: L10n.spiritualjourneymodelsBebegeNot, heading: missingStep, detail: "", arabic: nil, empty: true)
        }
        let heading = page.babyPrompt?.title.nilIfEmpty ?? L10n.spiritualjourneymodelsKucukAdim
        return SpiritStop(id: "baby", label: L10n.spiritualjourneymodelsBebegeNot, heading: heading, detail: detail, arabic: nil, empty: detail.isEmpty)
    }

    private static func detail(_ item: SpiritCard) -> String {
        let verse = SpiritReadingText.plain(item.quranVerse?.translationText).nilIfEmpty
        if item.type == "ayet", let verse {
            return verse
        }
        return SpiritReadingText.plain(item.body).nilIfEmpty ?? SpiritReadingText.plain(item.summary).nilIfEmpty ?? ""
    }

    private static func arabic(_ item: SpiritCard) -> String? {
        SpiritReadingText.plain(item.quranVerse?.arabicText).nilIfEmpty ?? SpiritReadingText.plain(item.arabicText).nilIfEmpty
    }
}
