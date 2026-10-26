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
        .alert(L10n.journalflowviewBuAniSilinsinMi, isPresented: $detail.confirm) {
            Button(L10n.journalflowviewSil, role: .destructive) { Task { await delete() } }
            Button(L10n.yonababyappVazgec, role: .cancel) {}
        } message: {
            Text(L10n.journalflowviewBuAniyiSilmekIstedigineEminMisin)
        }
        .alert(L10n.journalflowviewDegisikliklerKaydedilmedi, isPresented: $leaveConfirm) {
            Button(L10n.journalflowviewCik, role: .destructive) {
                photos.clear()
                editor.close()
            }
            Button(L10n.journalflowviewKal, role: .cancel) {}
        } message: {
            Text(L10n.journalflowviewCikmakIstiyorMusun)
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
        let ticket = photos.selectionGeneration
        let staged = !photos.queued.isEmpty
        guard let saved = await editor.save() else { return }
        guard ticket == photos.selectionGeneration else { return }
        if staged {
            await photos.submit(entryId: saved.id)
        }
        guard ticket == photos.selectionGeneration else { return }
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
        guard ticket == photos.selectionGeneration else { return }
        await onChanged()
    }

    private func delete() async {
        let ticket = photos.selectionGeneration
        guard await detail.remove() else { return }
        guard ticket == photos.selectionGeneration else { return }
        await list.load()
        guard ticket == photos.selectionGeneration else { return }
        await onChanged()
    }
}
