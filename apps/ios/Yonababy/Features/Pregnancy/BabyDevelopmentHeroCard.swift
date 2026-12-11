import SwiftUI

struct BabyMeasurement {
    var symbol: String
    var value: String
    var label: String
}

struct BabyDevelopmentHeroCard: View {
    var week: Int
    var isCurrent: Bool
    var measurements: [BabyMeasurement]
    var notes: [String]
    @Environment(\.accessibilityReduceMotion) private var reduceMotion
    @ScaledMetric(relativeTo: .caption) private var textScale: CGFloat = 1
    @State private var width: CGFloat = 0
    @State private var open = false

    var body: some View {
        VStack(spacing: 6) {
            ViewThatFits(in: .horizontal) {
                HStack(alignment: .top) { title; Spacer(minLength: 8); VStack(alignment: .trailing, spacing: 4) { badges } }
                VStack(alignment: .leading, spacing: 4) { title; badges }.frame(maxWidth: .infinity, alignment: .leading)
            }
            ZStack {
                BabyArt(week: week)
                    .id(week)
                    .transition(.opacity)
            }
            .frame(maxWidth: .infinity)
            .overlay(alignment: .topLeading) { sparkle(18, 14) }
            .overlay(alignment: .bottomLeading) { sparkle(30, -24) }
            .overlay(alignment: .topTrailing) { sparkle(-18, 26) }
            .overlay(alignment: .bottomTrailing) { sparkle(-28, -16) }
            .animation(reduceMotion ? nil : .easeInOut(duration: 0.25), value: week)
            row
            estimate
        }
        .padding([.top, .horizontal], 16)
        .padding(.bottom, 4)
        .background(LinearGradient(colors: YonababyColor.babyHeroGradient, startPoint: .top, endPoint: .bottom), in: RoundedRectangle(cornerRadius: 28))
        .shadow(color: YonababyColor.homePrimary.opacity(0.12), radius: 10, y: 4)
    }

    private var title: some View {
        Text(L10n.babyviewHaftab922ed(String(week)))
            .font(YonababyFont.babyWeek)
            .foregroundStyle(YonababyColor.homePrimaryDark)
            .fixedSize()
            .accessibilityAddTraits(.isHeader)
    }

    @ViewBuilder
    private var badges: some View {
        Text(L10n.homeviewTrimester(String(WeekTopic.trimester(week))))
            .font(YonababyFont.homeLabel)
            .foregroundStyle(YonababyColor.homePrimaryDark)
            .padding(.horizontal, 12)
            .padding(.vertical, 6)
            .background(YonababyColor.white.opacity(0.75), in: Capsule())
            .fixedSize()
        if isCurrent {
            HStack(spacing: 4) {
                Image(systemName: "heart.fill").font(.system(size: 11)).foregroundStyle(YonababyColor.homePrimary)
                Text(L10n.babySuAnkiHaftan).font(YonababyFont.homeLabel).foregroundStyle(YonababyColor.homePrimaryDark)
            }
            .fixedSize()
        }
    }

    private func sparkle(_ x: CGFloat, _ y: CGFloat) -> some View {
        Image(systemName: "sparkle").font(.system(size: 14)).foregroundStyle(YonababyColor.white).offset(x: x, y: y).accessibilityHidden(true)
    }

    private var row: some View {
        let columns = HomeCopy.actionColumns(width: width == 0 ? 300 : width, textScale: textScale, count: measurements.count)
        return Grid(horizontalSpacing: 8, verticalSpacing: 8) {
            ForEach(Array(stride(from: 0, to: measurements.count, by: columns)), id: \.self) { start in
                GridRow {
                    ForEach(start..<min(start + columns, measurements.count), id: \.self) { tile(measurements[$0]) }
                }
            }
        }
        .frame(maxWidth: .infinity)
        .onGeometryChange(for: CGFloat.self) { $0.size.width } action: { width = $0 }
    }

