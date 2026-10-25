import Foundation

enum SpiritFavoritesCopy {
    static let filters: [(key: String, label: String)] = [
        ("", L10n.inboxviewTumu),
        ("dua", L10n.spiritfavoritescopyDualar),
        ("ayet", L10n.spiritfavoritescopyAyetler),
        ("editorial", L10n.guideviewYazilar),
        ("zikir", L10n.spiritfavoritescopyZikirler),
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
        case "dua": L10n.spiritualjourneymodelsDua
        case "ayet": L10n.spiritualjourneymodelsAyet
        case "editorial": L10n.spiritfavoritescopyYazi
        case "zikir": L10n.spiritualjourneymodelsZikir
        case "hadis": L10n.spiritfavoritescopyHadis
        default: L10n.spiritfavoritescopyIcerik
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
        case "dua": L10n.spiritfavoritescopyHenuzKaydettiginBirDuaYok
        case "ayet": L10n.spiritfavoritescopyHenuzKaydettiginBirAyetYok
        case "editorial": L10n.spiritfavoritescopyHenuzKaydettiginBirYaziYok
        case "zikir": L10n.spiritfavoritescopyHenuzKaydettiginBirZikirYok
        default: L10n.spiritfavoritescopyHenuzKaydettiginBirIcerikYok
        }
    }

    static func emptyBody(_ filter: String) -> String {
        switch filterKey(filter) {
        case "dua": L10n.spiritfavoritescopyBegendiginDualariKalpSimgesineDokunarakBurayaEkleyebilirsin
        case "ayet": L10n.spiritfavoritescopyBegendiginAyetleriKalpSimgesineDokunarakBurayaEkleyebilirsin
        case "editorial": L10n.spiritfavoritescopyBegendiginYazilariKalpSimgesineDokunarakBurayaEkleyebilirsin
        case "zikir": L10n.spiritfavoritescopyBegendiginZikirleriKalpSimgesineDokunarakBurayaEkleyebilirsin
        default: L10n.spiritfavoritescopyBegendiginIcerikleriKalpSimgesineDokunarakBurayaEkleyebilirsin
        }
    }
}
