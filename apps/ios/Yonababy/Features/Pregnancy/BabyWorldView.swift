import SwiftUI

struct BabyWorldCard: View {
    var babyName: String?
    @Bindable var memories: JournalListViewModel
    var onChooseName: () -> Void
    var onAddMemory: () -> Void
    var onOpenMemory: (JournalEntry) -> Void
    var onOpenMemories: () -> Void
    var onRetryMemories: () -> Void

    var body: some View {
        VStack(alignment: .leading, spacing: 12) {
            Text(L10n.babyworldviewBebegiminDunyasi)
                .font(YonababyFont.button)
                .foregroundStyle(YonababyColor.watchInk)
                .lineLimit(2)
            nameCard
            memoryCard
        }
    }

    private var nameCard: some View {
        let name = babyName?.trimmingCharacters(in: .whitespacesAndNewlines) ?? ""
        return VStack(alignment: .leading, spacing: 6) {
            Text(L10n.babyworldviewBebegiminIsmi)
                .font(YonababyFont.bodySmall)
                .foregroundStyle(YonababyColor.watchMuted)
                .lineLimit(1)
            if name.isEmpty {
                Text(L10n.babyworldviewHenuzBelirlenmedi)
                    .font(YonababyFont.button)
                    .foregroundStyle(YonababyColor.watchInk)
                    .lineLimit(2)
                Button(L10n.babyworldviewBebegimeIsimSec, action: onChooseName)
                    .buttonStyle(.plain)
                    .font(YonababyFont.button)
                    .foregroundStyle(YonababyColor.fuchsia)
                    .frame(minHeight: 48, alignment: .leading)
            } else {
                HStack(spacing: 8) {
                    Text(name)
                        .font(YonababyFont.button)
                        .foregroundStyle(YonababyColor.watchInk)
                        .lineLimit(2)
                        .frame(maxWidth: .infinity, alignment: .leading)
                    Button(action: onChooseName) {
                        Image(systemName: "pencil")
                            .font(YonababyFont.body)
                            .foregroundStyle(YonababyColor.fuchsia)
                            .frame(width: 44, height: 44)
                    }
                    .buttonStyle(.plain)
                    .accessibilityLabel(L10n.babyworldviewDuzenle)
                }
            }
        }
        .padding(16)
        .frame(maxWidth: .infinity, alignment: .leading)
        .background(Color.white)
        .clipShape(RoundedRectangle(cornerRadius: 22))
        .overlay(RoundedRectangle(cornerRadius: 22).stroke(YonababyColor.border, lineWidth: 1))
        .shadow(color: Color.black.opacity(0.08), radius: 2, y: 1)
    }

    private var memoryCard: some View {
        let latest = memories.memoryItems.first
        return VStack(alignment: .leading, spacing: 8) {
            Text(L10n.babyworldviewBuHaftayiHatirla)
                .font(YonababyFont.button)
                .foregroundStyle(YonababyColor.watchInk)
                .lineLimit(2)
            if memories.memoryBusy && latest == nil {
                Text(L10n.babyviewGelisimNotuYukleniyor)
                    .font(YonababyFont.bodySmall)
                    .foregroundStyle(YonababyColor.watchMuted)
            } else if memories.memoryFailed && latest == nil {
                Text(L10n.homeviewSuAndaYuklenemiyor)
                    .font(YonababyFont.bodySmall)
                    .foregroundStyle(YonababyColor.watchMuted)
                    .lineLimit(3)
                Button(L10n.homeviewTekrarDene, action: onRetryMemories)
                    .buttonStyle(.plain)
                    .font(YonababyFont.button)
                    .foregroundStyle(YonababyColor.fuchsia)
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
                                .foregroundStyle(YonababyColor.watchInk)
                                .lineLimit(2)
                            Text(JournalCopy.dateLabel(latest.entryDate))
                                .font(YonababyFont.badge)
                                .foregroundStyle(YonababyColor.fuchsia)
                                .lineLimit(1)
                            let preview = latest.preview.nilIfEmpty ?? latest.body.nilIfEmpty
                            if let preview {
                                Text(preview)
                                    .font(YonababyFont.bodySmall)
                                    .foregroundStyle(YonababyColor.watchMuted)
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
                        .foregroundStyle(YonababyColor.fuchsia)
                        .frame(minHeight: 48, alignment: .leading)
                }
            } else {
                Text(L10n.babyworldviewBuHaftaYasadiginGuzelBirAniBebegineBirakmak)
                    .font(YonababyFont.bodySmall)
                    .foregroundStyle(YonababyColor.watchMuted)
                    .lineLimit(4)
                Button(L10n.babyworldviewAniEkle, action: onAddMemory)
                    .buttonStyle(.plain)
                    .font(YonababyFont.button)
                    .foregroundStyle(YonababyColor.fuchsia)
                    .frame(minHeight: 48, alignment: .leading)
            }
        }
        .padding(16)
        .frame(maxWidth: .infinity, alignment: .leading)
        .background(Color.white)
        .clipShape(RoundedRectangle(cornerRadius: 22))
        .overlay(RoundedRectangle(cornerRadius: 22).stroke(YonababyColor.border, lineWidth: 1))
        .shadow(color: Color.black.opacity(0.08), radius: 2, y: 1)
    }
}
