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
        title: "Hafta hafta bebeğinin gelişimini takip et",
        body: "Bebeğinin büyüme sürecini anlaşılır ve güvenilir bilgilerle keşfet.",
        note: ""
    ),
    OnboardingSlide(
        art: "onboarding_spirit",
        title: "Manevi yolculuğuna eşlik eden içerikler",
        body: "İsteğe bağlı manevi içerik, bu yolculukta yanında durabilir.",
        note: ""
    ),
    OnboardingSlide(
        art: "onboarding_journal",
        title: "Güzel anlarını biriktir",
        body: "Anı defterinde bu yolculuğun senin için değerli anlarını saklayabilirsin.",
        note: ""
    ),
    OnboardingSlide(
        art: "onboarding_family",
        title: "Bu yolculuk birlikte daha güzel 💕",
        body: "Bebeğinizin gelişimini, özel anlarınızı ve gebelik yolculuğunuzu eşinizle birlikte takip edebilirsiniz.",
        note: "Dilediğiniz zaman Profil > Eşimi Davet Et bölümünden eşinizi davet ederek bu özel yolculuğu birlikte yaşayabilirsiniz."
    ),
]
