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
                    VStack(alignment: .leading, spacing: 8) {
                        Text(JournalCopy.metaLine(entry))
                            .font(YonababyFont.homeLabel)
                            .foregroundStyle(YonababyColor.homePrimary)
                        Text(entry.entryType == "letter" ? JournalCopy.letterHeading(babyName) : entry.displayTitle)
                            .font(YonababyFont.heroTitle)
                            .foregroundStyle(YonababyColor.homeText)
                            .accessibilityAddTraits(.isHeader)
                        JournalTag(text: JournalCopy.badge(type: entry.entryType, mood: entry.mood))
                    }
                    ForEach(Array(detail.images.enumerated()), id: \.offset) { _, data in
                        if let image = UIImage(data: data) {
                            Image(uiImage: image)
                                .resizable()
                                .scaledToFit()
                                .frame(maxWidth: .infinity)
                                .clipShape(RoundedRectangle(cornerRadius: 20))
                                .accessibilityLabel(L10n.journaldetailviewAniFotografi)
                        }
                    }
                    if !entry.body.isEmpty {
                        Text(entry.body)
                            .font(YonababyFont.bodyLarge)
                            .lineSpacing(8)
                            .foregroundStyle(YonababyColor.homeText)
                            .journalCard()
                    }
                    if let notice = detail.notice {
                        Text(notice).font(YonababyFont.bodyLarge).foregroundStyle(YonababyColor.error)
                    }
                    if detail.busy {
                        ProgressView(L10n.journaldetailviewKaydediliyor)
                    }
                    PrimaryButton(title: L10n.babyworldviewDuzenle, enabled: !detail.busy, action: onEdit)
                    Button(L10n.journalflowviewSil, role: .destructive) { detail.askDelete() }
                        .font(YonababyFont.button)
                        .foregroundStyle(YonababyColor.error)
                        .frame(maxWidth: .infinity, minHeight: 44)
                        .disabled(detail.busy)
                    Text(L10n.journaldetailviewBuKayitTibbiTakipDegildir)
                        .font(YonababyFont.bodySmall)
                        .foregroundStyle(YonababyColor.homeTextSecondary)
                }
                .padding(16)
            }
        }
        .safeAreaInset(edge: .top, spacing: 0) {
            JournalCircleButton(icon: "chevron.left", label: L10n.hospitalbaglibraryviewGeri, action: onBack)
                .frame(maxWidth: .infinity, alignment: .leading)
                .padding(.horizontal, 16)
                .background(YonababyColor.homeSurfacePink)
        }
        .background(JournalBackdrop())
        .task(id: detail.entry?.id) { await detail.loadImages() }
    }
}
