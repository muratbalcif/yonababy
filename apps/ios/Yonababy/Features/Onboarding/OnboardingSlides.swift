import SwiftUI

struct OnboardingSlide: Equatable {
    var art: String
    var title: String
    var body: String
    var note: String
}

let onboardingSlides: [OnboardingSlide] = [
    OnboardingSlide(
        art: "onboarding_growth",
        title: L10n.onboardingslidesHaftaHaftaBebegininGelisiminiTakipEt,
        body: L10n.onboardingslidesBebegininBuyumeSureciniAnlasilirVeGuvenilirBilgilerleKesfet,
        note: ""
    ),
    OnboardingSlide(
        art: "onboarding_spirit",
        title: L10n.onboardingslidesManeviYolculugunaEslikEdenIcerikler,
        body: L10n.onboardingslidesIstegeBagliManeviIcerikBuYolculuktaYanindaDurabilir,
        note: ""
    ),
    OnboardingSlide(
        art: "onboarding_journal",
        title: L10n.onboardingslidesGuzelAnlariniBiriktir,
        body: L10n.onboardingslidesAniDefterindeBuYolculugunSeninIcinDegerliAnlarini,
        note: ""
    ),
    OnboardingSlide(
        art: "onboarding_family",
        title: L10n.onboardingslidesBuYolculukBirlikteDahaGuzel,
        body: L10n.onboardingslidesBebeginizinGelisiminiOzelAnlariniziVeGebelikYolculugunuzuEsinizle,
        note: L10n.onboardingslidesDilediginizZamanProfilEsimiDavetEtBolumundenEsinizi
    ),
]
