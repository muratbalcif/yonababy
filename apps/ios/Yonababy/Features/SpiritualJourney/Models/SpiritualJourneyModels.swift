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
    static let missingPrayer = "Bugün için yayımlanmış bir dua yok."
    static let missingReading = "Bugün için yayımlanmış bir ayet yok."
    static let missingReflection = "Bugün için yayımlanmış bir tefekkür yok."
    static let missingStep = "Bugün için yayımlanmış bir küçük adım yok."
    static let failed = "Manevi yolculuk alınamadı."
    static let offline = "İnternet bağlantısı yok."
    static let decode = "Yanıt okunamadı."

    static func weekLine(_ week: Int?) -> String? {
        guard let week else { return nil }
        return "\(week). hafta"
    }

    static func stops(from page: JourneyPage) -> [SpiritStop] {
        var items = [
            stop("intention", "Niyet", page.intention, empty: missingIntention),
            stop("prayer", "Dua", page.prayer, empty: missingPrayer),
            stop("reading", readingLabel(page.reading), page.reading, empty: missingReading),
            stop("reflection", "Tefekkür", page.reflection, empty: missingReflection),
        ]
        //items.append(baby(page))
        if let dhikr = page.dhikr {
            items.append(stop("dhikr", "Zikir", dhikr, empty: ""))
        }
        return items
    }

    private static func readingLabel(_ item: SpiritCard?) -> String {
        if item?.type == "ayet" || item?.quranVerse != nil {
            return "Ayet"
        }
        return item == nil ? "Ayet" : "Okuma"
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
            return SpiritStop(id: "baby", label: "Bebeğe not", heading: missingStep, detail: "", arabic: nil, empty: true)
        }
        let heading = page.babyPrompt?.title.nilIfEmpty ?? "Küçük Adım"
        return SpiritStop(id: "baby", label: "Bebeğe not", heading: heading, detail: detail, arabic: nil, empty: detail.isEmpty)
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
