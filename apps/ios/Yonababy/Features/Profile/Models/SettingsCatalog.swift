import Foundation

enum SettingsCatalog {
    static let menu = [
        L10n.settingscatalogHesapVeGuvenlik,
        L10n.yonababyappBildirimler,
        L10n.settingscatalogUygulamaTercihleri,
        L10n.settingscatalogGizlilik,
        L10n.settingscatalogYardimVeDestek,
        L10n.settingscatalogHakkinda,
    ]

    static let guestAccount = L10n.settingscatalogMisafirOturumuAcikEPostaParolaGoogleVeya
    static let missingEmail = L10n.settingscatalogEPostaKayitliDegil
    static let googleLinked = L10n.settingscatalogGoogleIleGirisBuHesaptaKayitliAyirmaIslemi
    static let noPassword = L10n.settingscatalogBuHesaptaParolaYok
    static let passwordUpdated = L10n.settingscatalogParolaGuncellendiBuCihazdakiOturumYenilendi
    static let googleLinkedNotice = L10n.settingscatalogGoogleHesabiBaglandi
    static let accountsNotMerged = L10n.settingscatalogHesaplarBirlestirilmedi
    static let preferenceIntro = L10n.settingscatalogUygulamaDiliTurkcedirAydinlikTemaKullanilirAyriDil
    static let privacyIntro = L10n.profilemodelsHesapSilmeBirTaleptirHesapBuEkrandanSilinmez
    static let privacyPolicy = L10n.settingscatalogGizlilikPolitikasi
    static let privacyPolicyURL = "https://yonababy.com/gizlilik-politikasi"
    static let adPrivacy = L10n.settingscatalogReklamGizlilikSecenekleri
    static let supportIntro = L10n.settingscatalogYonababyKullanimiVeGebelikYolculugunlaIlgiliSikSorulan
    static let aboutName = L10n.settingscatalogYonababy
    static let aboutDisclaimer = L10n.settingscatalogSaglikHizmetiVeyaDiniOtoriteDegildir
    static let noticeIntro = L10n.settingscatalogUygulamaIzniIleKayitliTercihAyridirSessizSaat
    static let noticeSafety = L10n.settingscatalogGuvenlikVeHesapBildirimleriAcikKalir
    static let dailyReadings = L10n.settingscatalogGunlukIcerikler
    static let saveNoticeTime = L10n.settingscatalogBildirimSaatiniKaydet
    static let categoryNote = L10n.settingscatalogKategorilerinHepsiKapaliOlsaDaGenelKarsilamaAna
    static let inbox = L10n.settingscatalogGelenBildirimler
    static let otherSessions = L10n.settingscatalogDigerCihazlardakiOturumlarKapanirBuCihazdakiOturumYenilenir
    static let resetReply = L10n.settingscatalogIstekKayitliAdresIcinAyniGenelYanitiVerir

    static let preferences = [
        ("growth", L10n.settingscatalogGelisim),
        ("spirit", L10n.settingscatalogManeviIcerik),
        ("care", L10n.inboxviewBakim),
        ("journal", L10n.settingscatalogAniDefteri),
    ]

    static let dailyCategories = [
        ("message", L10n.settingscatalogGununMesaji),
        ("growth", L10n.settingscatalogGebelikVeBebekGelisimi),
        ("advice", L10n.settingscatalogAnneAdayinaOneriler),
        ("care", L10n.settingscatalogBeslenmeVeSaglikliYasam),
        ("spirit", L10n.settingscatalogManeviIcerikler),
        ("motivation", L10n.settingscatalogGunlukMotivasyon),
        ("rest", L10n.settingscatalogKendineZaman),
        ("caution", L10n.settingscatalogDikkatEdilmesiGerekenler),
    ]

