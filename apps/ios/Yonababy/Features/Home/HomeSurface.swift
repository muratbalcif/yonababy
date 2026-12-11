import SwiftUI

extension View {
    func homeSurface(radius: CGFloat) -> some View {
        background(YonababyColor.white, in: RoundedRectangle(cornerRadius: radius))
            .shadow(color: YonababyColor.homePrimary.opacity(0.09), radius: 8, y: 3)
    }
}

/// Basınca hafif küçülür; azaltılmış harekette yalnız soluklaşır.
struct HomePressStyle: ButtonStyle {
    @Environment(\.accessibilityReduceMotion) private var reduceMotion

    func makeBody(configuration: Configuration) -> some View {
        configuration.label
            .contentShape(Rectangle())
            .scaleEffect(configuration.isPressed && !reduceMotion ? 0.97 : 1)
            .opacity(configuration.isPressed ? 0.9 : 1)
            .animation(reduceMotion ? nil : .easeOut(duration: 0.15), value: configuration.isPressed)
    }
}

struct HomeChevron: View {
    var body: some View {
        Image(systemName: "chevron.right")
            .font(.system(size: 14, weight: .semibold))
            .foregroundStyle(YonababyColor.homePrimary)
            .frame(width: 36, height: 36)
            .background(YonababyColor.homeSurfacePink, in: Circle())
            .accessibilityHidden(true)
    }
}

struct HomeSkeleton: View {
    @Environment(\.accessibilityReduceMotion) private var reduceMotion
    @State private var dim = false

    var body: some View {
        VStack(spacing: 20) {
            ForEach([260, 100, 140], id: \.self) { height in
                RoundedRectangle(cornerRadius: 26).fill(YonababyColor.homeSurfacePink).frame(height: CGFloat(height))
            }
        }
        .opacity(dim ? 0.5 : 1)
        .onAppear {
            guard !reduceMotion else { return }
            withAnimation(.easeInOut(duration: 0.8).repeatForever(autoreverses: true)) { dim = true }
        }
        .accessibilityElement()
        .accessibilityLabel(L10n.homeviewYukleniyor)
    }
}
