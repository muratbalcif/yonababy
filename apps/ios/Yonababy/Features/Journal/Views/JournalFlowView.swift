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
                JournalDetailView(detail: detail, babyName: babyName, onEdit: { if let entry = detail.entry { photos.clear(); editor.beginEdit(entry) } }, onBack: { detail.reset() })
            } else {
                JournalListView(list: list, guest: guest, onOpen: { detail.open($0) }, onCreate: beginCreate, onClose: onClose)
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
            Button("Çık", role: .destructive) {
                photos.clear()
                editor.close()
            }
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
            onClose: closeEditor
        )
    }

    private func beginCreate() {
        photos.clear()
        editor.beginCreate()
    }

    private func closeEditor() {
        if editor.dirty || photos.pending != nil {
            leaveConfirm = true
        } else {
            photos.clear()
            editor.close()
        }
    }

    private func save() async {
        let staged = !photos.queued.isEmpty
        guard let saved = await editor.save() else { return }
        if staged {
            await photos.submit(entryId: saved.id)
        }
        if photos.pending != nil {
            editor.beginEdit(saved)
            return
        }
        if let first = photos.sent.first {
            list.remember(saved.id, first)
            detail.present(saved, previews: photos.sent)
        } else {
            detail.open(saved)
        }
        await list.load()
        await onChanged()
    }

    private func delete() async {
        guard await detail.remove() else { return }
        await list.load()
        await onChanged()
    }
}
