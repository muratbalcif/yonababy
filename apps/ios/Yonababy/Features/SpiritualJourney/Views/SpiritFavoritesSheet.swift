import SwiftUI

struct SpiritFavoritesSheet: View {
    @Bindable var spirit: SpiritualJourneyViewModel

    var body: some View {
        NavigationStack {
            ScrollView {
                VStack(alignment: .leading, spacing: 16) {
                    if spirit.favoritesBusy && spirit.favorites.isEmpty {
                        ProgressView("Yükleniyor")
                    }
                    if let notice = spirit.favoritesNotice {
                        Text(notice)
                            .font(.system(size: 15))
                            .foregroundStyle(YonababyColor.error)
                    }
                    if !spirit.favoritesBusy && spirit.favorites.isEmpty && spirit.favoritesNotice == nil {
                        Text("Henüz kaydettiğin bir içerik yok.")
                            .font(.system(size: 16))
                            .foregroundStyle(YonababyColor.muted)
                    }
                    ForEach(spirit.favorites, id: \.id) { item in
                        VStack(alignment: .leading, spacing: 4) {
                            Text(item.title)
                                .font(.system(size: 17, weight: .semibold))
                                .foregroundStyle(YonababyColor.ink)
                            if let summary = item.summary?.nilIfEmpty ?? item.body?.nilIfEmpty {
                                Text(summary)
                                    .font(.system(size: 15))
                                    .foregroundStyle(YonababyColor.muted)
                                    .lineLimit(2)
                            }
                        }
                        .frame(maxWidth: .infinity, alignment: .leading)
                        .padding(16)
                        .background(YonababyColor.white)
                        .clipShape(RoundedRectangle(cornerRadius: 20))
                    }
                }
                .padding(20)
            }
            .background(YonababyColor.background)
            .navigationTitle("Favoriler")
            .navigationBarTitleDisplayMode(.inline)
            .toolbar {
                ToolbarItem(placement: .cancellationAction) {
                    Button("Kapat") { spirit.favoritesOpen = false }
                }
            }
        }
    }
}
