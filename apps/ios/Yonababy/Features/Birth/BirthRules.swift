import Foundation

struct StorySection: Equatable, Identifiable {
    var week: Int?
    var entries: [JournalEntry]

    var id: String { week.map(String.init) ?? "none" }
}

enum BirthRules {
    static let defaultTitle = L10n.birthrulesBenimHamilelikHikayem
    static let future = L10n.birthrulesDogumTarihiBugundenSonraOlamaz
    static let beforeStart = L10n.birthrulesDogumTarihiGebelikBaslangicindanOnceOlamaz
    static let invalid = L10n.birthrulesBuTarihGecerliDegil
    static let required = L10n.birthrulesDogumTarihiGerekli

    static func todayIso(now: Date = Date()) -> String {
        iso(from: now)
    }

    static func iso(from date: Date) -> String {
        let formatter = DateFormatter()
        formatter.calendar = Calendar(identifier: .gregorian)
        formatter.locale = Locale(identifier: "en_US_POSIX")
        formatter.timeZone = TimeZone(identifier: "Europe/Istanbul")
        formatter.dateFormat = "yyyy-MM-dd"
        return formatter.string(from: date)
    }

    static func date(iso: String) -> Date? {
        calendarDate(iso)
    }

    static func selectableRange(startDate: String?, today: String) -> ClosedRange<Date>? {
        guard let end = date(iso: today) else { return nil }
        let start = startDate.flatMap { date(iso: $0) }
        let lower: Date
        if let start, start <= end {
            lower = start
        } else {
            lower = Calendar(identifier: .gregorian).date(byAdding: .year, value: -1, to: end) ?? end
        }
        return lower...end
    }

    static func issue(birthDate: String, startDate: String?, today: String) -> String? {
        let trimmed = birthDate.trimmingCharacters(in: .whitespacesAndNewlines)
        if trimmed.isEmpty {
            return required
        }
        guard let birth = calendarDate(trimmed), let todayDate = calendarDate(today) else {
            return invalid
        }
        if birth > todayDate {
            return future
        }
        if let startDate, let start = calendarDate(startDate), birth < start {
            return beforeStart
        }
        return nil
    }

    static func sections(_ items: [JournalEntry]) -> [StorySection] {
        let sorted = items.sorted { left, right in
            let leftWeek = left.pregnancyWeek ?? Int.max
            let rightWeek = right.pregnancyWeek ?? Int.max
            if leftWeek != rightWeek { return leftWeek < rightWeek }
            let leftDay = left.pregnancyDay ?? 0
            let rightDay = right.pregnancyDay ?? 0
            if leftDay != rightDay { return leftDay < rightDay }
            if left.entryDate != right.entryDate { return left.entryDate < right.entryDate }
            return left.id < right.id
        }
        var sections: [StorySection] = []
        for entry in sorted {
            if let last = sections.last, last.week == entry.pregnancyWeek {
                sections[sections.count - 1].entries.append(entry)
            } else {
                sections.append(StorySection(week: entry.pregnancyWeek, entries: [entry]))
            }
        }
        return sections
    }

    private static func calendarDate(_ iso: String) -> Date? {
        let parts = iso.split(separator: "-")
        guard parts.count == 3, let year = Int(parts[0]), let month = Int(parts[1]), let day = Int(parts[2]) else {
            return nil
        }
        var calendar = Calendar(identifier: .gregorian)
        calendar.timeZone = TimeZone(identifier: "Europe/Istanbul") ?? .gmt
        var components = DateComponents()
        components.year = year
        components.month = month
        components.day = day
        guard let date = calendar.date(from: components),
              calendar.component(.year, from: date) == year,
              calendar.component(.month, from: date) == month,
              calendar.component(.day, from: date) == day else {
            return nil
        }
        return date
    }
}
