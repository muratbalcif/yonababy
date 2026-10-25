import Foundation

enum SpiritReadingText {
    static func plain(_ value: String?) -> String {
        guard let value else { return "" }
        var text = value.replacingOccurrences(of: "\u{00a0}", with: " ")
        text = remove(text, pattern: #"\[[^\[\]\n]{0,300}\]"#, when: isCitation)
        text = remove(text, pattern: #"(?i)\bquran\s+sura\s*=\s*"?\d+"?"#)
        text = remove(text, pattern: #"(?i)(?<![A-Za-z0-9_])"?(?:aya_start|aya_end|sura)"?\s*=\s*"?\d+"?"#)
        return collapse(text)
    }

    static func verseCitation(chapter: String?, verse: Int?) -> String? {
        let name = chapter?.trimmingCharacters(in: .whitespacesAndNewlines) ?? ""
        guard let verse, verse > 0, !name.isEmpty else { return nil }
        let titled = name.lowercased(with: Locale(identifier: "tr")).hasSuffix("suresi") ? name : L10n.spiritreadingtextSuresi(String(describing: name))
        return L10n.spiritreadingtextAyet(String(describing: titled), String(describing: verse))
    }

    private static func isCitation(_ chunk: String) -> Bool {
        let folded = chunk.lowercased()
        if folded.contains("aya_start") || folded.contains("aya_end") { return true }
        return folded.contains("quran") && folded.contains("sura")
    }

    private static func remove(_ value: String, pattern: String, when predicate: ((String) -> Bool)? = nil) -> String {
        guard let expression = try? NSRegularExpression(pattern: pattern) else { return value }
        let matches = expression.matches(in: value, range: NSRange(value.startIndex..., in: value)).reversed()
        var text = value
        for match in matches {
            guard let slice = Range(match.range, in: text) else { continue }
            if let predicate, !predicate(String(text[slice])) { continue }
            text.replaceSubrange(slice, with: "")
        }
        return text
    }

    private static func collapse(_ value: String) -> String {
        let lines = value.components(separatedBy: .newlines).map { line in
            line.replacingOccurrences(of: #"[ \t]{2,}"#, with: " ", options: .regularExpression)
                .trimmingCharacters(in: .whitespaces)
        }
        var kept: [String] = []
        var blank = false
        for line in lines {
            if line.isEmpty {
                if !kept.isEmpty { blank = true }
                continue
            }
            if blank { kept.append("") }
            blank = false
            kept.append(line)
        }
        return kept.joined(separator: "\n").trimmingCharacters(in: .whitespacesAndNewlines)
    }
}
