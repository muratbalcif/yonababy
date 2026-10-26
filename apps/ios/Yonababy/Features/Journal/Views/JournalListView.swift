import SwiftUI
import UIKit

struct JournalListView: View {
    @Bindable var list: JournalListViewModel
    var guest: Bool
    var onOpen: (JournalEntry) -> Void
    var onCreate: () -> Void
    var onClose: () -> Void

    var body: some View {
        ScrollView {
            VStack(alignment: .leading, spacing: 16) {
                Text(L10n.journallistviewAnneGunlugum)
                    .font(YonababyFont.heroTitle)
                    .foregroundStyle(YonababyColor.ink)
                    .accessibilityAddTraits(.isHeader)
                Text(L10n.journallistviewBuYolculugunGuzelAnlariBurada)
                    .font(YonababyFont.bodyLarge)
                    .foregroundStyle(YonababyColor.muted)
                PrimaryButton(title: L10n.journallistviewYeniAniEkle, enabled: !list.busy, action: onCreate)
                if guest {
                    Text(JournalCopy.guestNote)
                        .font(YonababyFont.bodyLarge)
                        .foregroundStyle(YonababyColor.muted)
                }
                if list.busy && list.items.isEmpty {
                    ProgressView(L10n.homeviewYukleniyor)
                }
                if list.items.isEmpty, let notice = list.notice {
                    Text(notice).font(YonababyFont.bodyLarge).foregroundStyle(YonababyColor.error)
                    SecondaryButton(title: L10n.journallistviewYenidenDene, enabled: !list.busy) {
                        Task { await list.load() }
                    }
                }
                if !list.busy, list.notice == nil, list.items.isEmpty {
                    Text(JournalCopy.emptyTitle).font(YonababyFont.cardTitle).foregroundStyle(YonababyColor.ink)
                    Text(JournalCopy.emptyNote).font(YonababyFont.bodyLarge).foregroundStyle(YonababyColor.muted)
                }
                if !list.items.isEmpty, let notice = list.notice {
                    Text(notice).font(YonababyFont.bodySmall).foregroundStyle(YonababyColor.error)
                    SecondaryButton(title: L10n.journallistviewYenidenDene, enabled: !list.busy) {
                        Task { await list.load() }
                    }
                }
                ForEach(list.items) { entry in
                    Button { onOpen(entry) } label: {
                        HStack(alignment: .top, spacing: 14) {
                            VStack(spacing: 8) {
                                Text(JournalCopy.dateLabel(entry.entryDate))
                                    .font(YonababyFont.badge)
                                    .foregroundStyle(YonababyColor.fuchsia)
                                    .multilineTextAlignment(.center)
                                Circle().fill(YonababyColor.fuchsia).frame(width: 7, height: 7)
                                Rectangle().fill(YonababyColor.border).frame(width: 1).frame(minHeight: 48)
                            }
                            .frame(width: 66)
                            JournalMemoryCard(
                                title: entry.displayTitle,
                                date: JournalCopy.weekLine(week: entry.pregnancyWeek, day: entry.pregnancyDay) ?? "",
                                preview: entry.preview.nilIfEmpty ?? entry.body,
                                art: 0,
                                thumb: list.thumbs[entry.id],
                                mood: JournalCopy.moodLabel(entry.mood),
                                type: entry.entryType
                            )
                        }
                    }
                    .buttonStyle(.plain)
                }
                if list.hasMore {
                    SecondaryButton(title: L10n.guideviewDahaFazla, enabled: !list.busy) {
                        Task { await list.more() }
                    }
                }
            }
            .padding(20)
        }
        .safeAreaInset(edge: .top, spacing: 0) {
            HStack {
                Button(action: onClose) {
                    Label(L10n.guideviewKapat, systemImage: "chevron.left")
                        .frame(minHeight: 44)
                }
                Spacer()
            }
            .tint(YonababyColor.fuchsia)
            .padding(.horizontal, 20)
            .background(YonababyColor.white)
        }
        .background(YonababyColor.white)
        .task { await list.load() }
    }
}

struct JournalMemoryCard: View {
    var title: String
    var date: String
    var preview: String
    // Retained for existing capture fixtures; cards no longer derive art from order.
    var art: Int
    var thumb: Data? = nil
    var mood: String? = nil
    var type = "note"

    var body: some View {
        VStack(alignment: .leading, spacing: 10) {
            if !date.isEmpty {
                Text(date).font(YonababyFont.badge).foregroundStyle(YonababyColor.muted)
            }
            HStack(alignment: .top, spacing: 12) {
                VStack(alignment: .leading, spacing: 8) {
                    Text(title).font(YonababyFont.cardTitle).foregroundStyle(YonababyColor.ink)
                    if !preview.isEmpty {
                        Text(preview).font(YonababyFont.bodyLarge)
                            .foregroundStyle(YonababyColor.muted).lineLimit(2)
                    }
                    if let mood {
                        Text(mood).font(YonababyFont.badge).foregroundStyle(YonababyColor.fuchsia)
                    }
                }
                Spacer(minLength: 0)
                if let thumb, let image = UIImage(data: thumb) {
                    Image(uiImage: image).resizable().scaledToFill()
                        .frame(width: 64, height: 72)
                        .clipShape(RoundedRectangle(cornerRadius: 10))
                        .accessibilityHidden(true)
                } else {
                    Image(systemName: type == "letter" ? "envelope" : type == "feeling" ? "heart.text.clipboard" : "pencil.line")
                        .foregroundStyle(YonababyColor.fuchsia).accessibilityHidden(true)
                }
            }
            Divider().padding(.top, 10)
        }
        .frame(maxWidth: .infinity, alignment: .leading)
        .accessibilityElement(children: .combine)
    }
}
