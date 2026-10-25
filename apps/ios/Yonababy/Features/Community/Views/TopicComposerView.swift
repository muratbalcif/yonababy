import SwiftUI

struct TopicComposerView: View {
    @Bindable var composer: TopicComposerViewModel

    var body: some View {
        NavigationStack {
            Form {
                Picker("Kategori", selection: Binding(
                    get: { composer.categoryId ?? "" },
                    set: { composer.categoryId = $0.isEmpty ? nil : $0 }
                )) {
                    if composer.categories.isEmpty {
                        Text("Kategori yok").tag("")
                    }
                    ForEach(composer.categories) { category in
                        Text(category.name).tag(category.id)
                    }
                }
                TextField("Başlık", text: $composer.title)
                    .accessibilityLabel("Başlık")
                TextField("Metin", text: $composer.body, axis: .vertical)
                    .lineLimit(5...12)
                    .accessibilityLabel("Metin")
                if composer.needsNickname {
                    Text(CommunityCopy.nickname)
                        .font(YonababyFont.bodySmall)
                        .foregroundStyle(YonababyColor.muted)
                    TextField("Rumuz", text: $composer.nickname)
                        .textInputAutocapitalization(.never)
                        .accessibilityLabel("Rumuz")
                }
                if let notice = composer.notice {
                    Text(notice).foregroundStyle(YonababyColor.ink)
                }
            }
            .scrollDismissesKeyboard(.interactively)
            .navigationTitle("Yeni konu")
            .navigationBarTitleDisplayMode(.inline)
            .toolbar {
                ToolbarItem(placement: .cancellationAction) {
                    Button("Kapat") { composer.close() }
                }
                ToolbarItem(placement: .confirmationAction) {
                    Button(composer.busy ? "Gönderiliyor" : "Paylaş") {
                        Task { _ = await composer.save() }
                    }
                    .disabled(composer.busy)
                }
            }
            .task { await composer.prepare() }
            .confirmationDialog("Kısa bir reklam", isPresented: $composer.rewardPrompt, titleVisibility: .visible) {
                Button("Reklamı İzle ve Devam Et") { Task { _ = await composer.confirmReward() } }
                Button("Vazgeç", role: .cancel) { composer.cancelReward() }
            } message: {
                Text("Bu işlemi tamamlamak için kısa bir reklam izleyebilirsiniz.")
            }
        }
    }
}
