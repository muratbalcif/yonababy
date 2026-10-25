import Foundation

struct HospitalBag: Decodable, Equatable, Sendable {
    var pregnancyId: String?
    var disclaimerTr: String
    var disclaimerEn: String
    var packedCount: Int
    var totalCount: Int
    var categories: [HospitalBagCategory]
}

struct HospitalBagCategory: Decodable, Equatable, Identifiable, Sendable {
    var id: String
    var code: String
    var nameTr: String
    var nameEn: String
    var descriptionTr: String?
    var descriptionEn: String?
    var items: [HospitalBagItem]
}

struct HospitalBagItem: Decodable, Equatable, Identifiable, Sendable {
    var recordId: String?
    var templateItemId: String?
    var categoryId: String
    var custom: Bool
    var nameTr: String
    var nameEn: String
    var descriptionTr: String?
    var descriptionEn: String?
    var quantity: Int
    var quantityLabelTr: String
    var quantityLabelEn: String
    var priority: String
    var status: String
    var note: String?

    var id: String { recordId ?? templateItemId ?? nameTr }
    var rowKey: String { id }

    enum CodingKeys: String, CodingKey {
        case recordId = "id"
        case templateItemId, categoryId, custom, nameTr, nameEn, descriptionTr, descriptionEn
        case quantity, quantityLabelTr, quantityLabelEn, priority, status, note
    }
}

struct HospitalBagList: Decodable, Equatable, Identifiable, Sendable {
    var code: String
    var titleTr: String
    var titleEn: String
    var descriptionTr: String?
    var descriptionEn: String?
    var itemCount: Int
    var id: String { code }
}

struct HospitalBagListItem: Decodable, Equatable, Identifiable, Sendable {
    var id: String
    var nameTr: String
    var nameEn: String
    var descriptionTr: String?
    var descriptionEn: String?
    var quantity: Int
    var quantityLabelTr: String
    var quantityLabelEn: String
    var priority: String
}

struct HospitalBagListDetail: Decodable, Equatable, Sendable {
    var code: String
    var titleTr: String
    var titleEn: String
    var descriptionTr: String?
    var descriptionEn: String?
    var itemCount: Int
    var items: [HospitalBagListItem]
}

struct HospitalBagListPage: Decodable, Sendable {
    var items: [HospitalBagList]
}

struct HospitalBagApply: Decodable, Sendable {
    var added: Int
    var alreadyPresent: Int
    var bag: HospitalBag
}

struct HospitalBagApplyBody: Encodable, Sendable {
    var itemIds: [String]?

    func encode(to encoder: Encoder) throws {
        var container = encoder.container(keyedBy: CodingKeys.self)
        try container.encodeIfPresent(itemIds, forKey: .itemIds)
    }

    private enum CodingKeys: String, CodingKey { case itemIds }
}

struct HospitalBagGuide: Decodable, Equatable, Identifiable, Sendable {
    var code: String
    var titleTr: String
    var titleEn: String
    var bodyTr: String
    var bodyEn: String
    var id: String { code }
}

struct HospitalBagGuidePage: Decodable, Sendable {
    var items: [HospitalBagGuide]
}

struct HospitalBagWrite: Encodable, Sendable {
    var templateItemId: String?
    var categoryId: String?
    var customName: String?
    var status: String?
    var quantity: Int?
    var note: String?
    var removed: Bool?
}

enum HospitalBagText {
    static func name(_ item: HospitalBagItem, english: Bool) -> String {
        english ? item.nameEn : item.nameTr
    }

    static func priority(_ value: String, english: Bool) -> String {
        switch value {
        case "ESSENTIAL": return english ? "Often packed" : "Öncelikli"
        case "RECOMMENDED": return english ? "Suggested" : "Önerilen"
        default: return english ? "Optional" : "İsteğe bağlı"
        }
    }

    static func status(_ value: String, english: Bool) -> String {
        switch value {
        case "TO_BUY": return english ? "To buy" : "Alınacak"
        case "READY": return english ? "Ready" : "Hazır"
        case "PACKED": return english ? "Packed" : "Çantaya kondu"
        default: return english ? "Not started" : "Başlamadı"
        }
    }
}
