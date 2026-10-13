import Foundation

struct ForumPrompt: Codable, Identifiable, Equatable, Sendable {
    var id: String
    var categoryId: String
    var categoryName: String
    var question: String
    var description: String?
    var sortOrder: Int
}

struct ForumQuestionList: Decodable, Sendable {
    var items: [ForumPrompt]
}

struct ForumDailyQuestion: Decodable, Sendable {
    var date: String
    var assigned: Bool
    var item: ForumPrompt?
}

struct ForumPromptPayload: Equatable, Sendable {
    var date: String
    var item: ForumPrompt?
    var items: [ForumPrompt]
}

struct ForumPromptBoard: Codable, Equatable, Sendable {
    var day: String
    var daily: ForumPrompt?
    var items: [ForumPrompt]
}

enum ForumPromptCache {
    static func istanbulDay(_ date: Date = Date()) -> String {
        let formatter = DateFormatter()
        formatter.calendar = Calendar(identifier: .gregorian)
        formatter.locale = Locale(identifier: "en_US_POSIX")
        formatter.timeZone = TimeZone(identifier: "Europe/Istanbul")
        formatter.dateFormat = "yyyy-MM-dd"
        return formatter.string(from: date)
    }

    static func needsFetch(cachedDay: String?, today: String) -> Bool {
        cachedDay != today
    }

    static func offline(_ cached: ForumPromptBoard?, today: String) -> ForumPromptBoard? {
        guard let cached else { return nil }
        return cached.day == today ? cached : ForumPromptBoard(day: cached.day, daily: nil, items: cached.items)
    }
}