    static let noticeTypes = [
        ("push", L10n.yonababyappBildirimler),
        ("WEEKLY_PREGNANCY", L10n.settingscatalogHaftalikGebelik),
        ("SPIRITUAL", L10n.homeviewManeviYolculuk),
        ("CARE", L10n.inboxviewBakim),
        ("FORUM_REPLY", L10n.settingscatalogForumCevaplari),
        ("FORUM_MENTION", L10n.settingscatalogBahsetmeler),
        ("FORUM_FOLLOWING", L10n.settingscatalogTakipEdilenKonular),
        ("FORUM_LIKE", L10n.settingscatalogBegeniler),
        ("SUBSCRIPTION", L10n.inboxviewAbonelik),
        ("SYSTEM", L10n.inboxviewSistem),
        ("SPOUSE_INVITE_REMINDER", L10n.inboxviewEsHatirlatmasi),
    ]

    static let questions: [(String, String)] = [
        (L10n.settingscatalogGebelikHaftamNasilHesaplaniyor, L10n.settingscatalogGebelikHaftasiUygulamayaGirdiginGebelikTarihineGoreHesaplanir),
        (L10n.settingscatalogTahminiDogumTarihiNasilBelirleniyor, L10n.settingscatalogTahminiDogumTarihiGebelikBilgilerindekiTarihtenHesaplanirVe),
        (L10n.settingscatalogMisafirOlarakUygulamayiKullanabilirMiyim, L10n.settingscatalogEvetHesapOlusturmadanMisafirOlarakDevamEdebilirVe),
        (L10n.settingscatalogGebelikBilgilerimiDegistirebilirMiyim, L10n.settingscatalogEvetProfilEkranindakiGebelikBilgileriBolumundenMevcutGebelik),
        (L10n.settingscatalogIcerikTercihleriniDegistirebilirMiyim, L10n.settingscatalogEvetAyarlarUygulamaTercihleriBolumundenGelisimManeviIcerik),
        (L10n.settingscatalogManeviIcerikleriKapatabilirMiyim, L10n.settingscatalogEvetUygulamaTercihleriBolumundekiManeviIcerikSeceneginiKapatarak),
        (L10n.settingscatalogEsimiNasilDavetEderim, L10n.settingscatalogProfilEkranindakiEsiniDavetEtAlanindanEsPaylasimi),
        (L10n.settingscatalogHesabimiNasilSilebilirim, L10n.settingscatalogAyarlarHesapVeGuvenlikBolumundekiHesapSilmeTalebi),
        (L10n.settingscatalogBildirimleriKapatabilirMiyim, L10n.settingscatalogEvetAyarlarBildirimlerBolumundenGunlukIcerikBildiriminiKapatabilir),
        (L10n.settingscatalogYonababyTibbiDanismanlikVerirMi, L10n.settingscatalogHayirYonababyBirSaglikHizmetiVeyaDiniOtorite),
    ]

    static func verification(_ verified: Bool?) -> String? {
        switch verified {
        case true: L10n.settingscatalogEPostaDogrulandi
        case false: L10n.settingscatalogEPostaDogrulamaAdimiBuSurumdeYokAdres
        case nil: nil
        }
    }

    static func versionLine(_ version: String) -> String {
        let trimmed = version.trimmingCharacters(in: .whitespacesAndNewlines)
        return L10n.settingscatalogSurum(String(describing: trimmed.isEmpty ? "—" : trimmed))
    }

    static func inboxTitle(unread: Int) -> String {
        unread > 0 ? L10n.settingscatalogFormattedValue(String(describing: inbox), String(describing: unread)) : inbox
    }

    static func passwordChangeError(current: String, next: String, again: String) -> String? {
        if current.isEmpty { return L10n.settingscatalogMevcutParolayiYaz }
        let strong = (12...128).contains(next.count) && next.contains(where: \.isLetter) && next.contains(where: \.isNumber)
        if !strong { return L10n.settingscatalogParolaEnAz12KarakterOlmaliVeHarf }
        if next != again { return L10n.settingscatalogYeniParolalarAyniDegil }
        if next == current { return L10n.settingscatalogYeniParolaMevcutParoladanFarkliOlmali }
        return nil
    }

    static func httpsPolicyURL(_ raw: String) -> URL? {
        let value = raw.trimmingCharacters(in: .whitespacesAndNewlines)
        guard value.hasPrefix("https://"), let url = URL(string: value) else { return nil }
        return url
    }
}
