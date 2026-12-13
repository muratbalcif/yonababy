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
    static let guest = L10n.profilemodelsMisafirOturumuBuHesaptaDururGebelikAniVe
    static let registered = L10n.profilemodelsGebelikYolculugundakiBilgileriniBuradanYonetebilirsin
    static let missingPregnancy = L10n.babyviewKayitliGebelikTarihiYok
    static let deletionNote = L10n.profilemodelsHesapSilmeBirTaleptirHesapBuEkrandanSilinmez
    static let deletionSent = L10n.profilemodelsSilmeTalebiAlindiHesapHemenSilinmez
    static let sessionHeld = L10n.appmodelBaglantiKurulamadiOturumDuruyor

    static func nameError(_ value: String) -> String? {
        if value.trimmingCharacters(in: .whitespacesAndNewlines).count > 80 {
            return L10n.profilemodelsGorunenAdEnFazla80KarakterOlabilir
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
        case true: L10n.profilemodelsEPostaDogrulanmis
        case false: L10n.profilemodelsEPostaHenuzDogrulanmamis
        case nil: nil
        }
    }

    static func canRequestDeletion(_ status: String?) -> Bool {
        status == nil || status == "rejected" || status == "cancelled"
    }

    static func deletionStatus(_ status: String) -> String {
        switch status {
        case "pending": L10n.profilemodelsSilmeTalebiBekliyor
        case "in_progress": L10n.profilemodelsSilmeTalebiIsleniyor
        case "completed": L10n.profilemodelsSilmeTalebiTamamlandi
        case "rejected": L10n.profilemodelsSilmeTalebiReddedildi
        case "cancelled": L10n.profilemodelsSilmeTalebiIptalEdildi
        default: L10n.profilemodelsSilmeTalebi(String(describing: status))
        }
    }
}
