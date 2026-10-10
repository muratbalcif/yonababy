import Foundation

struct ProfileAccount: Decodable, Equatable {
    var id: String
    var email: String?
    var displayName: String?
    var status: String
    var emailVerified: Bool?
    var hasPassword: Bool
    var hasGoogle: Bool
    var deletionRequest: DeletionRequest?

    var isGuest: Bool { status == "guest" }

    init(
        id: String,
        email: String? = nil,
        displayName: String? = nil,
        status: String,
        emailVerified: Bool? = nil,
        hasPassword: Bool = false,
        hasGoogle: Bool = false,
        deletionRequest: DeletionRequest? = nil
    ) {
        self.id = id
        self.email = email
        self.displayName = displayName
        self.status = status
        self.emailVerified = emailVerified
        self.hasPassword = hasPassword
        self.hasGoogle = hasGoogle
        self.deletionRequest = deletionRequest
    }

    init(from decoder: Decoder) throws {
        let box = try decoder.container(keyedBy: CodingKeys.self)
        id = try box.decode(String.self, forKey: .id)
        email = try box.decodeIfPresent(String.self, forKey: .email)
        displayName = try box.decodeIfPresent(String.self, forKey: .displayName)
        status = try box.decodeIfPresent(String.self, forKey: .status) ?? ""
        emailVerified = try box.decodeIfPresent(Bool.self, forKey: .emailVerified)
        hasPassword = try box.decodeIfPresent(Bool.self, forKey: .hasPassword) ?? false
        hasGoogle = try box.decodeIfPresent(Bool.self, forKey: .hasGoogle) ?? false
        deletionRequest = try box.decodeIfPresent(DeletionRequest.self, forKey: .deletionRequest)
    }

    private enum CodingKeys: String, CodingKey {
        case id, email, displayName, status, emailVerified, hasPassword, hasGoogle, deletionRequest
    }
}

struct DeletionRequest: Decodable, Equatable {
    var id: String
    var status: String
    var requestedAt: String
}

struct ProfilePreferences: Equatable {
    var growth: Bool
    var spirit: Bool
    var care: Bool
    var journal: Bool

    init(growth: Bool = true, spirit: Bool = true, care: Bool = true, journal: Bool = false) {
        self.growth = growth
        self.spirit = spirit
        self.care = care
        self.journal = journal
    }
}

extension ProfilePreferences: Decodable {
    init(from decoder: Decoder) throws {
        let box = try decoder.container(keyedBy: CodingKeys.self)
        growth = try box.decodeIfPresent(Bool.self, forKey: .growth) ?? true
        spirit = try box.decodeIfPresent(Bool.self, forKey: .spirit) ?? true
        care = try box.decodeIfPresent(Bool.self, forKey: .care) ?? true
        journal = try box.decodeIfPresent(Bool.self, forKey: .journal) ?? false
    }

    private enum CodingKeys: String, CodingKey {
        case growth, spirit, care, journal
    }
}

struct PreferenceWrite: Encodable, Equatable {
    var growth: Bool
    var spirit: Bool
    var care: Bool
    var journal: Bool
}

struct DisplayNameBody: Encodable, Equatable {
    var displayName: String?
}

enum ProfileLoad: Equatable {
    case ready
    case unauthorized
    case failed
}

enum ProfileCopy {
    static let guest = "Misafir oturumu bu hesapta durur. Gebelik, anı ve tercihler bu misafir kaydına bağlıdır. E-posta ve parola bu oturumda yok."
    static let registered = "Gebelik yolculuğundaki bilgilerini buradan yönetebilirsin."
    static let missingPregnancy = "Kayıtlı gebelik tarihi yok."
    static let deletionNote = "Hesap silme bir taleptir; hesap bu ekrandan silinmez."
    static let deletionSent = "Silme talebi alındı. Hesap hemen silinmez."
    static let sessionHeld = "Bağlantı kurulamadı. Oturum duruyor."

    static func nameError(_ value: String) -> String? {
        if value.trimmingCharacters(in: .whitespacesAndNewlines).count > 80 {
            return "Görünen ad en fazla 80 karakter olabilir."
        }
        return nil
    }

    static func message(_ error: Error) -> String {
        guard let failure = error as? APIFailure else { return sessionHeld }
        if failure.status == nil { return sessionHeld }
        return failure.message
    }

    static func verification(_ verified: Bool?) -> String? {
        switch verified {
        case true: "E-posta doğrulanmış."
        case false: "E-posta henüz doğrulanmamış."
        case nil: nil
        }
    }

    static func deletionStatus(_ status: String) -> String {
        switch status {
        case "pending": "Silme talebi bekliyor."
        case "in_progress": "Silme talebi işleniyor."
        case "completed": "Silme talebi tamamlandı."
        case "rejected": "Silme talebi reddedildi."
        case "cancelled": "Silme talebi iptal edildi."
        default: "Silme talebi: \(status)"
        }
    }
}
