import Foundation

enum SpiritFavoritesCopy {
    static let filters: [(key: String, label: String)] = [
        ("", "Tümü"),
        ("dua", "Dualar"),
        ("ayet", "Ayetler"),
        ("editorial", "Yazılar"),
        ("zikir", "Zikirler"),
    ]

    static func filterKey(_ value: String) -> String {
        filters.first { $0.key == value || $0.label == value }?.key ?? value
    }

    static func visible(_ items: [SpiritCard], filter: String) -> [SpiritCard] {
        let key = filterKey(filter)
        guard !key.isEmpty else { return items }
        return items.filter { $0.type == key }
    }

    static func kind(_ type: String?) -> String {
        switch type {
        case "dua": "Dua"
        case "ayet": "Ayet"
        case "editorial": "Yazı"
        case "zikir": "Zikir"
        case "hadis": "Hadis"
        default: "İçerik"
        }
    }

    static func preview(_ card: SpiritCard) -> String {
        let verse = SpiritReadingText.plain(card.quranVerse?.translationText)
        let body = SpiritReadingText.plain(card.body)
        let summary = SpiritReadingText.plain(card.summary)
        if card.type == "ayet", !verse.isEmpty { return verse }
        if !body.isEmpty { return body }
        return summary
    }

    static func emptyTitle(_ filter: String) -> String {
        switch filterKey(filter) {
        case "dua": "Henüz kaydettiğin bir dua yok"
        case "ayet": "Henüz kaydettiğin bir ayet yok"
        case "editorial": "Henüz kaydettiğin bir yazı yok"
        case "zikir": "Henüz kaydettiğin bir zikir yok"
        default: "Henüz kaydettiğin bir içerik yok"
        }
    }

    static func emptyBody(_ filter: String) -> String {
        switch filterKey(filter) {
        case "dua": "Beğendiğin duaları kalp simgesine dokunarak buraya ekleyebilirsin."
        case "ayet": "Beğendiğin ayetleri kalp simgesine dokunarak buraya ekleyebilirsin."
        case "editorial": "Beğendiğin yazıları kalp simgesine dokunarak buraya ekleyebilirsin."
        case "zikir": "Beğendiğin zikirleri kalp simgesine dokunarak buraya ekleyebilirsin."
        default: "Beğendiğin içerikleri kalp simgesine dokunarak buraya ekleyebilirsin."
        }
    }
}
