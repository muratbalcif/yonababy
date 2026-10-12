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
        art: "onboarding_couple",
        title: "Bu yolculuk birlikte daha güzel 💕",
        body: "Bebeğinizin gelişimini, özel anlarınızı ve gebelik yolculuğunuzu eşinizle birlikte takip edebilirsiniz.",
        note: "Yonababy ile bu güzel yolculuğu eşinizle paylaşabilirsiniz."
    ),
]

struct CoupleIntroArt: View {
    var body: some View {
        ZStack {
            RoundedRectangle(cornerRadius: 28)
                .fill(YonababyColor.discovery)
            HStack(spacing: -12) {
                Circle()
                    .fill(YonababyColor.fuchsiaWash)
                    .frame(width: 88, height: 88)
                    .overlay(Circle().stroke(YonababyColor.fuchsia, lineWidth: 3))
                Circle()
                    .fill(YonababyColor.white)
                    .frame(width: 88, height: 88)
                    .overlay(Circle().stroke(YonababyColor.fuchsia, lineWidth: 3))
            }
            Image(systemName: "heart.fill")
                .font(.title2)
                .foregroundStyle(YonababyColor.fuchsia)
                .offset(y: 58)
                .accessibilityHidden(true)
        }
        .frame(maxWidth: .infinity)
        .frame(height: 220)
        .accessibilityElement(children: .ignore)
        .accessibilityLabel("Anne ve eşi")
    }
}
