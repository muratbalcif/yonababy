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
                    .font(YonababyFont.sectionTitle)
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
                ForEach(Array(list.items.enumerated()), id: \.element.id) { index, entry in
                    Button { onOpen(entry) } label: {
                        JournalMemoryCard(
                            title: entry.displayTitle,
                            date: JournalCopy.dateLabel(entry.entryDate),
                            preview: entry.preview.nilIfEmpty ?? entry.body,
                            art: index % 3,
                            thumb: list.thumbs[entry.id]
                        )
                    }
                    .buttonStyle(.plain)
                    .accessibilityLabel(entry.displayTitle)
                }
                if list.hasMore {
                    SecondaryButton(title: L10n.guideviewDahaFazla, enabled: !list.busy) {
                        Task { await list.more() }
                    }
                }
                SecondaryButton(title: L10n.guideviewKapat, enabled: !list.busy, action: onClose)
            }
            .padding(20)
        }
        .background(YonababyColor.background)
        .task { await list.load() }
    }
}

struct JournalMemoryCard: View {
    var title: String
    var date: String
    var preview: String
    var art: Int
    var thumb: Data? = nil

    var body: some View {
        VStack(alignment: .leading, spacing: 10) {
            HStack {
                HStack(spacing: 6) {
                    Image("ic_date")
                        .resizable()
                        .scaledToFit()
                        .frame(width: 14, height: 14)
                    Text(date).font(YonababyFont.badge)
                }
                .foregroundStyle(YonababyColor.fuchsia)
                .padding(.horizontal, 10)
                .padding(.vertical, 5)
                .background(YonababyColor.fuchsiaWash)
                .clipShape(Capsule())
                Spacer()
                Image("ic_favorite")
                    .resizable()
                    .scaledToFit()
                    .frame(width: 20, height: 20)
                    .accessibilityHidden(true)
            }
            HStack(spacing: 8) {
                if let thumb, let image = UIImage(data: thumb) {
                    Image(uiImage: image)
                        .resizable()
                        .scaledToFill()
                        .frame(width: 24, height: 24)
                        .clipShape(RoundedRectangle(cornerRadius: 4))
                        .accessibilityHidden(true)
                }
                VStack(alignment: .leading, spacing: 4) {
                    Text(title)
                        .font(YonababyFont.cardTitle)
                        .foregroundStyle(YonababyColor.ink)
                        .lineLimit(2)
                    if !preview.isEmpty {
                        Text(preview)
                            .font(YonababyFont.bodySmall)
                            .foregroundStyle(YonababyColor.muted)
                            .lineLimit(2)
                    }
                }
                Spacer(minLength: 0)
                Image(JournalArt.name(art))
                    .resizable()
                    .scaledToFit()
                    .frame(width: 72, height: 72)
                    .accessibilityHidden(true)
                Image(systemName: "chevron.right")
                    .foregroundStyle(YonababyColor.muted)
            }
        }
        .padding(14)
        .frame(maxWidth: .infinity, alignment: .leading)
        .background(YonababyColor.white)
        .clipShape(RoundedRectangle(cornerRadius: 22))
        .overlay(RoundedRectangle(cornerRadius: 22).stroke(YonababyColor.border, lineWidth: 1))
        .accessibilityElement(children: .combine)
    }
}

enum JournalArt {
    static func name(_ index: Int) -> String {
        switch index % 3 {
        case 0: "journal_art_hearts"
        case 1: "journal_art_feet"
        default: "journal_art_letter"
        }
    }
}
