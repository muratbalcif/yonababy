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
        let name = babyName?.trimmingCharacters(in: .whitespacesAndNewlines).nilIfEmpty
        VStack(alignment: .leading, spacing: 12) {
            Text(L10n.babyworldviewBebegiminDunyasi)
                .font(YonababyFont.homeSection)
                .foregroundStyle(YonababyColor.homeText)
                .accessibilityAddTraits(.isHeader)
            HStack(spacing: 12) {
                BabyWorldFeatureCard(
                    title: L10n.babyIsimRehberi, note: name.map { L10n.babySecilenIsim($0) } ?? L10n.babyIsimRehberiNot, symbol: "book",
                    tint: YonababyColor.homeCalendar, wash: [YonababyColor.homeSurfaceLavender, Color(red: 220 / 255, green: 200 / 255, blue: 242 / 255)], action: onChooseName
                )
                BabyWorldFeatureCard(
                    title: L10n.babyAniDefterim, note: L10n.babyAniDefterimNot, symbol: "heart.text.square",
                    tint: YonababyColor.homeHealth, wash: [YonababyColor.homeSurfacePink, Color(red: 246 / 255, green: 198 / 255, blue: 219 / 255)], action: onOpenJournal
                )
            }
            .fixedSize(horizontal: false, vertical: true)
            memoryCard
        }
    }

    private var memoryCard: some View {
        let latest = memories.memoryItems.first
        return VStack(alignment: .leading, spacing: 8) {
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
                Text(L10n.babyworldviewBuHaftaYasadiginGuzelBirAniBebegineBirakmak)
                    .font(YonababyFont.bodySmall)
                    .foregroundStyle(YonababyColor.homeTextSecondary)
                    .lineLimit(4)
                Button(L10n.babyworldviewAniEkle, action: onAddMemory)
                    .buttonStyle(.plain)
                    .font(YonababyFont.button)
                    .foregroundStyle(YonababyColor.homePrimary)
                    .frame(minHeight: 48, alignment: .leading)
            }
        }
        .padding(16)
        .frame(maxWidth: .infinity, alignment: .leading)
        .homeSurface(radius: 20)
    }
}

private struct BabyWorldFeatureCard: View {
    var title: String
    var note: String
    var symbol: String
    var tint: Color
    var wash: [Color]
    var action: () -> Void

    var body: some View {
        Button(action: action) {
            VStack(alignment: .leading, spacing: 4) {
                Image(systemName: symbol).font(.system(size: 34)).foregroundStyle(tint).frame(height: 44)
                Text(title).font(YonababyFont.cardTitle).foregroundStyle(YonababyColor.homeText)
                Text(note).font(YonababyFont.bodySmall).foregroundStyle(YonababyColor.homeTextSecondary)
                Spacer(minLength: 0)
                Image(systemName: "arrow.right").font(.system(size: 15, weight: .semibold)).foregroundStyle(tint).frame(maxWidth: .infinity, alignment: .trailing)
            }
            .multilineTextAlignment(.leading)
            .padding(16)
            .frame(maxWidth: .infinity, maxHeight: .infinity, alignment: .leading)
            .background(LinearGradient(colors: wash, startPoint: .topLeading, endPoint: .bottomTrailing), in: RoundedRectangle(cornerRadius: 20))
            .shadow(color: YonababyColor.homePrimary.opacity(0.1), radius: 6, y: 3)
        }
        .buttonStyle(HomePressStyle())
    }
}
