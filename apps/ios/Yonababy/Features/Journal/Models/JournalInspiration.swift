import Foundation

enum JournalInspirationCategory: String, CaseIterable, Identifiable {
    case letter, feelings, photo
    var id: String { rawValue }

    var title: String {
        switch self {
        case .letter: return L10n.journalinspirationBebegimeNot
        case .feelings: return L10n.journalinspirationBugunkuDuygularim
        case .photo: return L10n.journalinspirationFotografinHikayesi
        }
    }
}

enum JournalInspiration {
    static func suggestion(_ category: JournalInspirationCategory, index: Int) -> String {
        let starters = suggestions(category)
        return starters[max(0, index) % starters.count]
    }

    // Keep every character in the draft. The API counts UTF-16 code units.
    static func append(to body: String, suggestion: String) -> String? {
        guard !suggestion.trimmingCharacters(in: .whitespacesAndNewlines).isEmpty else { return nil }
        let combined = body.isEmpty ? suggestion : body + "\n\n" + suggestion
        return combined.utf16.count <= 4000 ? combined : nil
    }

    private static func suggestions(_ category: JournalInspirationCategory) -> [String] {
        switch category {
        case .letter: return [
            L10n.journalinspirationBugunSanaAnlatmakIstedigim,
            L10n.journalinspirationSeniDusununceAklimaGelenIlkSey,
            L10n.journalinspirationBirGunBuSatirlariOkudugundaBilmeniIstedigim,
            L10n.journalinspirationSeninlePaylasmayiHayalEttigimKucukBirAn,
            L10n.journalinspirationSanaKendimleIlgiliAnlatmakIstedigim,
            L10n.journalinspirationBirlikteKesfetmekIstedigimYer,
            L10n.journalinspirationSanaSoylemekIstedigimBirkacKelime,
            L10n.journalinspirationBugundenGelecegeSanaBirakmakIstedigimNot,
            L10n.journalinspirationSanaTanitmakIstedigimBirInsan,
            L10n.journalinspirationBirGunBirlikteDinlemekIstedigimSarki,
            L10n.journalinspirationSanaAktarmakIstedigimBirAileHikayesi,
            L10n.journalinspirationSeninIcinSaklamakIstedigimKucukBirHatira,
            L10n.journalinspirationSanaAnlatmakIstedigimBirCocuklukAnim,
            L10n.journalinspirationSeniBeklerkenKendimleIlgiliFarkEttigim,
            L10n.journalinspirationBuMektubaBugunEklemekIstedigimSonCumle,
        ]
        case .feelings: return [
            L10n.journalinspirationBugunKendimiHissediyorumBununHakkindaYazmakIstedigim,
            L10n.journalinspirationBugunAklimdaEnCokYerEdenDusunce,
            L10n.journalinspirationSuAndaIhtiyacDuydugumSey,
            L10n.journalinspirationBugunuTekKelimeyleAnlatacakOlsam,
            L10n.journalinspirationKendimeBugunSoylemekIstedigim,
            L10n.journalinspirationIcimdenGecenleriYargilamadanYazacakOlsam,
            L10n.journalinspirationBugunBanaIyiGelenYaDaGelmesiniIstedigim,
            L10n.journalinspirationBugununEnCokHatirlamakIstedigimAyrintisi,
            L10n.journalinspirationSuSiralarBeniDusundurenKonu,
            L10n.journalinspirationBugunKendimeAyirmakIstedigimKucukAlan,
            L10n.journalinspirationBirindenDuymayaIhtiyacDuydugumCumle,
            L10n.journalinspirationBugunIcimdeBirAradaDuranDuygular,
            L10n.journalinspirationKendimeKarsiDahaAnlayisliOlabilmekIcin,
            L10n.journalinspirationBugundenGeriyeBirDusunceBirakacakOlsam,
            L10n.journalinspirationSuAnAnlatmaktaZorlandigimAmaYazmakIstedigim,
        ]
        case .photo: return [
            L10n.journalinspirationBuFotografiAnilarimaEklemekIstememinNedeni,
            L10n.journalinspirationBuKareyeBaktigimdaAklimaGelen,
            L10n.journalinspirationFotograftaGorunmeyenAmaHatirlamakIstedigimAyrinti,
            L10n.journalinspirationBuFotografaBirBaslikKoyacakOlsam,
            L10n.journalinspirationBuKareninBendeUyandirdigiDuygu,
            L10n.journalinspirationYillarSonraBuFotografaBakincaHatirlamakIstedigim,
            L10n.journalinspirationBuFotografinHikayesineNeredenBaslasam,
            L10n.journalinspirationBuKareyleBirlikteSaklamakIstedigimBirkacKelime,
            L10n.journalinspirationBuGoruntununBenimIcinAnlami,
            L10n.journalinspirationBuFotograftaDikkatimiEnCokCekenAyrinti,
            L10n.journalinspirationBuKareyiBebegimeAnlatacakOlsam,
            L10n.journalinspirationBuFotografinYaninaNotDusmekIstedigim,
            L10n.journalinspirationBuAniHatirlatacakBirRenkSesYaDa,
            L10n.journalinspirationBuKareBanaDusunduruyor,
            L10n.journalinspirationBuFotografinHikayesiniKendiKelimelerimleAnlatirsam,
        ]
        }
    }
}
