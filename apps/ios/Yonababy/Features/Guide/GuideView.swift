import SwiftUI

struct GuideView: View {
    @Bindable var model: GuideViewModel
    var slug: String?
    var onClose: () -> Void

    var body: some View {
        NavigationStack {
            ScrollView {
                VStack(alignment: .leading, spacing: 12) {
                    if let article = model.article {
                        detail(article)
                    } else {
                        list
                    }
                }
                .padding(16)
            }
            .background(YonababyColor.white)
            .navigationTitle(L10n.guideviewGebelikRehberi)
            .navigationBarTitleDisplayMode(.inline)
            .toolbar {
                ToolbarItem(placement: .topBarLeading) {
                    Button(model.article == nil ? L10n.guideviewKapat : L10n.hospitalbaglibraryviewGeri) {
                        if model.article == nil { onClose() } else { model.closeArticle() }
                    }
                    .frame(minHeight: 48)
                }
            }
        }
        .task(id: slug) { await model.load(slug: slug) }
    }

    private var list: some View {
        VStack(alignment: .leading, spacing: 12) {
            if !model.notice.isEmpty {
                Text(model.notice).font(YonababyFont.bodySmall).foregroundStyle(YonababyColor.muted)
            }
            TextField(L10n.guideviewAra, text: $model.query)
                .textFieldStyle(.roundedBorder)
                .submitLabel(.search)
                .onSubmit { Task { await model.search() } }
            ScrollView(.horizontal, showsIndicators: false) {
                HStack {
                    Button(model.savedOnly ? L10n.guideviewKaydedildi : L10n.guideviewKaydedilenler) { Task { await model.toggleSavedFilter() } }
                        .frame(minHeight: 48)
                    ForEach(model.categories) { category in
                        Button(category.titleTr) { Task { await model.select(category.slug) } }
                            .foregroundStyle(model.category == category.slug ? YonababyColor.fuchsia : YonababyColor.muted)
                            .frame(minHeight: 48)
                    }
                }
            }
            if model.query.isEmpty && model.category == nil && !model.savedOnly && !model.suggested.isEmpty {
                Text(L10n.guideviewHaftanaUygunYazilar).font(YonababyFont.cardTitle)
                ForEach(model.suggested) { card in
                    cardView(card)
                }
            }
            Text(L10n.guideviewYazilar).font(YonababyFont.cardTitle)
            if let error = model.error {
                Text(error).foregroundStyle(YonababyColor.fuchsia)
            }
            if !model.loading && model.items.isEmpty {
                Text(L10n.guideviewYayimlanmisYaziHenuzYok).font(YonababyFont.body).foregroundStyle(YonababyColor.muted)
            }
            ForEach(model.items) { card in
                cardView(card)
            }
            if model.nextOffset != nil {
                Button(L10n.guideviewDahaFazla) { Task { await model.loadMore() } }.frame(minHeight: 48)
            }
        }
    }

    private func cardView(_ card: GuideCard) -> some View {
        Button { Task { await model.open(card.slug) } } label: {
            VStack(alignment: .leading, spacing: 4) {
                Text(card.categoryTitleTr).font(YonababyFont.bodySmall).foregroundStyle(YonababyColor.fuchsia)
                Text(card.titleTr).font(YonababyFont.cardTitle).foregroundStyle(YonababyColor.ink).multilineTextAlignment(.leading)
                Text(card.summaryTr).font(YonababyFont.bodySmall).foregroundStyle(YonababyColor.muted).multilineTextAlignment(.leading)
                Text(L10n.guideviewDkOkuma(String(describing: card.readingMinutes))).font(YonababyFont.bodySmall).foregroundStyle(YonababyColor.muted)
            }
            .frame(maxWidth: .infinity, alignment: .leading)
            .padding(14)
            .background(Color(red: 250 / 255, green: 241 / 255, blue: 246 / 255))
            .clipShape(RoundedRectangle(cornerRadius: 22))
        }
    }

    private func detail(_ article: GuideArticle) -> some View {
        VStack(alignment: .leading, spacing: 10) {
            Text(article.categoryTitleTr).font(YonababyFont.bodySmall).foregroundStyle(YonababyColor.fuchsia)
            Text(article.titleTr).font(YonababyFont.screenTitle).foregroundStyle(YonababyColor.ink)
            Text(L10n.guideviewDkOkuma(String(describing: article.readingMinutes))).font(YonababyFont.bodySmall).foregroundStyle(YonababyColor.muted)
            if let cover = article.coverImageKey, let url = URL(string: cover), cover.hasPrefix("https://") {
                AsyncImage(url: url) { image in
                    image.resizable().scaledToFit()
                } placeholder: {
                    Color(red: 250 / 255, green: 241 / 255, blue: 246 / 255).frame(height: 120)
                }
            }
            ForEach(Array(article.bodyTr.components(separatedBy: "\n").enumerated()), id: \.offset) { _, line in
                if line.hasPrefix("## ") {
                    Text(String(line.dropFirst(3))).font(YonababyFont.cardTitle).foregroundStyle(YonababyColor.ink)
                } else if !line.isEmpty {
                    Text(line).font(YonababyFont.bodyLarge).foregroundStyle(YonababyColor.ink)
                }
            }
            Text(L10n.guideviewKaynaklar).font(YonababyFont.cardTitle)
            ForEach(article.sources, id: \.citation) { source in
                Text(source.citation).font(YonababyFont.bodySmall).foregroundStyle(YonababyColor.muted)
            }
            HStack {
                Button(article.saved ? L10n.guideviewKaydedildi : L10n.hospitalbagviewKaydet) { Task { await model.toggleSave() } }.frame(minHeight: 48)
                ShareLink(item: L10n.guideviewNN(String(describing: article.titleTr), String(describing: article.summaryTr))) { Text(L10n.guideviewPaylas) }.frame(minHeight: 48)
            }
        }
    }
}
