import SwiftUI
import UIKit

struct JournalDetailView: View {
    @Bindable var detail: JournalDetailViewModel
    var babyName: String?
    var onEdit: () -> Void
    var onBack: () -> Void

    var body: some View {
        ScrollView {
            if let entry = detail.entry {
                VStack(alignment: .leading, spacing: 16) {
                    Text(entry.entryType == "letter" ? JournalCopy.letterHeading(babyName) : entry.displayTitle)
                        .font(YonababyFont.heroTitle)
                        .foregroundStyle(YonababyColor.ink)
                        .accessibilityAddTraits(.isHeader)
                    Text(JournalCopy.dateLabel(entry.entryDate))
                        .font(YonababyFont.bodySmall)
                        .foregroundStyle(YonababyColor.muted)
                    if let week = JournalCopy.weekLine(week: entry.pregnancyWeek, day: entry.pregnancyDay) {
                        Text(week).font(YonababyFont.bodyLarge).foregroundStyle(YonababyColor.muted)
                    }
                    ForEach(Array(detail.images.enumerated()), id: \.offset) { _, data in
                        if let image = UIImage(data: data) {
                            Image(uiImage: image)
                                .resizable()
                                .scaledToFit()
                                .frame(maxWidth: .infinity)
                                .clipShape(RoundedRectangle(cornerRadius: 16))
                                .accessibilityLabel(L10n.journaldetailviewAniFotografi)
                        }
                    }
                    Text(JournalCopy.badge(type: entry.entryType, mood: entry.mood))
                        .font(YonababyFont.sectionTitle)
                        .foregroundStyle(YonababyColor.ink)
                    if !entry.body.isEmpty {
                        Text(entry.body)
                            .font(YonababyFont.bodyLarge)
                            .lineSpacing(8)
                            .foregroundStyle(YonababyColor.ink)
                    }
                    Text(L10n.journaldetailviewBuKayitTibbiTakipDegildir)
                        .font(YonababyFont.bodySmall)
                        .foregroundStyle(YonababyColor.muted)
                    if let notice = detail.notice {
                        Text(notice).font(YonababyFont.bodyLarge).foregroundStyle(YonababyColor.error)
                    }
                    if detail.busy {
                        ProgressView(L10n.journaldetailviewKaydediliyor)
                    }
                    PrimaryButton(title: L10n.babyworldviewDuzenle, enabled: !detail.busy, action: onEdit)
                    SecondaryButton(title: L10n.journalflowviewSil, enabled: !detail.busy) { detail.askDelete() }
                    QuietLink(title: L10n.journaldetailviewIceriklereDon, action: onBack)
                }
                .padding(20)
            }
        }
        .background(YonababyColor.background)
        .task(id: detail.entry?.id) { await detail.loadImages() }
    }
}
