import SwiftUI

struct BabyMeasurement {
    var symbol: String
    var value: String
    var label: String
    /// Meyve benzetmesinin görseli; varsa `symbol` yerine çizilir.
    var asset: String? = nil
    var spoken: String? = nil
}

struct BabyDevelopmentHeroCard: View {
    var week: Int
    var measurements: [BabyMeasurement]
    var notes: [String]
    @Environment(\.accessibilityReduceMotion) private var reduceMotion
    @ScaledMetric(relativeTo: .caption) private var textScale: CGFloat = 1
    @State private var width: CGFloat = 0
    @State private var open = false

    var body: some View {
        VStack(spacing: 6) {
            ViewThatFits(in: .horizontal) {
                HStack(alignment: .firstTextBaseline) { title; Spacer(minLength: 8); stage }
                VStack(alignment: .leading, spacing: 4) { title; stage }.frame(maxWidth: .infinity, alignment: .leading)
            }
            ZStack {
                BabyArt(week: week)
                    .id(week)
                    .transition(.opacity)
            }
            .frame(maxWidth: .infinity)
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

    private var stage: some View {
        Text(L10n.homeviewTrimester(String(WeekTopic.trimester(week))))
            .font(YonababyFont.homeLabel)
            .foregroundStyle(YonababyColor.homePrimaryDark)
            .padding(.horizontal, 10)
            .padding(.vertical, 4)
            .background(YonababyColor.white.opacity(0.78), in: Capsule())
            .fixedSize()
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
        // Tek ölçü (ör. yalnız meyve) varsa kutu yatay durur; tüm genişliği boşa kaplamaz.
        let layout = measurements.count == 1 ? AnyLayout(HStackLayout(spacing: 10)) : AnyLayout(VStackLayout(spacing: 2))
        return layout {
            Group {
                if let asset = item.asset {
                    Image(asset).resizable().scaledToFit()
                } else {
                    Image(systemName: item.symbol).font(.system(size: 18)).foregroundStyle(YonababyColor.homePrimary)
                }
            }
            .frame(width: measurements.count == 1 ? 34 : 22, height: measurements.count == 1 ? 34 : 22)
            .accessibilityHidden(true)
            VStack(alignment: measurements.count == 1 ? .leading : .center, spacing: 2) {
                Text(item.value).font(YonababyFont.homeSection).foregroundStyle(YonababyColor.homeText)
                Text(item.label).font(YonababyFont.homeLabel).foregroundStyle(YonababyColor.homeTextSecondary)
            }
        }
        .multilineTextAlignment(.center)
        .padding(.horizontal, 6)
        .padding(.vertical, 6)
        .frame(maxWidth: .infinity, maxHeight: .infinity)
        .background(YonababyColor.white.opacity(0.78), in: RoundedRectangle(cornerRadius: 16))
        .accessibilityElement(children: .ignore)
        .accessibilityLabel(item.spoken ?? "\(item.label) \(item.value)")
        .accessibilityIdentifier(item.asset == nil ? "" : "pregnancy.fruit")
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
                .frame(maxWidth: 200)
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
