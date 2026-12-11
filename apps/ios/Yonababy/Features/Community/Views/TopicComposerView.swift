import SwiftUI

struct TopicComposerView: View {
    @Bindable var composer: TopicComposerViewModel

    var body: some View {
        NavigationStack {
            Form {
                Picker(L10n.communitymodelsKategori, selection: Binding(
                    get: { composer.categoryId ?? "" },
                    set: { composer.categoryId = $0.isEmpty ? nil : $0 }
                )) {
                    if composer.categories.isEmpty {
                        Text(L10n.topiccomposerviewKategoriYok).tag("")
                    }
                    ForEach(composer.categories) { category in
                        Text(category.name).tag(category.id)
                    }
                }
                TextField(L10n.journaleditorviewBaslik, text: $composer.title)
                    .accessibilityLabel(L10n.journaleditorviewBaslik)
                TextField(L10n.topiccomposerviewMetin, text: $composer.body, axis: .vertical)
                    .lineLimit(5...12)
                    .accessibilityLabel(L10n.topiccomposerviewMetin)
                if composer.needsNickname {
                    Text(CommunityCopy.nickname)
                        .font(YonababyFont.bodySmall)
                        .foregroundStyle(YonababyColor.muted)
                    TextField(L10n.topiccomposerviewRumuz, text: $composer.nickname)
                        .textInputAutocapitalization(.never)
                        .accessibilityLabel(L10n.topiccomposerviewRumuz)
                }
                if let notice = composer.notice {
                    Text(notice).foregroundStyle(YonababyColor.ink)
                }
            }
            .scrollDismissesKeyboard(.interactively)
            .navigationTitle(L10n.communityToplulugaSor)
            .safeAreaInset(edge: .top) {
                Text(L10n.communityToplulugaSorAlt)
                    .font(YonababyFont.bodySmall)
                    .foregroundStyle(YonababyColor.homeTextSecondary)
                    .frame(maxWidth: .infinity, alignment: .leading)
                    .padding(.horizontal, 20)
                    .padding(.bottom, 4)
            }
            .navigationBarTitleDisplayMode(.inline)
            .toolbar {
                ToolbarItem(placement: .cancellationAction) {
                    Button(L10n.guideviewKapat) { composer.close() }
                }
                ToolbarItem(placement: .confirmationAction) {
                    Button(composer.busy ? L10n.topiccomposerviewGonderiliyor : L10n.guideviewPaylas) {
                        Task { _ = await composer.save() }
                    }
                    .disabled(composer.busy)
                }
            }
            .task { await composer.prepare() }
            .confirmationDialog(L10n.topiccomposerviewKisaBirReklam, isPresented: $composer.rewardPrompt, titleVisibility: .visible) {
                Button(L10n.topiccomposerviewReklamiIzleVeDevamEt) { Task { _ = await composer.confirmReward() } }
                Button(L10n.yonababyappVazgec, role: .cancel) { composer.cancelReward() }
            } message: {
                Text(L10n.topiccomposerviewBuIslemiTamamlamakIcinKisaBirReklamIzleyebilirsiniz)
            }
        }
    }
}
