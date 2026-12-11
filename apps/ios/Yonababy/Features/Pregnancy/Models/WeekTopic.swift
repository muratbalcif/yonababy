import Foundation

/// Yayımlanmış düz metni konu satırlarına ayırır. Metin aynen kalır; yalnız başlık ve ikon seçilir.
/// shortcut: konu Türkçe kelime köküyle bulunur, API konu alanı verirse bu dosya kalkar.
enum WeekTopic: CaseIterable {
    case brain, heart, bones, face, senses, movement, growth
    case attention, nutrition, care, symptoms, body

    static let baby: [WeekTopic] = [.brain, .heart, .bones, .face, .senses, .movement, .growth]
    static let mother: [WeekTopic] = [.attention, .nutrition, .care, .symptoms, .body]

    private var stems: [String] {
        switch self {
        case .brain: return ["beyin", "beyn", "sinir", "nöral", "omurilik"]
        case .heart: return ["kalp", "kalb", "dolaşım", "damar"]
        case .bones: return ["kemik", "kas", "iskelet", "kıkırdak"]
        case .face: return ["hatlar", "burun", "burn", "dudak", "çene", "göz", "kaş", "kirpik"]
        case .senses: return ["duyu", "duya", "duyma", "işit", "kulak", "koku", "tat"]
        case .movement: return ["hareket", "tekme", "kıpır", "yutkun"]
        case .attention: return ["doktor", "hekim", "acil", "kanama", "ateş"]
        case .nutrition: return ["beslen", "besin", "protein", "vitamin", "demir", "öğün", "yemek"]
        case .care: return ["dinlen", "uyku", "uyu", "yürüyüş", "egzersiz", "mola"]
        case .symptoms: return ["bulantı", "kabız", "ağrı", "yorgun", "şiş", "kramp", "yanma"]
        case .growth, .body: return []
        }
    }

    struct Item: Equatable {
        var topic: WeekTopic
        var text: String
    }

    static func items(_ text: String, topics: [WeekTopic]) -> [Item] {
        let paragraphs = split(text, #"\n\s*\n"#)
        let whole = paragraphs.count > 1
        let pieces = whole ? paragraphs : paragraphs.flatMap { split($0, #"(?<=[^\d\s][.!?])\s+(?=\p{Lu})"#) }
        var rows: [Item] = []
        for piece in pieces {
            let words = piece.lowercased(with: Locale(identifier: "tr")).split { !$0.isLetter }
            var found: WeekTopic?
            var best = 0
            for topic in topics {
                let hits = words.filter { word in topic.stems.contains { word.hasPrefix($0) } }.count
                if hits > best { (found, best) = (topic, hits) }
            }
            // Konusu belli olmayan cümle önceki cümlenin devamıdır.
            if !whole, let last = rows.last, found == nil || found == last.topic {
                rows[rows.count - 1].text += " " + piece
            } else if let topic = found ?? topics.last {
                rows.append(Item(topic: topic, text: piece))
            }
        }
        return rows
    }

    private static func split(_ text: String, _ pattern: String) -> [String] {
        guard let regex = try? NSRegularExpression(pattern: pattern) else { return [text] }
        let source = text as NSString
        var parts: [String] = []
        var cursor = 0
        for match in regex.matches(in: text, range: NSRange(location: 0, length: source.length)) {
            parts.append(source.substring(with: NSRange(location: cursor, length: match.range.location - cursor)))
            cursor = match.range.location + match.range.length
        }
        parts.append(source.substring(from: cursor))
        return parts.map { $0.trimmingCharacters(in: .whitespacesAndNewlines) }.filter { !$0.isEmpty }
    }

    /// Sunucudaki `gestationalTrimester` sınırlarıyla aynıdır; incelenen hafta kullanıcınınkinden farklı olabilir.
    static func trimester(_ week: Int) -> Int { week <= 13 ? 1 : week <= 27 ? 2 : 3 }
}
