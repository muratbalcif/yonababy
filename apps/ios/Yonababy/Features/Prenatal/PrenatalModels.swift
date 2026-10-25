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
        case "SCREENING": return english ? L10n.prenatalmodelsScreeningOption : L10n.prenatalmodelsTaramaSecenegi
        case "LABORATORY": return english ? L10n.prenatalmodelsLaboratory : L10n.prenatalmodelsLaboratuvar
        case "IMAGING": return english ? L10n.prenatalmodelsImaging : L10n.prenatalmodelsGoruntuleme
        case "VISIT": return english ? L10n.prenatalmodelsVisit : L10n.prenatalmodelsMuayene
        case "MONITORING": return english ? L10n.prenatalmodelsMonitoring : L10n.prenatalmodelsIzlem
        default: return english ? L10n.prenatalmodelsClinicianPlan : L10n.prenatalmodelsHekimPlani
        }
    }

    static func status(_ value: String, english: Bool) -> String {
        switch value {
        case "DOCTOR_RECOMMENDED": return english ? L10n.prenatalmodelsClinicianSuggested : L10n.prenatalmodelsHekimOnerdi
        case "SCHEDULED": return english ? L10n.prenatalmodelsScheduled : L10n.prenatalmodelsRandevuVar
        case "COMPLETED": return english ? L10n.prenatalmodelsCompleted : L10n.prenatalmodelsTamamlandi
        case "RESULT_PENDING": return english ? L10n.prenatalmodelsResultPending : L10n.prenatalmodelsSonucBekleniyor
        case "NOT_APPLICABLE": return english ? L10n.prenatalmodelsNotForThisPlan : L10n.prenatalmodelsBuPlandaYok
        case "DECLINED": return english ? L10n.prenatalmodelsDeclined : L10n.prenatalmodelsYapilmayacak
        default: return english ? L10n.prenatalmodelsNotPlanned : L10n.prenatalmodelsPlanlanmadi
        }
    }

    static func screening(_ item: PrenatalItem, english: Bool) -> String {
        if item.alternative {
            return english
                ? L10n.prenatalmodelsThisIsOneScreeningOptionAnotherOptionCan
                : L10n.prenatalmodelsBuBirTaramaSecenegidirBaskaBirSecenekOnun
        }
        return english
            ? L10n.prenatalmodelsTheTimingIsAGeneralWindowYourClinician
            : L10n.prenatalmodelsZamanAraligiGenelBirPenceredirPlaniHekiminBelirler
    }
}
