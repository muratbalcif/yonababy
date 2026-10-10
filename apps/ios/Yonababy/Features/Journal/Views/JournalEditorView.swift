import PhotosUI
import SwiftUI
import UIKit

struct JournalEditorView: View {
    @Bindable var editor: JournalEditorViewModel
    @Bindable var photos: JournalPhotoModel
    var babyName: String?
    var onSave: () -> Void
    var onClose: () -> Void
    var onAddPhoto: () -> Void

    var body: some View {
        ScrollView {
            VStack(alignment: .leading, spacing: 16) {
                Text(editor.existing == nil ? "Bugününü yaz" : "Anıyı düzenle")
                    .font(.system(size: 28, weight: .semibold))
                    .foregroundStyle(YonababyColor.ink)
                    .accessibilityAddTraits(.isHeader)
                typeRow
                Text("Bugün nasıl hissediyorsun?")
                    .font(.headline)
                    .foregroundStyle(YonababyColor.ink)
                feelingRow
                TextField("Başlık", text: $editor.title)
                    .yonababyField()
                    .accessibilityIdentifier("journal.title")
                TextField(editor.entryType == "letter" ? JournalCopy.letterHeading(babyName) : "Aklından geçenleri buraya yaz...", text: $editor.body, axis: .vertical)
                    .lineLimit(4...8)
                    .yonababyField()
                    .accessibilityIdentifier("journal.body")
                TextField("2026-01-15", text: $editor.entryDate)
                    .textInputAutocapitalization(.never)
                    .yonababyField()
                    .accessibilityIdentifier("journal.date")
                    .accessibilityLabel("Anı tarihi")
                Text(JournalCopy.disclaimer)
                    .font(.footnote)
                    .foregroundStyle(YonababyColor.muted)
                photoSection
                if let notice = editor.notice {
                    Text(notice).font(.body).foregroundStyle(YonababyColor.error)
                }
                if editor.busy {
                    ProgressView("Kaydediliyor")
                }
                PrimaryButton(title: "Kaydet", enabled: editor.canSave() && !editor.busy, action: onSave)
                SecondaryButton(title: "Vazgeç", enabled: !editor.busy, action: onClose)
            }
            .padding(20)
        }
        .scrollDismissesKeyboard(.interactively)
        .background(YonababyColor.background)
        .onChange(of: photoItem) { _, item in
            guard let item else { return }
            Task {
                guard let data = try? await item.loadTransferable(type: Data.self),
                      let jpeg = UIImage(data: data)?.jpegData(compressionQuality: 0.9) else {
                    photos.notice = JournalCopy.photoKept
                    return
                }
                photos.stage(jpeg)
            }
        }
        .task(id: editor.existing?.id) {
            if let id = editor.existing?.id {
                await photos.refresh(entryId: id)
            }
        }
    }

    @ViewBuilder
    private var photoSection: some View {
        if editor.existing == nil {
            Text(JournalCopy.photoSaveFirst)
                .font(.footnote)
                .foregroundStyle(YonababyColor.muted)
        } else {
            Text(photos.summary.isEmpty ? JournalCopy.photoFree : photos.summary)
                .font(.footnote)
                .foregroundStyle(YonababyColor.ink)
            Text("Fotoğraf ve ultrason aynı hakka girer. Bir anıda en fazla 3 görsel durur.")
                .font(.footnote)
                .foregroundStyle(YonababyColor.muted)
            PhotosPicker(selection: $photoItem, matching: .images) {
                Text("Fotoğraf veya ultrason seç")
                    .frame(maxWidth: .infinity, minHeight: 44)
            }
            .buttonStyle(.bordered)
            .disabled(photos.allowance?.entryPhotoRemaining == 0)
            if photos.pending != nil {
                Text(photos.allowance?.rewardRequired == true ? JournalCopy.photoWatch : "Seçilen görsel duruyor.")
                    .font(.footnote)
                    .foregroundStyle(YonababyColor.muted)
                PrimaryButton(
                    title: photos.allowance?.rewardRequired == true ? "Reklam izle ve fotoğraf ekle" : "Fotoğrafı ekle",
                    enabled: !photos.busy && photos.allowance?.entryPhotoRemaining != 0,
                    action: onAddPhoto
                )
            }
            if let notice = photos.notice {
                Text(notice).font(.body).foregroundStyle(YonababyColor.error)
            }
        }
    }

    @State private var photoItem: PhotosPickerItem?

    private var typeRow: some View {
        ScrollView(.horizontal, showsIndicators: false) {
            HStack(spacing: 8) {
                ForEach(JournalCopy.composerTypes(current: editor.entryType), id: \.self) { type in
                    choice(JournalCopy.typeLabel(type), selected: editor.entryType == type) {
                        editor.entryType = type
                    }
                }
            }
        }
    }

    private var feelingRow: some View {
        ScrollView(.horizontal, showsIndicators: false) {
            HStack(spacing: 8) {
                ForEach(JournalCopy.feelings, id: \.self) { feeling in
                    choice(JournalCopy.moodLabel(feeling) ?? feeling, selected: editor.mood == feeling) {
                        editor.mood = editor.mood == feeling ? nil : feeling
                    }
                }
            }
        }
    }

    private func choice(_ title: String, selected: Bool, action: @escaping () -> Void) -> some View {
        Button(title, action: action)
            .font(.system(size: 15, weight: selected ? .semibold : .regular))
            .padding(.horizontal, 14)
            .frame(minHeight: 44)
            .foregroundStyle(selected ? YonababyColor.fuchsia : YonababyColor.ink)
            .background(selected ? YonababyColor.fuchsiaWash : YonababyColor.white)
            .clipShape(RoundedRectangle(cornerRadius: 20))
            .overlay(RoundedRectangle(cornerRadius: 20).stroke(selected ? YonababyColor.fuchsia : YonababyColor.border, lineWidth: 1))
            .accessibilityAddTraits(selected ? .isSelected : [])
    }
}
