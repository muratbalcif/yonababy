import SwiftUI

struct SpiritualJourneyView: View {
    @Bindable var spirit: SpiritualJourneyViewModel
    @Bindable var shell: AppModel

    var body: some View {
        ScrollView {
            VStack(alignment: .leading, spacing: 16) {
                Text("Manevi yolculuk")
                    .font(.title2.weight(.semibold))
                    .foregroundStyle(YonababyColor.ink)
                    .accessibilityAddTraits(.isHeader)
                if spirit.busy && spirit.page == nil {
                    ProgressView("Yükleniyor")
                        .frame(maxWidth: .infinity, alignment: .leading)
                }
                if let week = spirit.weekLine {
                    Text(week)
                        .font(.headline)
                        .foregroundStyle(YonababyColor.accent)
                }
                if spirit.page != nil {
                    ForEach(Array(spirit.stops.enumerated()), id: \.element.id) { index, stop in
                        stopCard(stop)
                        if AdsPolicy.nativeAfterCard(shown: index + 1, placement: "spiritual") {
                            NativeAdSlot(unitID: shell.ads.nativeUnitID, visible: shell.ads.nativeVisible, placement: "spiritual")
                        }
                    }
                }
                Button("Zikirmatik") { shell.dhikrOpen = true }
                    .font(.body.weight(.semibold))
                    .frame(maxWidth: .infinity, minHeight: 48, alignment: .leading)
                    .foregroundStyle(YonababyColor.accent)
                    .accessibilityHint("Sayacı aç")
                if spirit.page == nil, let notice = spirit.notice {
                    Text(notice)
                        .font(.body)
                        .foregroundStyle(YonababyColor.error)
                    SecondaryButton(title: "Yeniden dene", enabled: !spirit.busy) {
                        guard let userId = shell.session?.userId else { return }
                        Task { await spirit.retry(userId: userId) }
                    }
                }
            }
            .padding(20)
        }
        .background(YonababyColor.background)
        .task { await shell.loadSpirit() }
    }

    private func stopCard(_ stop: SpiritStop) -> some View {
        YonababyCard(fill: YonababyColor.lavender) {
            VStack(alignment: .leading, spacing: 8) {
                Text(stop.label)
                    .font(.system(size: 13, weight: .semibold))
                    .foregroundStyle(YonababyColor.spiritual)
                Text(stop.heading)
                    .font(.headline)
                    .foregroundStyle(YonababyColor.ink)
                if !stop.detail.isEmpty {
                    Text(stop.detail)
                        .font(.body)
                        .foregroundStyle(YonababyColor.muted)
                }
                if let arabic = stop.arabic {
                    Text(arabic)
                        .font(.body)
                        .foregroundStyle(YonababyColor.ink)
                        .frame(maxWidth: .infinity, alignment: .trailing)
                }
            }
            .accessibilityElement(children: .combine)
        }
    }
}
