import SwiftUI

struct WeekFruitCard: View {
    let fruit: WeekFruit

    var body: some View {
        VStack(alignment: .leading, spacing: 12) {
            ViewThatFits(in: .horizontal) {
                HStack(spacing: 16) { artwork; caption }
                VStack(alignment: .leading, spacing: 12) { artwork; caption }
            }
            Text("Çizim temsilidir ve gerçek boyutta değildir. Benzetme tıbbi ölçüm veya gelişim değerlendirmesi değildir.")
                .font(YonababyFont.bodySmall)
                .foregroundStyle(YonababyColor.muted)
        }
        .padding(16)
        .frame(maxWidth: .infinity, alignment: .leading)
        .background(YonababyColor.fuchsiaWash)
        .clipShape(RoundedRectangle(cornerRadius: 24))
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
            Text("Bu haftanın benzetmesi")
                .font(YonababyFont.bodySmall)
                .foregroundStyle(YonababyColor.muted)
            Text(fruit.name)
                .font(YonababyFont.cardTitle)
                .foregroundStyle(YonababyColor.ink)
            Text("Bebeğin bu hafta yaklaşık bu büyüklükte.")
                .font(YonababyFont.bodySmall)
                .foregroundStyle(YonababyColor.muted)
        }
        .fixedSize(horizontal: false, vertical: true)
    }
}
