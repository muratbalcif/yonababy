import SwiftUI

struct TopicEditorView: View {
    @Bindable var detail: TopicDetailViewModel

    var body: some View {
        NavigationStack {
            Form {
                if let name = detail.topic?.category?.name, !name.isEmpty {
                    Text(name)
                        .foregroundStyle(YonababyColor.ink)
                        .accessibilityLabel("Kategori \(name)")
                    Text(CommunityCopy.categoryFixed)
                        .font(YonababyFont.bodySmall)
                        .foregroundStyle(YonababyColor.muted)
                }
                TextField("Başlık", text: $detail.editTitle)
                    .accessibilityLabel("Başlık")
                TextField("İçerik", text: $detail.editBody, axis: .vertical)
                    .lineLimit(5...12)
                    .accessibilityLabel("İçerik")
                if let notice = detail.notice {
                    Text(notice).foregroundStyle(YonababyColor.ink)
                }
            }
            .navigationTitle("Konuyu düzenle")
            .navigationBarTitleDisplayMode(.inline)
            .toolbar {
                ToolbarItem(placement: .cancellationAction) {
                    Button("Vazgeç") { detail.editingTopic = false }
                        .disabled(detail.savingTopic)
                }
                ToolbarItem(placement: .confirmationAction) {
                    Button(detail.savingTopic ? "Kaydediliyor" : "Kaydet") {
                        Task { await detail.saveTopic() }
                    }
                    .disabled(detail.savingTopic)
                }
            }
        }
    }
}
