import SwiftUI

struct WeekFruitCard: View {
    let fruit: WeekFruit

    var body: some View {
        HStack(alignment: .center, spacing: 16) {
            artwork
                .frame(width: 88, height: 88)
                .layoutPriority(1)

            caption
                .frame(maxWidth: .infinity, alignment: .leading)
                .layoutPriority(1)
        }
        .padding(20)
        .frame(maxWidth: .infinity, alignment: .leading)
        .background(YonababyColor.fuchsiaWash)
        .clipShape(RoundedRectangle(cornerRadius: 28))
        .accessibilityElement(children: .combine)
        .accessibilityIdentifier("pregnancy.fruit")
    }

    private var artwork: some View {
        Image(fruit.assetName)
            .resizable()
            .scaledToFit()
            .frame(width: 88, height: 88)
            .accessibilityHidden(true)
    }

    private var caption: some View {
        VStack(alignment: .leading, spacing: 4) {
            Text(L10n.weekfruitcardBuHaftaninBenzetmesi)
                .font(YonababyFont.bodySmall)
                .foregroundStyle(YonababyColor.fuchsia)
                .lineLimit(nil)

            Text(fruit.name)
                .font(YonababyFont.cardTitle)
                .foregroundStyle(YonababyColor.ink)
                .fixedSize(horizontal: false, vertical: true)

            Text(L10n.weekfruitcardBebeginBuHaftaYaklasikBuBuyuklukte)
                .font(YonababyFont.bodySmall)
                .foregroundStyle(YonababyColor.muted)
                .fixedSize(horizontal: false, vertical: true)
        }
        .frame(maxWidth: .infinity, alignment: .leading)
        .fixedSize(horizontal: false, vertical: true)
    }
}
