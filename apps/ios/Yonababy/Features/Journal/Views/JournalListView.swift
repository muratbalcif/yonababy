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
            VStack(alignment: .leading, spacing: 12) {
                VStack(alignment: .leading, spacing: 4) {
                    Text(L10n.babyAniDefterim)
                        .font(YonababyFont.heroTitle)
                        .foregroundStyle(YonababyColor.homeText)
                        .accessibilityAddTraits(.isHeader)
                    Text(L10n.journallistviewBuYolculugunGuzelAnlariBurada)
                        .font(YonababyFont.bodyLarge)
                        .foregroundStyle(YonababyColor.homeTextSecondary)
                }
                .padding(.bottom, 8)
                if list.busy && list.items.isEmpty {
                    ProgressView(L10n.homeviewYukleniyor)
                        .frame(maxWidth: .infinity, minHeight: 160)
                }
                if let notice = list.notice {
                    VStack(alignment: .leading, spacing: 12) {
                        Text(notice).font(YonababyFont.bodyLarge).foregroundStyle(YonababyColor.error)
                        SecondaryButton(title: L10n.journallistviewYenidenDene, enabled: !list.busy) {
                            Task { await list.load() }
                        }
                    }
                    .journalCard()
                }
                if !list.busy, list.notice == nil, list.items.isEmpty {
                    VStack(spacing: 8) {
                        Image("journal_art_letter").resizable().scaledToFit().frame(height: 96).accessibilityHidden(true)
                        Text(JournalCopy.emptyTitle).font(YonababyFont.homeSection).foregroundStyle(YonababyColor.homeText)
                        Text(JournalCopy.emptyNote).font(YonababyFont.bodyLarge).foregroundStyle(YonababyColor.homeTextSecondary)
                    }
                    .multilineTextAlignment(.center)
                    .frame(maxWidth: .infinity)
                    .padding(.vertical, 16)
                    .journalCard()
                }
                ForEach(list.items) { entry in
                    Button { onOpen(entry) } label: {
                        JournalMemoryCard(entry: entry, thumb: list.thumbs[entry.id])
                    }
                    .buttonStyle(HomePressStyle())
                }
                if list.hasMore {
                    SecondaryButton(title: L10n.guideviewDahaFazla, enabled: !list.busy) {
                        Task { await list.more() }
                    }
                }
                if guest {
                    Text(JournalCopy.guestNote)
                        .font(YonababyFont.bodySmall)
                        .foregroundStyle(YonababyColor.homeTextSecondary)
                }
            }
            .padding(.horizontal, 16)
            .padding(.top, 12)
            .padding(.bottom, 16)
        }
        .safeAreaInset(edge: .top, spacing: 0) {
            JournalCircleButton(icon: "chevron.left", label: L10n.guideviewKapat, action: onClose)
                .frame(maxWidth: .infinity, alignment: .leading)
                .padding(.horizontal, 16)
                .background(YonababyColor.homeSurfacePink)
        }
        .safeAreaInset(edge: .bottom, spacing: 0) {
            PrimaryButton(title: L10n.journallistviewYeniAniEkle, enabled: !list.busy, action: onCreate)
                .padding(.horizontal, 16)
                .padding(.vertical, 8)
                .background(YonababyColor.homeBackground)
        }
        .background(JournalBackdrop())
        .task { await list.load() }
    }
}

struct JournalBackdrop: View {
    var body: some View {
        LinearGradient(colors: [YonababyColor.homeSurfacePink, YonababyColor.homeBackground], startPoint: .top, endPoint: .center)
            .ignoresSafeArea()
    }
}

struct JournalCircleButton: View {
    var icon: String
    var label: String
    var action: () -> Void

    var body: some View {
        Button(action: action) {
            Image(systemName: icon)
                .font(YonababyFont.cardTitle)
                .foregroundStyle(YonababyColor.homeText)
                .frame(width: 44, height: 44)
                .background(YonababyColor.white, in: Circle())
        }
        .buttonStyle(.plain)
        .accessibilityLabel(label)
    }
}

extension View {
    func journalCard() -> some View {
        padding(16)
            .frame(maxWidth: .infinity, alignment: .leading)
            .homeSurface(radius: 20)
    }
}

struct JournalMemoryCard: View {
    var entry: JournalEntry
    var thumb: Data?

    var body: some View {
        let preview = entry.preview.nilIfEmpty ?? entry.body
        HStack(alignment: .top, spacing: 12) {
            if let thumb, let image = UIImage(data: thumb) {
                Image(uiImage: image).resizable().scaledToFill()
                    .frame(width: 64, height: 64)
                    .clipShape(RoundedRectangle(cornerRadius: 14))
                    .accessibilityHidden(true)
            } else {
                Image(systemName: entry.entryType == "letter" ? "envelope" : entry.entryType == "feeling" ? "heart" : "pencil.line")
                    .font(.system(size: 20))
                    .foregroundStyle(YonababyColor.homePrimary)
                    .frame(width: 64, height: 64)
                    .background(entry.entryType == "letter" ? YonababyColor.homeSurfaceLavender : YonababyColor.homeSurfacePink, in: RoundedRectangle(cornerRadius: 14))
                    .accessibilityHidden(true)
            }
            VStack(alignment: .leading, spacing: 4) {
                Text(JournalCopy.metaLine(entry)).font(YonababyFont.homeLabel).foregroundStyle(YonababyColor.homePrimary)
                Text(entry.displayTitle).font(YonababyFont.cardTitle).foregroundStyle(YonababyColor.homeText).lineLimit(2)
                if !preview.isEmpty {
                    Text(preview).font(YonababyFont.bodySmall).foregroundStyle(YonababyColor.homeTextSecondary).lineLimit(2)
                }
                if let mood = JournalCopy.moodLabel(entry.mood), mood != entry.displayTitle {
                    JournalTag(text: mood).padding(.top, 2)
                }
            }
            .multilineTextAlignment(.leading)
            .frame(maxWidth: .infinity, alignment: .leading)
            RowChevron().padding(.top, 26)
        }
        .journalCard()
        .accessibilityElement(children: .combine)
    }
}

struct JournalTag: View {
    var text: String

    var body: some View {
        Text(text)
            .font(YonababyFont.homeLabel)
            .foregroundStyle(YonababyColor.homePrimaryDark)
            .padding(.horizontal, 10)
            .padding(.vertical, 4)
            .background(YonababyColor.homeSurfacePink, in: Capsule())
    }
}
