import Foundation

enum CommunityCopy {
    static let account = "Yazmak için hesap gerekir. Okuma misafir oturumuyla sürebilir."
    static let shortQuery = "Arama en az 2 karakter olmalı."
    static let deleteTopic = "Silinen konu toplulukta görünmez."
    static let deleteReply = "Silinen yanıt konuda görünmez."
    static let categoryFixed = "Kategori sonradan değişmez."
    static let nickname = "Yazmadan önce bir rumuz belirle."
    static let discussion = "Tartışma"
    static let share = "Paylaş"
    static let writeComment = "Yorumunu yaz..."
    static let homeLine = "Deneyimlerini paylaş, birlikte güçlen."
    static let askShare = "Topluluğa sorunu paylaş"
    static let askAction = "Soru sor"
    static let dailyQuestion = "Günün sorusu"
    static let openWithQuestion = "Bu soruyla konu aç"
    static let readyQuestions = "Hazır sorular"
    static let accountTitle = "Hesap gerekli"
    static let homeNotice = "Topluluk paylaşımları kişisel deneyimlerdir; tıbbi tavsiye yerine geçmez."
    static let noticeDetails = "Ayrıntılı bilgi"
    static let noResults = "Sonuç bulunamadı."
    static let pinned = "Sabit"
    static let editorial = "Rehber"

    static func topicMeta(comments: Int, likes: Int) -> String { "\(comments) yorum · \(likes) beğeni" }

    static func ago(_ iso: String?) -> String {
        guard let iso, !iso.isEmpty else { return "" }
        let parser = ISO8601DateFormatter()
        parser.formatOptions = [.withInternetDateTime, .withFractionalSeconds]
        let date = parser.date(from: iso) ?? ISO8601DateFormatter().date(from: iso)
        guard let date else { return String(iso.prefix(10)) }
        let minutes = Int(Date().timeIntervalSince(date) / 60)
        if minutes < 1 { return "Az önce" }
        if minutes < 60 { return "\(minutes) dk" }
        if minutes < 60 * 24 { return "\(minutes / 60) sa" }
        if minutes < 60 * 24 * 7 { return "\(minutes / (60 * 24)) g" }
        return String(iso.prefix(10))
    }

    static func comments(_ count: Int) -> String { "Yorumlar (\(count))" }
    static func replying(to name: String) -> String { "\(name) kişisine yanıt veriyorsun" }
    static func moreReplies(_ count: Int) -> String { "Diğer yanıtları göster (\(count))" }
    static let reasons = ["spam", "personal", "insult", "health", "other"]

    static func reasonLabel(_ code: String) -> String {
        switch code {
        case "spam": "Spam"
        case "personal": "Kişisel bilgi"
        case "insult": "Hakaret"
        case "health": "Sağlık riski"
        default: "Diğer"
        }
    }

    static func titleError(_ value: String) -> String? {
        let title = value.trimmingCharacters(in: .whitespacesAndNewlines)
        if title.isEmpty { return "Başlık gerekli." }
        if title.count > 120 { return "Başlık en fazla 120 karakter olabilir." }
        return nil
    }

    static func bodyError(_ value: String) -> String? {
        let body = value.trimmingCharacters(in: .whitespacesAndNewlines)
        if body.isEmpty { return "Metin boş bırakılamaz." }
        if body.count > 4000 { return "Metin en fazla 4000 karakter olabilir." }
        return nil
    }

    static func nicknameError(_ value: String) -> String? {
        let nickname = value.trimmingCharacters(in: .whitespacesAndNewlines)
        let pattern = #"^\p{L}[\p{L}\p{N}]{2,23}$"#
        guard nickname.range(of: pattern, options: .regularExpression) != nil else {
            return "Rumuz 3 ile 24 karakter olmalı ve harf ile rakamdan oluşmalıdır."
        }
        return nil
    }

    static func noteError(_ value: String) -> String? {
        if value.trimmingCharacters(in: .whitespacesAndNewlines).count > 280 {
            return "Not en fazla 280 karakter olabilir."
        }
        return nil
    }

    static func emptyTitle(_ tab: CommunityTab, filtered: Bool, searching: Bool = false) -> String {
        if searching { return "Bu aramada konu bulunamadı." }
        if filtered { return "Bu kategoride henüz konu yok." }
        switch tab {
        case .following: return "Henüz takip ettiğin bir konu yok."
        case .popular: return "Şu anda popüler bir konu bulunmuyor."
        case .categories: return "Henüz kategori bulunmuyor."
        case .latest: return "Henüz bir konu yok."
        }
    }

    static func emptyHint(_ tab: CommunityTab) -> String? {
        switch tab {
        case .latest: "İlk sohbeti sen başlat."
        case .following: "İlgini çeken konuları takip ederek son gelişmeleri burada görebilirsin."
        default: nil
        }
    }

    static func message(_ error: Error) -> String {
        guard let failure = error as? APIFailure else { return "Bir sorun oluştu." }
        if failure.status == nil { return "Bağlantı kurulamadı." }
        return failure.message
    }
}
