import SwiftUI

struct BabyDevelopmentHeader: View {
    var week: Int?
    var shareText: String
    var onWeek: (Int) -> Void

    var body: some View {
        HStack(spacing: 0) {
            VStack(alignment: .leading, spacing: 0) {
                Text(L10n.babyBaslik)
                    .font(YonababyFont.homeBrand)
                    .foregroundStyle(YonababyColor.homeText)
                    .accessibilityAddTraits(.isHeader)
                Text(L10n.babyAltBaslik)
                    .font(YonababyFont.bodySmall)
                    .foregroundStyle(YonababyColor.homeTextSecondary)
            }
            .frame(maxWidth: .infinity, alignment: .leading)
            if let week {
                Menu {
                    Picker(L10n.babyHaftaSec, selection: Binding(get: { week }, set: onWeek)) {
                        ForEach(PregnancyWeekSelector.weeks, id: \.self) { Text(L10n.babyviewHaftab922ed(String($0))).tag($0) }
                    }
                } label: { icon("calendar") }
                    .accessibilityLabel(L10n.babyHaftaSec)
                ShareLink(item: shareText) { icon("square.and.arrow.up") }
                    .accessibilityLabel(L10n.guideviewPaylas)
            }
        }
    }

    private func icon(_ name: String) -> some View {
        Image(systemName: name)
            .font(.system(size: 17))
            .foregroundStyle(YonababyColor.homePrimary)
            .frame(width: 40, height: 40)
            .background(YonababyColor.homeSurfaceLavender, in: RoundedRectangle(cornerRadius: 14))
            .frame(width: 48, height: 48)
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
        VStack(spacing: 0) {
            Text(String(week)).font(YonababyFont.cardTitle)
            Text(L10n.homeHaftaBirimi).font(YonababyFont.homeLabel)
            // Alt satır her haftada yer tutar; kutuların boyu değişmez.
            ZStack {
                Text(L10n.babySuAn).font(YonababyFont.homeLabel).padding(.horizontal, 6).hidden()
                if week == current {
                    Text(L10n.babySuAn)
                        .font(YonababyFont.homeLabel)
                        .foregroundStyle(selected ? YonababyColor.homePrimaryDark : YonababyColor.white)
                        .padding(.horizontal, 6)
                        .background(selected ? YonababyColor.white : YonababyColor.homeSecondary, in: Capsule())
                } else if let current, week < current {
                    Image(systemName: "checkmark").font(.system(size: 10, weight: .bold))
                }
            }
        }
        .lineLimit(1)
        .foregroundStyle(selected ? YonababyColor.white : YonababyColor.homePrimaryDark)
        .padding(6)
        .background {
            RoundedRectangle(cornerRadius: 16).fill(YonababyColor.homeSurfaceLavender)
            RoundedRectangle(cornerRadius: 16)
                .fill(LinearGradient(colors: [YonababyColor.homePrimaryDark, YonababyColor.homePrimary], startPoint: .top, endPoint: .bottom))
                .opacity(selected ? 1 : 0)
        }
    }
}
