import Foundation

struct GuideCategory: Decodable, Equatable, Identifiable, Sendable {
    var slug: String
    var titleTr: String
    var titleEn: String
    var description: String?
    var sortOrder: Int
    var id: String { slug }
}

struct GuideCard: Decodable, Equatable, Identifiable, Sendable {
    var slug: String
    var titleTr: String
    var summaryTr: String
    var categorySlug: String
    var categoryTitleTr: String
    var readingMinutes: Int
    var publishedAt: String?
    var coverImageKey: String?
    var saved: Bool
    var forYourWeek: Bool?
    var minPregnancyDay: Int?
    var maxPregnancyDay: Int?
    var id: String { slug }

    /// İncelenen haftanın günleriyle kesişir. Aralığı olmayan yazı haftaya özel sayılmaz.
    func suits(week: Int) -> Bool {
        guard minPregnancyDay != nil || maxPregnancyDay != nil else { return false }
        return (minPregnancyDay ?? 0) <= week * 7 + 6 && (maxPregnancyDay ?? .max) >= week * 7
    }
}

struct GuidePage: Decodable, Equatable, Sendable {
    var items: [GuideCard]
    var nextOffset: Int?
}

struct GuideSuggested: Decodable, Equatable, Sendable {
    var gestationalDay: Int?
    var week: Int?
    var noticeTr: String
    var items: [GuideCard]
}

struct GuideSource: Codable, Equatable, Sendable {
    var sourceTitle: String
    var publisher: String
    var sourceUrl: String
    var publicationYear: Int
    var publicationNumber: String
    var sourcePageStart: Int
    var sourcePageEnd: Int
    var verifiedAt: String
    var citation: String
}

struct GuideArticle: Codable, Equatable, Sendable {
    var slug: String
    var titleTr: String
    var summaryTr: String
    var bodyTr: String
    var categorySlug: String
    var categoryTitleTr: String
    var readingMinutes: Int
    var publishedAt: String?
    var coverImageKey: String?
    var saved: Bool
    var updatedAt: String
    var noticeTr: String
    var sources: [GuideSource]
}

protocol GuideRepositoryProtocol: Sendable {
    func categories() async throws -> [GuideCategory]
    func page(category: String?, query: String?, saved: Bool, offset: Int) async throws -> GuidePage
    func suggested() async throws -> GuideSuggested
    func detail(slug: String) async throws -> GuideArticle
    func setSaved(slug: String, saved: Bool) async throws -> GuideArticle
}

struct GuideRepository: GuideRepositoryProtocol {
    var api: APIClient

    func categories() async throws -> [GuideCategory] {
        try await api.get("/api/v1/pregnancy-guide/categories")
    }

    func page(category: String?, query: String?, saved: Bool, offset: Int) async throws -> GuidePage {
        var parts = ["offset=\(offset)"]
        if let category, !category.isEmpty { parts.append("category=\(category)") }
        if let query, query.count >= 2, let encoded = query.addingPercentEncoding(withAllowedCharacters: .urlQueryAllowed) {
            parts.append("q=\(encoded)")
        }
        if saved { parts.append("saved=1") }
        return try await api.get("/api/v1/pregnancy-guide?\(parts.joined(separator: "&"))")
    }

    func suggested() async throws -> GuideSuggested {
        try await api.get("/api/v1/pregnancy-guide/suggested")
    }

    func detail(slug: String) async throws -> GuideArticle {
        do {
            let article: GuideArticle = try await api.get("/api/v1/pregnancy-guide/\(slug)")
            GuideCache.write(article)
            return article
        } catch {
            if let cached = GuideCache.read(slug) { return cached }
            throw error
        }
    }

    func setSaved(slug: String, saved: Bool) async throws -> GuideArticle {
        let article: GuideArticle = if saved {
            try await api.post("/api/v1/pregnancy-guide/\(slug)/save", body: GuideEmpty())
        } else {
            try await api.delete("/api/v1/pregnancy-guide/\(slug)/save", body: GuideEmpty())
        }
        GuideCache.write(article)
        return article
    }
}

private struct GuideEmpty: Encodable {}

enum GuideCache {
    private static let defaults = UserDefaults.standard

    static func write(_ article: GuideArticle) {
        guard let data = try? JSONEncoder().encode(article) else { return }
        defaults.set(data, forKey: "guide.\(article.slug)")
    }

    static func read(_ slug: String) -> GuideArticle? {
        guard let data = defaults.data(forKey: "guide.\(slug)") else { return nil }
        return try? JSONDecoder().decode(GuideArticle.self, from: data)
    }
}
