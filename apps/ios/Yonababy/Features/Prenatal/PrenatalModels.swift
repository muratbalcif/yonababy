import Foundation

struct PrenatalBoard: Decodable, Equatable, Sendable {
    var pregnancyId: String?
    var gestationalDay: Int?
    var week: Int?
    var day: Int?
    var disclaimerTr: String
    var disclaimerEn: String
    var upcoming: [PrenatalItem]
    var scheduled: [PrenatalItem]
    var completed: [PrenatalItem]
    var resultPending: [PrenatalItem]
    var doctorRecommended: [PrenatalItem]
    var calendar: [PrenatalItem]
}

struct PrenatalItem: Decodable, Equatable, Identifiable, Sendable {
    var recordId: String?
    var definitionId: String?
    var custom: Bool
    var titleTr: String
    var titleEn: String
    var descriptionTr: String?
    var descriptionEn: String?
    var category: String
    var testKind: String
    var recommendationType: String
    var screeningGroup: String?
    var alternative: Bool
    var mandatory: Bool
    var sourceName: String?
    var sourceUrl: String?
    var guidelineVersion: String?
    var guideSlug: String? = nil
    var windowStart: String?
    var windowEnd: String?
    var pastWindow: Bool
    var status: String
    var appointmentAt: String?
    var completedAt: String?
    var doctorName: String?
    var hospitalName: String?
    var notes: String?
    var reminderEnabled: Bool
    var reminderAt: String?
    var attachmentCount: Int
    var bucket: String?

    var id: String { recordId ?? definitionId ?? titleTr }

    enum CodingKeys: String, CodingKey {
        case recordId = "id"
        case definitionId, custom, titleTr, titleEn, descriptionTr, descriptionEn, category, testKind
        case recommendationType, screeningGroup, alternative, mandatory, sourceName, sourceUrl, guidelineVersion, guideSlug
        case windowStart, windowEnd, pastWindow, status, appointmentAt, completedAt, doctorName, hospitalName
        case notes, reminderEnabled, reminderAt, attachmentCount, bucket
    }
}

struct PrenatalWrite: Encodable, Sendable {
    var definitionId: String?
    var customTitle: String?
    var status: String?
    var appointmentAt: String?
    var completedAt: String?
    var doctorName: String?
    var hospitalName: String?
    var notes: String?
    var reminderEnabled: Bool?
    var reminderAt: String?
}

struct PrenatalUpload: Decodable, Sendable {
    var id: String
    var url: String
}

enum PrenatalText {
    static func title(_ item: PrenatalItem, english: Bool) -> String {
        english ? item.titleEn : item.titleTr
    }

    static func purpose(_ item: PrenatalItem, english: Bool) -> String {
        (english ? item.descriptionEn : item.descriptionTr) ?? ""
    }

    static func kind(_ value: String, english: Bool) -> String {
        switch value {
        case "SCREENING": return english ? "Screening option" : "Tarama seçeneği"
        case "LABORATORY": return english ? "Laboratory" : "Laboratuvar"
        case "IMAGING": return english ? "Imaging" : "Görüntüleme"
        case "VISIT": return english ? "Visit" : "Muayene"
        case "MONITORING": return english ? "Monitoring" : "İzlem"
        default: return english ? "Clinician plan" : "Hekim planı"
        }
    }

    static func status(_ value: String, english: Bool) -> String {
        switch value {
        case "DOCTOR_RECOMMENDED": return english ? "Clinician suggested" : "Hekim önerdi"
        case "SCHEDULED": return english ? "Scheduled" : "Randevu var"
        case "COMPLETED": return english ? "Completed" : "Tamamlandı"
        case "RESULT_PENDING": return english ? "Result pending" : "Sonuç bekleniyor"
        case "NOT_APPLICABLE": return english ? "Not for this plan" : "Bu planda yok"
        case "DECLINED": return english ? "Declined" : "Yapılmayacak"
        default: return english ? "Not planned" : "Planlanmadı"
        }
    }

    static func screening(_ item: PrenatalItem, english: Bool) -> String {
        if item.alternative {
            return english
                ? "This is one screening option. Another option can take its place. It is not a diagnostic test."
                : "Bu bir tarama seçeneğidir. Başka bir seçenek onun yerine geçebilir. Tanı testi değildir."
        }
        return english
            ? "The timing is a general window. Your clinician decides the plan."
            : "Zaman aralığı genel bir penceredir. Planı hekimin belirler."
    }
}
