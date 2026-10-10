import SwiftUI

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
                        .font(.system(size: 28, weight: .semibold))
                        .foregroundStyle(YonababyColor.ink)
                        .accessibilityAddTraits(.isHeader)
                    Text(JournalCopy.dateLabel(entry.entryDate))
                        .font(.system(size: 14))
                        .foregroundStyle(YonababyColor.muted)
                    if let week = JournalCopy.weekLine(week: entry.pregnancyWeek, day: entry.pregnancyDay) {
                        Text(week).font(.body).foregroundStyle(YonababyColor.muted)
                    }
                    Text(JournalCopy.badge(type: entry.entryType, mood: entry.mood))
                        .font(.system(size: 18, weight: .semibold))
                        .foregroundStyle(YonababyColor.ink)
                    if !entry.body.isEmpty {
                        Text(entry.body)
                            .font(.system(size: 16))
                            .lineSpacing(8)
                            .foregroundStyle(YonababyColor.ink)
                    }
                    Text("Bu kayıt tıbbi takip değildir.")
                        .font(.system(size: 13))
                        .foregroundStyle(YonababyColor.muted)
                    if let notice = detail.notice {
                        Text(notice).font(.body).foregroundStyle(YonababyColor.error)
                    }
                    if detail.busy {
                        ProgressView("Kaydediliyor")
                    }
                    PrimaryButton(title: "Düzenle", enabled: !detail.busy, action: onEdit)
                    SecondaryButton(title: "Sil", enabled: !detail.busy) { detail.askDelete() }
                    QuietLink(title: "İçeriklere dön", action: onBack)
                }
                .padding(20)
            }
        }
        .background(YonababyColor.background)
    }
}
