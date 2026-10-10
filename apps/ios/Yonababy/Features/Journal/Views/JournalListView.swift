import SwiftUI

struct JournalListView: View {
    @Bindable var list: JournalListViewModel
    var guest: Bool
    var onOpen: (JournalEntry) -> Void
    var onCreate: () -> Void
    var onClose: () -> Void

    var body: some View {
        ScrollView {
            VStack(alignment: .leading, spacing: 16) {
                Text("Anne günlüğüm")
                    .font(.title2.weight(.semibold))
                    .foregroundStyle(YonababyColor.ink)
                    .accessibilityAddTraits(.isHeader)
                Text("Bu yolculuğun güzel anları burada.")
                    .font(.body)
                    .foregroundStyle(YonababyColor.muted)
                PrimaryButton(title: "Yeni anı ekle", enabled: !list.busy, action: onCreate)
                if guest {
                    Text(JournalCopy.guestNote)
                        .font(.body)
                        .foregroundStyle(YonababyColor.muted)
                }
                if list.busy && list.items.isEmpty {
                    ProgressView("Yükleniyor")
                }
                if list.items.isEmpty, let notice = list.notice {
                    Text(notice).font(.body).foregroundStyle(YonababyColor.error)
                    SecondaryButton(title: "Yeniden dene", enabled: !list.busy) {
                        Task { await list.load() }
                    }
                }
                if !list.busy, list.notice == nil, list.items.isEmpty {
                    Text(JournalCopy.emptyTitle).font(.headline).foregroundStyle(YonababyColor.ink)
                    Text(JournalCopy.emptyNote).font(.body).foregroundStyle(YonababyColor.muted)
                }
                ForEach(list.items) { entry in
                    Button { onOpen(entry) } label: {
                        YonababyCard {
                            VStack(alignment: .leading, spacing: 6) {
                                Text(JournalCopy.dateLabel(entry.entryDate))
                                    .font(.caption.weight(.semibold))
                                    .foregroundStyle(YonababyColor.accent)
                                Text(entry.displayTitle).font(.headline).foregroundStyle(YonababyColor.ink)
                                Text(entry.preview.nilIfEmpty ?? entry.body)
                                    .font(.body)
                                    .foregroundStyle(YonababyColor.muted)
                                    .lineLimit(3)
                            }
                            .accessibilityElement(children: .combine)
                        }
                    }
                    .buttonStyle(.plain)
                    .accessibilityLabel(entry.displayTitle)
                }
                if list.hasMore {
                    SecondaryButton(title: "Daha fazla", enabled: !list.busy) {
                        Task { await list.more() }
                    }
                }
                SecondaryButton(title: "Kapat", enabled: !list.busy, action: onClose)
            }
            .padding(20)
        }
        .background(YonababyColor.background)
        .task { await list.load() }
    }
}
