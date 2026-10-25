import SwiftUI

struct TopicEditorView: View {
    @Bindable var detail: TopicDetailViewModel

    var body: some View {
        NavigationStack {
            Form {
                if let name = detail.topic?.category?.name, !name.isEmpty {
                    Text(name)
                        .foregroundStyle(YonababyColor.ink)
                        .accessibilityLabel(L10n.topiceditorviewKategori(String(describing: name)))
                    Text(CommunityCopy.categoryFixed)
                        .font(YonababyFont.bodySmall)
                        .foregroundStyle(YonababyColor.muted)
                }
                TextField(L10n.journaleditorviewBaslik, text: $detail.editTitle)
                    .accessibilityLabel(L10n.journaleditorviewBaslik)
                TextField(L10n.spiritfavoritescopyIcerik, text: $detail.editBody, axis: .vertical)
                    .lineLimit(5...12)
                    .accessibilityLabel(L10n.spiritfavoritescopyIcerik)
                if let notice = detail.notice {
                    Text(notice).foregroundStyle(YonababyColor.ink)
                }
            }
            .navigationTitle(L10n.topiceditorviewKonuyuDuzenle)
            .navigationBarTitleDisplayMode(.inline)
            .toolbar {
                ToolbarItem(placement: .cancellationAction) {
                    Button(L10n.yonababyappVazgec) { detail.editingTopic = false }
                        .disabled(detail.savingTopic)
                }
                ToolbarItem(placement: .confirmationAction) {
                    Button(detail.savingTopic ? L10n.journaldetailviewKaydediliyor : L10n.hospitalbagviewKaydet) {
                        Task { await detail.saveTopic() }
                    }
                    .disabled(detail.savingTopic)
                }
            }
        }
    }
}
