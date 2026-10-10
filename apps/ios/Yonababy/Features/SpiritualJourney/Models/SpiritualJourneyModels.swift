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
    static let failed = "Manevi yolculuk alınamadı."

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
        if let dhikr = page.dhikr {
            items.append(stop("dhikr", "Zikir", dhikr, empty: ""))
        }
        if page.babyPrompt != nil || page.babyNote?.nilIfEmpty != nil {
            items.append(baby(page))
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
        let heading = page.babyPrompt?.title.nilIfEmpty ?? "Bebeğe not"
        let detail = page.babyNote?.nilIfEmpty ?? page.babyPrompt?.body?.nilIfEmpty ?? page.babyPrompt?.summary?.nilIfEmpty ?? ""
        return SpiritStop(id: "baby", label: "Bebeğe not", heading: heading, detail: detail, arabic: nil, empty: detail.isEmpty)
    }

    private static func detail(_ item: SpiritCard) -> String {
        let verse = item.quranVerse?.translationText?.nilIfEmpty
        if item.type == "ayet", let verse {
            return verse
        }
        return item.body?.nilIfEmpty ?? item.summary?.nilIfEmpty ?? ""
    }

    private static func arabic(_ item: SpiritCard) -> String? {
        item.quranVerse?.arabicText?.nilIfEmpty ?? item.arabicText?.nilIfEmpty
    }
}
