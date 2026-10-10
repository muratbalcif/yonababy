import SwiftUI

struct JournalFlowView: View {
    @Bindable var list: JournalListViewModel
    @Bindable var detail: JournalDetailViewModel
    @Bindable var editor: JournalEditorViewModel
    @Bindable var photos: JournalPhotoModel
    var guest: Bool
    var babyName: String?
    var onClose: () -> Void
    var onChanged: () async -> Void

    @State private var leaveConfirm = false

    var body: some View {
        Group {
            if editor.editing {
                editorScreen
            } else if detail.entry != nil {
                JournalDetailView(detail: detail, babyName: babyName, onEdit: { if let entry = detail.entry { editor.beginEdit(entry) } }, onBack: { detail.reset() })
            } else {
                JournalListView(list: list, guest: guest, onOpen: { detail.open($0) }, onCreate: { editor.beginCreate() }, onClose: onClose)
            }
        }
        .background(YonababyColor.background)
        .alert("Bu anı silinsin mi?", isPresented: $detail.confirm) {
            Button("Sil", role: .destructive) { Task { await delete() } }
            Button("Vazgeç", role: .cancel) {}
        } message: {
            Text("Bu anıyı silmek istediğine emin misin?")
        }
        .alert("Değişiklikler kaydedilmedi", isPresented: $leaveConfirm) {
            Button("Çık", role: .destructive) { editor.close() }
            Button("Kal", role: .cancel) {}
        } message: {
            Text("Çıkmak istiyor musun?")
        }
    }

    private var editorScreen: some View {
        JournalEditorView(
            editor: editor,
            photos: photos,
            babyName: babyName,
            onSave: { Task { await save() } },
            onClose: closeEditor,
            onAddPhoto: { Task { await addPhoto() } }
        )
    }

    private func closeEditor() {
        if editor.dirty {
            leaveConfirm = true
        } else {
            editor.close()
        }
    }

    private func addPhoto() async {
        guard let id = editor.existing?.id else { return }
        await photos.submit(entryId: id)
    }

    private func save() async {
        guard let saved = await editor.save() else { return }
        detail.open(saved)
        await list.load()
        await onChanged()
    }

    private func delete() async {
        guard await detail.remove() else { return }
        await list.load()
        await onChanged()
    }
}
