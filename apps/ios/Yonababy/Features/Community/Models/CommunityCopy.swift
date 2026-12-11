import Foundation

enum CommunityCopy {
    static let account = L10n.communitycopyYazmakIcinHesapGerekirOkumaMisafirOturumuylaSurebilir
    static let shortQuery = L10n.communitycopyAramaEnAz2KarakterOlmali
    static let deleteTopic = L10n.communitycopySilinenKonuTopluluktaGorunmez
    static let deleteReply = L10n.communitycopySilinenYanitKonudaGorunmez
    static let categoryFixed = L10n.communitycopyKategoriSonradanDegismez
    static let nickname = L10n.communitycopyYazmadanOnceBirRumuzBelirle
    static let discussion = L10n.communitycopyTartisma
    static let share = L10n.guideviewPaylas
    static let writeComment = L10n.communitycopyYorumunuYaz
    static let homeLine = L10n.communitycopyDeneyimleriniPaylasBirlikteGuclen
    static let askShare = L10n.communitycopyToplulugaSorunuPaylas
    static let askAction = L10n.communitycopySoruSor
    static let dailyQuestion = L10n.communitycopyGununSorusu
    static let openWithQuestion = L10n.communitycopyBuSoruylaKonuAc
    static let readyQuestions = L10n.communitycopyHazirSorular
    static let accountTitle = L10n.communitycopyHesapGerekli
    static let homeNotice = L10n.communitycopyToplulukPaylasimlariKisiselDeneyimlerdirTibbiTavsiyeYerineGecmez
    static let noticeDetails = L10n.communitycopyAyrintiliBilgi
    static let noResults = L10n.communitycopySonucBulunamadi
    static let pinned = L10n.communitycopySabit
    static let editorial = L10n.communitycopyRehber

    static func topicMeta(comments: Int, likes: Int) -> String { L10n.communitycopyYorumBegeni(String(describing: comments), String(describing: likes)) }

    static func ago(_ iso: String?) -> String {
        guard let iso, !iso.isEmpty else { return "" }
        let parser = ISO8601DateFormatter()
        parser.formatOptions = [.withInternetDateTime, .withFractionalSeconds]
        let date = parser.date(from: iso) ?? ISO8601DateFormatter().date(from: iso)
        guard let date else { return String(iso.prefix(10)) }
        let minutes = Int(Date().timeIntervalSince(date) / 60)
        if minutes < 1 { return L10n.communitySimdi }
        if minutes < 60 { return L10n.communitycopyDk(String(describing: minutes)) }
        if Calendar.current.isDate(date, inSameDayAs: Date()) { return L10n.communitycopySa(String(describing: minutes / 60)) }
        if Calendar.current.isDateInYesterday(date) { return L10n.communityDun }
        let formatter = DateFormatter()
        formatter.locale = Locale(identifier: "tr_TR")
        formatter.setLocalizedDateFormatFromTemplate(Calendar.current.component(.year, from: date) == Calendar.current.component(.year, from: Date()) ? "d MMM" : "d MMM y")
        return formatter.string(from: date)
    }

    static func comments(_ count: Int) -> String { L10n.communitycopyYorumlar(String(describing: count)) }
    static func replying(to name: String) -> String { L10n.communitycopyKisisineYanitVeriyorsun(String(describing: name)) }
    static func moreReplies(_ count: Int) -> String { L10n.communitycopyDigerYanitlariGoster(String(describing: count)) }
    static let reasons = ["spam", "personal", "insult", "health", "other"]

    static func reasonLabel(_ code: String) -> String {
        switch code {
        case "spam": L10n.communitycopySpam
        case "personal": L10n.communitycopyKisiselBilgi
        case "insult": L10n.communitycopyHakaret
        case "health": L10n.communitycopySaglikRiski
        default: L10n.communitycopyDiger
        }
    }

    static func titleError(_ value: String) -> String? {
        let title = value.trimmingCharacters(in: .whitespacesAndNewlines)
        if title.isEmpty { return L10n.communitycopyBaslikGerekli }
        if title.count > 120 { return L10n.communitycopyBaslikEnFazla120KarakterOlabilir }
        return nil
    }

    static func bodyError(_ value: String) -> String? {
        let body = value.trimmingCharacters(in: .whitespacesAndNewlines)
        if body.isEmpty { return L10n.communitycopyMetinBosBirakilamaz }
        if body.count > 4000 { return L10n.communitycopyMetinEnFazla4000KarakterOlabilir }
        return nil
    }

    static func nicknameError(_ value: String) -> String? {
        let nickname = value.trimmingCharacters(in: .whitespacesAndNewlines)
        let pattern = #"^\p{L}[\p{L}\p{N}]{2,23}$"#
        guard nickname.range(of: pattern, options: .regularExpression) != nil else {
            return L10n.communitycopyRumuz3Ile24KarakterOlmaliVeHarf
        }
        return nil
    }

    static func noteError(_ value: String) -> String? {
        if value.trimmingCharacters(in: .whitespacesAndNewlines).count > 280 {
            return L10n.communitycopyNotEnFazla280KarakterOlabilir
        }
        return nil
    }

    static func emptyTitle(_ tab: CommunityTab, filtered: Bool, searching: Bool = false) -> String {
        if searching { return L10n.communitycopyBuAramadaKonuBulunamadi }
        if filtered { return L10n.communitycopyBuKategorideHenuzKonuYok }
        switch tab {
        case .following: return L10n.communitycopyHenuzTakipEttiginBirKonuYok
        case .popular: return L10n.communitycopySuAndaPopulerBirKonuBulunmuyor
        case .categories: return L10n.communitycopyHenuzKategoriBulunmuyor
        case .latest: return L10n.communitycopyHenuzBirKonuYok
        }
    }

    static func emptyHint(_ tab: CommunityTab) -> String? {
        switch tab {
        case .latest: L10n.communitycopyIlkSohbetiSenBaslat
        case .following: L10n.communitycopyIlginiCekenKonulariTakipEderekSonGelismeleriBurada
        default: nil
        }
    }

    static func message(_ error: Error) -> String {
        guard let failure = error as? APIFailure else { return L10n.communitycopyBirSorunOlustu }
        if failure.status == nil { return L10n.appmodelBaglantiKurulamadi }
        return failure.message
    }
}
