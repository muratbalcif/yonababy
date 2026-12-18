import Foundation

enum Endpoint {
    static let pregnancy = "/api/v1/pregnancy"
    static let pregnancyBirth = "/api/v1/pregnancy/birth"
    static let pregnancyBirthUndo = "/api/v1/pregnancy/birth/undo"
    static let storyBookPurchase = "/api/v1/story-book/purchase"
    static let storyBookVerify = "/api/v1/story-book/purchase/verify"
    static let storyBookRestore = "/api/v1/story-book/purchase/restore"
    static let storyBookPdf = "/api/v1/story-book/pdf"
    static let storyBookPreview = "/api/v1/story-book/preview"
    static let preferences = "/api/v1/preferences"
    static let daily = "/api/v1/daily"
    static let journal = "/api/v1/journal"
    static let journalLatest = "/api/v1/journal?limit=1"

    static func journalList(page: Int, limit: Int, week: Int? = nil) -> String {
        var path = "/api/v1/journal?page=\(page)&limit=\(limit)"
        if let week {
            path += "&week=\(week)"
        }
        return path
    }

    static func journalEntry(_ id: String) -> String {
        "/api/v1/journal/\(id)"
    }

    static func journalPhotoAllowance(_ id: String) -> String {
        "/api/v1/journal/photo-allowance?entryId=\(id)"
    }

    static let journalPhotoChallenge = "/api/v1/journal/photo-rewards/challenges"

    static func journalMedia(_ id: String) -> String {
        "/api/v1/journal/\(id)/media"
    }

    static func journalMediaContent(_ entryId: String, _ mediaId: String) -> String {
        "/api/v1/journal/\(entryId)/media/\(mediaId)/content"
    }
    static let journey = "/api/v1/content/journey"
    static let contentCatalog = "/api/v1/content"
    static let contentFavorites = "/api/v1/content/favorites"
    static let contentHistory = "/api/v1/content/history"
    static let contentThemes = "/api/v1/content/themes"
    static let birthPreparation = "/api/v1/content/birth-preparation"

    static func contentItem(_ id: String) -> String {
        "/api/v1/content/\(id)"
    }

    static func contentFavorite(_ id: String) -> String {
        "/api/v1/content/\(id)/favorite"
    }

    static func journeyRefresh(role: String, exclude: String) -> String {
        var path = "/api/v1/content/journey/refresh?role=\(query(role))"
        if !exclude.isEmpty {
            path += "&exclude=\(query(exclude))"
        }
        return path
    }

    private static func query(_ value: String) -> String {
        value.addingPercentEncoding(withAllowedCharacters: .urlQueryAllowed) ?? value
    }
    static let me = "/api/v1/me"
    static let userProfile = "/api/v1/users/me"
    static let deletionCancel = "/api/v1/account-deletion-requests/me/cancel"
    static let guest = "/api/v1/auth/guest"
    static let login = "/api/v1/auth/login"
    static let register = "/api/v1/auth/register"
    static let refresh = "/api/v1/auth/refresh"
    static let firebase = "/api/v1/auth/firebase"
    static let upgradeGuest = "/api/v1/auth/upgrade-guest"
    static let logout = "/api/v1/auth/logout"
    static let passwordResetRequest = "/api/v1/auth/password-reset/request"
    static let passwordResetConfirm = "/api/v1/auth/password-reset/confirm"
    static let couple = "/api/v1/couple-sharing"
    static let coupleInvitations = "/api/v1/couple-sharing/invitations"
    static let devices = "/api/v1/notifications/devices"
    static let notificationPreferences = "/api/v1/notifications/preferences"
    static let notificationUnread = "/api/v1/notifications/unread-count"
    static let dailyCategories = "/api/v1/daily/categories"
    static let passwordChange = "/api/v1/auth/password"
    static let linkFirebase = "/api/v1/auth/link-firebase"
    static let notifications = "/api/v1/notifications"
    static let notificationsReadAll = "/api/v1/notifications/read-all"
    static let babyNameTraits = "/api/v1/baby-names/traits"
    static let babyNameSave = "/api/v1/pregnancy/baby-name"

    static func notificationRead(_ id: String) -> String {
        "/api/v1/notifications/\(id)/read"
    }

    static func notifications(page: Int, unread: Bool) -> String {
        var path = "/api/v1/notifications?page=\(page)&limit=20"
        if unread { path += "&unread=true" }
        return path
    }

    static func device(_ id: String) -> String {
        "/api/v1/notifications/devices/\(id)"
    }

    static func babyNameFavorite(_ id: String) -> String {
        "/api/v1/baby-names/\(id)/favorite"
    }

