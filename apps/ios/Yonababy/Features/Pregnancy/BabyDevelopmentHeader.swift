import SwiftUI

struct BabyDevelopmentHeader: View {
    /// Paylaşılacak hafta yoksa `nil`.
    var shareText: String?

    var body: some View {
        HStack(spacing: 0) {
            Text(L10n.babyBaslik)
                .font(YonababyFont.homeBrand)
                .foregroundStyle(YonababyColor.homeText)
                .accessibilityAddTraits(.isHeader)
                .frame(maxWidth: .infinity, alignment: .leading)
            if let shareText {
                ShareLink(item: shareText) {
                    Image(systemName: "square.and.arrow.up")
                        .font(.system(size: 18))
                        .foregroundStyle(YonababyColor.homePrimary)
                        .frame(width: 48, height: 48)
                }
                .accessibilityLabel(L10n.guideviewPaylas)
            }
        }
        .frame(minHeight: 48)
    }
}

struct PregnancyWeekSelector: View {
    static let weeks = 0...41
    var selected: Int
    var current: Int?
    var onWeek: (Int) -> Void
    @Environment(\.accessibilityReduceMotion) private var reduceMotion

    var body: some View {
        ScrollViewReader { proxy in
            ScrollView(.horizontal, showsIndicators: false) {
                HStack(spacing: 8) {
                    ForEach(Self.weeks, id: \.self) { week in
                        Button { onWeek(week) } label: {
                            PregnancyWeekItem(week: week, selected: week == selected, current: current)
                        }
                        .buttonStyle(HomePressStyle())
                        .accessibilityLabel(label(week))
                        .accessibilityAddTraits(week == selected ? .isSelected : [])
                        .id(week)
                    }
                }
                .padding(.horizontal, 16)
                .animation(reduceMotion ? nil : .easeInOut(duration: 0.2), value: selected)
            }
            .padding(.horizontal, -16)
            .onAppear { proxy.scrollTo(selected, anchor: .center) }
            .onChange(of: selected) { _, week in
                withAnimation(reduceMotion ? nil : .easeInOut(duration: 0.25)) { proxy.scrollTo(week, anchor: .center) }
            }
        }
    }

    private func label(_ week: Int) -> String {
        var parts = [L10n.homeviewHaftad56d40(String(week))]
        if week == current { parts.append(L10n.babySuAnkiHaftan) }
        if let current, week < current { parts.append(L10n.babyTamamlandi) }
        return parts.joined(separator: ", ")
    }
}

private struct PregnancyWeekItem: View {
    var week: Int
    var selected: Bool
    var current: Int?

    var body: some View {
        VStack(spacing: 2) {
            Text(String(week)).font(YonababyFont.cardTitle).lineLimit(1)
            // Nokta gerçek haftayı gösterir; hangi haftaya bakılırsa bakılsın yerinde kalır.
            if week == current { Circle().frame(width: 5, height: 5) }
        }
        .foregroundStyle(selected ? YonababyColor.white : YonababyColor.homePrimaryDark)
        .padding(6)
        .frame(minWidth: 48, minHeight: 48)
        .background(selected ? YonababyColor.homePrimary : YonababyColor.white, in: RoundedRectangle(cornerRadius: 16))
    }
}
