import SwiftUI

struct BabyWorldSection: View {
    var babyName: String?
    @Bindable var memories: JournalListViewModel
    var onChooseName: () -> Void
    var onOpenJournal: () -> Void
    var onAddMemory: () -> Void
    var onOpenMemory: (JournalEntry) -> Void
    var onOpenMemories: () -> Void
    var onRetryMemories: () -> Void

    var body: some View {
        VStack(alignment: .leading, spacing: 12) {
            Text(L10n.babyworldviewBebegiminDunyasi)
                .font(YonababyFont.homeSection)
                .foregroundStyle(YonababyColor.homeText)
                .accessibilityAddTraits(.isHeader)
            VStack(alignment: .leading, spacing: 0) {
                NameAndJournalRows(babyName: babyName, onNames: onChooseName, onJournal: onOpenJournal)
                RowDivider()
                memory
            }
            .homeSurface(radius: 18)
        }
    }

    private var memory: some View {
        let latest = memories.memoryItems.first
        if latest == nil && !memories.memoryBusy && !memories.memoryFailed {
            // Boş durumda diğer satırlarla aynı görünür.
            return AnyView(HomeRow(icon: Image(systemName: "camera"), tint: YonababyColor.homeSecondary,
                                   title: L10n.babyworldviewBuHaftayiHatirla, note: L10n.babyworldviewAniEkle, action: onAddMemory))
        }
        return AnyView(VStack(alignment: .leading, spacing: 4) {
            Text(L10n.babyworldviewBuHaftayiHatirla)
                .font(YonababyFont.button)
                .foregroundStyle(YonababyColor.homeText)
                .lineLimit(2)
            if memories.memoryBusy && latest == nil {
                Text(L10n.babyviewGelisimNotuYukleniyor)
                    .font(YonababyFont.bodySmall)
                    .foregroundStyle(YonababyColor.homeTextSecondary)
            } else if memories.memoryFailed && latest == nil {
                Text(L10n.homeviewSuAndaYuklenemiyor)
                    .font(YonababyFont.bodySmall)
                    .foregroundStyle(YonababyColor.homeTextSecondary)
                    .lineLimit(3)
                Button(L10n.homeviewTekrarDene, action: onRetryMemories)
                    .buttonStyle(.plain)
                    .font(YonababyFont.button)
                    .foregroundStyle(YonababyColor.homePrimary)
                    .frame(minHeight: 48, alignment: .leading)
            } else if let latest {
                Button {
                    onOpenMemory(latest)
                } label: {
                    HStack(spacing: 12) {
                        if let data = memories.thumbs[latest.id], let image = UIImage(data: data) {
                            Image(uiImage: image)
                                .resizable()
                                .scaledToFit()
                                .frame(width: 56, height: 56)
                                .clipShape(RoundedRectangle(cornerRadius: 12))
                                .accessibilityLabel(latest.displayTitle)
                        }
                        VStack(alignment: .leading, spacing: 4) {
                            Text(latest.displayTitle)
                                .font(YonababyFont.cardTitle)
                                .foregroundStyle(YonababyColor.homeText)
                                .lineLimit(2)
                            Text(JournalCopy.dateLabel(latest.entryDate))
                                .font(YonababyFont.badge)
                                .foregroundStyle(YonababyColor.homePrimary)
                                .lineLimit(1)
                            let preview = latest.preview.nilIfEmpty ?? latest.body.nilIfEmpty
                            if let preview {
                                Text(preview)
                                    .font(YonababyFont.bodySmall)
                                    .foregroundStyle(YonababyColor.homeTextSecondary)
                                    .lineLimit(2)
                            }
                        }
                        .frame(maxWidth: .infinity, alignment: .leading)
                    }
                }
                .buttonStyle(.plain)
                .accessibilityLabel(latest.displayTitle)
                if memories.memoryItems.count > 1 || memories.memoryHasMore {
                    Button(L10n.babyworldviewTumAnilariGor, action: onOpenMemories)
                        .buttonStyle(.plain)
                        .font(YonababyFont.button)
                        .foregroundStyle(YonababyColor.homePrimary)
                        .frame(minHeight: 48, alignment: .leading)
                }
            } else {
                Button(L10n.babyworldviewAniEkle, action: onAddMemory)
                    .buttonStyle(.plain)
                    .font(YonababyFont.button)
                    .foregroundStyle(YonababyColor.homePrimary)
                    .frame(minHeight: 48, alignment: .leading)
            }
        }
        .padding(.horizontal, 16)
        .padding(.vertical, 12)
        .frame(maxWidth: .infinity, alignment: .leading))
    }
}

/// Ana sayfa ve Bebeğim ekranı aynı iki satırı gösterir.
struct NameAndJournalRows: View {
    var babyName: String?
    var onNames: () -> Void
    var onJournal: () -> Void

    var body: some View {
        let name = babyName?.trimmingCharacters(in: .whitespacesAndNewlines).nilIfEmpty
        HomeRow(icon: Image(systemName: "book"), tint: YonababyColor.homeCalendar, wash: YonababyColor.homeSurfaceLavender,
                title: L10n.babyIsimRehberi, note: name.map { L10n.babySecilenIsim($0) } ?? L10n.babyIsimRehberiNot, action: onNames)
        RowDivider()
        HomeRow(icon: Image(systemName: "heart.text.square"), tint: YonababyColor.homeHealth,
                title: L10n.babyAniDefterim, note: L10n.babyAniDefterimNot, action: onJournal)
    }
}