    static func babyNames(_ query: BabyNameQuery) -> String {
        var items = [
            URLQueryItem(name: "limit", value: String(min(max(query.limit, 1), BabyNameRules.pageSize))),
            URLQueryItem(name: "seed", value: query.seed),
        ]
        if query.gender == "female" || query.gender == "male" || query.gender == "unisex" {
            items.append(URLQueryItem(name: "gender", value: query.gender))
        }
        let traits = Array(query.traits.prefix(3))
        if !traits.isEmpty {
            items.append(URLQueryItem(name: "traits", value: traits.joined(separator: ",")))
        }
        let search = query.search.trimmingCharacters(in: .whitespacesAndNewlines)
        if !search.isEmpty {
            items.append(URLQueryItem(name: "search", value: String(search.prefix(40))))
        }
        if query.favorites {
            items.append(URLQueryItem(name: "favorites", value: "true"))
        }
        if let cursor = query.cursor?.trimmingCharacters(in: .whitespacesAndNewlines), !cursor.isEmpty {
            items.append(URLQueryItem(name: "cursor", value: cursor))
        }
        return queryPath("/api/v1/baby-names", items)
    }

    static func week(_ number: Int) -> String {
        "/api/v1/pregnancy/weeks/\(number)"
    }

    static let forumCategories = "/api/v1/forum/categories"
    static let forumQuestionTemplates = "/api/v1/forum/question-templates"
    static let forumDailyQuestion = "/api/v1/forum/question-templates/daily"
    static let forumTopics = "/api/v1/forum/topics"
    static let forumLikes = "/api/v1/forum/likes"
    static let forumReports = "/api/v1/forum/reports"
    static let forumNickname = "/api/v1/forum/me/profile"

    static func forumMe(page: Int, limit: Int) -> String {
        queryPath("/api/v1/forum/me", pageItems(page, limit))
    }

    static let forumActivitySummary = "/api/v1/forum/me/summary"

    static func forumMine(_ kind: String, page: Int, limit: Int) -> String {
        queryPath("/api/v1/forum/me/\(kind)", pageItems(page, limit))
    }

    static func forumTopics(page: Int, limit: Int, categoryId: String?, sort: String, query: String?) -> String {
        queryPath("/api/v1/forum/topics", [
            URLQueryItem(name: "page", value: String(page)),
            URLQueryItem(name: "limit", value: String(limit)),
            URLQueryItem(name: "sort", value: sort),
            categoryId.map { URLQueryItem(name: "categoryId", value: $0) },
            searchItem(query),
        ].compactMap { $0 })
    }

    static func forumTopic(_ id: String, page: Int, limit: Int, replyId: String? = nil, roots: Bool = false) -> String {
        var items = pageItems(page, limit)
        if roots { items.append(URLQueryItem(name: "roots", value: "true")) }
        if let replyId, !replyId.isEmpty {
            items.append(URLQueryItem(name: "replyId", value: replyId))
        }
        return queryPath("/api/v1/forum/topics/\(id)", items)
    }

    static func forumReplies(_ id: String, page: Int, limit: Int, parentReplyId: String? = nil, roots: Bool = false) -> String {
        var items = pageItems(page, limit)
        if let parentReplyId, !parentReplyId.isEmpty {
            items.append(URLQueryItem(name: "parentReplyId", value: parentReplyId))
        }
        if roots { items.append(URLQueryItem(name: "roots", value: "true")) }
        return queryPath("/api/v1/forum/topics/\(id)/replies", items)
    }

    static func forumReplyCreate(_ id: String) -> String {
        "/api/v1/forum/topics/\(id)/replies"
    }

    static func forumTopicUpdate(_ id: String) -> String {
        "/api/v1/forum/topics/\(id)"
    }

    static func forumReply(_ id: String) -> String {
        "/api/v1/forum/replies/\(id)"
    }

    static func forumFollow(_ id: String) -> String {
        "/api/v1/forum/topics/\(id)/follow"
    }

    static func forumFollowing(page: Int, limit: Int, query: String?) -> String {
        queryPath("/api/v1/forum/following", pageItems(page, limit) + [searchItem(query)].compactMap { $0 })
    }

    private static func searchItem(_ query: String?) -> URLQueryItem? {
        let term = query?.trimmingCharacters(in: .whitespacesAndNewlines) ?? ""
        guard term.count >= 2 else { return nil }
        return URLQueryItem(name: "q", value: String(term.prefix(80)))
    }

    private static func pageItems(_ page: Int, _ limit: Int) -> [URLQueryItem] {
        [URLQueryItem(name: "page", value: String(page)), URLQueryItem(name: "limit", value: String(limit))]
    }

    private static func queryPath(_ path: String, _ items: [URLQueryItem]) -> String {
        var parts = URLComponents()
        parts.queryItems = items
        return path + "?" + (parts.percentEncodedQuery ?? "")
    }
}