    private func tile(_ item: BabyMeasurement) -> some View {
        VStack(spacing: 2) {
            Image(systemName: item.symbol).font(.system(size: 16)).foregroundStyle(YonababyColor.homePrimary).accessibilityHidden(true)
            Text(item.value).font(YonababyFont.homeSection).foregroundStyle(YonababyColor.homeText)
            Text(item.label).font(YonababyFont.homeLabel).foregroundStyle(YonababyColor.homeTextSecondary)
        }
        .multilineTextAlignment(.center)
        .padding(.horizontal, 6)
        .padding(.vertical, 8)
        .frame(maxWidth: .infinity, maxHeight: .infinity)
        .background(YonababyColor.white.opacity(0.78), in: RoundedRectangle(cornerRadius: 16))
        .accessibilityElement(children: .combine)
    }

    private var estimate: some View {
        VStack(alignment: .leading, spacing: 4) {
            Button {
                withAnimation(reduceMotion ? nil : .easeInOut(duration: 0.2)) { open.toggle() }
            } label: {
                HStack(spacing: 6) {
                    Image(systemName: "info.circle").font(.system(size: 13))
                    Text(L10n.babyTahminiOlculer).font(YonababyFont.homeLabel)
                }
                .frame(maxWidth: .infinity, minHeight: 48)
                .contentShape(Rectangle())
            }
            .buttonStyle(.plain)
            if open {
                Text(notes.joined(separator: "\n"))
                    .font(YonababyFont.homeLabel)
                    .fixedSize(horizontal: false, vertical: true)
                    .padding(.bottom, 12)
            }
        }
        .foregroundStyle(YonababyColor.homePrimaryDark)
    }
}

/// Kenarları ışık halesiyle eriyen çizim; kart zemininden ayrı bir kutu gibi durmaz.
private struct BabyArt: View {
    var week: Int

    var body: some View {
        if let art = YonababyArt.image("week_baby_\(week)") {
            Color(red: 0.72, green: 0.36, blue: 0.58)
                .overlay { Image(uiImage: art).resizable().scaledToFill().blendMode(.screen) }
                .compositingGroup()
                .aspectRatio(4 / 3, contentMode: .fit)
                .frame(maxWidth: 293)
                .clipped()
                .mask {
                    EllipticalGradient(stops: [.init(color: .black, location: 0.6), .init(color: .clear, location: 1)], center: .center, startRadiusFraction: 0, endRadiusFraction: 0.5)
                        .scaleEffect(x: 1, y: 1.2)
                }
                .mask(LinearGradient(stops: [.init(color: .clear, location: 0), .init(color: .black, location: 0.08), .init(color: .black, location: 0.88), .init(color: .clear, location: 1)], startPoint: .top, endPoint: .bottom))
                .accessibilityElement()
                .accessibilityLabel(L10n.homeviewHaftaGelisimCizimi(String(week)))
                .accessibilityAddTraits(.isImage)
        } else {
            Text(L10n.babyviewBuHaftaIcinGelisimCizimiYok)
                .font(YonababyFont.body)
                .foregroundStyle(YonababyColor.homePrimaryDark)
                .multilineTextAlignment(.center)
                .padding(24)
        }
    }
}

struct BabySizeComparisonCard: View {
    let fruit: WeekFruit

    var body: some View {
        HStack(spacing: 12) {
            Image(fruit.assetName).resizable().scaledToFit().frame(width: 64, height: 64).accessibilityHidden(true)
            VStack(alignment: .leading, spacing: 0) {
                Text(L10n.babyBuyukluk).font(YonababyFont.homeLabel).foregroundStyle(YonababyColor.homeTextSecondary)
                Text(L10n.babyKadar(fruit.name.lowercased(with: Locale(identifier: "tr"))))
                    .font(YonababyFont.homeSection)
                    .foregroundStyle(YonababyColor.homeText)
                Text(L10n.weekfruitcardBebeginBuHaftaYaklasikBuBuyuklukte)
                    .font(YonababyFont.bodySmall)
                    .foregroundStyle(YonababyColor.homeTextSecondary)
            }
            .fixedSize(horizontal: false, vertical: true)
            .frame(maxWidth: .infinity, alignment: .leading)
            Image(systemName: "ruler").font(.system(size: 18)).foregroundStyle(YonababyColor.homeOrange).accessibilityHidden(true)
        }
        .padding(.horizontal, 16)
        .padding(.vertical, 10)
        .background(YonababyColor.homePeach, in: RoundedRectangle(cornerRadius: 20))
        .accessibilityElement(children: .combine)
        .accessibilityIdentifier("pregnancy.fruit")
    }
}
