import SwiftUI

struct BirthSheetView: View {
    @Bindable var form: BirthFormModel
    var onClose: () -> Void
    var onSaved: (PregnancyProfile) -> Void

    var body: some View {
        NavigationStack {
            ScrollView {
                VStack(alignment: .leading, spacing: 16) {
                    Text("Doğum tarihini kaydetmeden gebelik durumu değişmez.")
                        .font(.system(size: 15))
                        .foregroundStyle(YonababyColor.muted)
                    summary
                    Text("Doğum tarihi")
                        .font(.system(size: 15, weight: .semibold))
                        .foregroundStyle(YonababyColor.ink)
                    TextField("2026-10-10", text: $form.birthDate)
                        .yonababyField()
                        .textInputAutocapitalization(.never)
                        .autocorrectionDisabled()
                        .accessibilityIdentifier("birth.date")
                    Text("Bebeğin adı")
                        .font(.system(size: 15, weight: .semibold))
                        .foregroundStyle(YonababyColor.ink)
                    TextField("İsteğe bağlı", text: $form.babyName)
                        .yonababyField()
                        .accessibilityIdentifier("birth.name")
                    if let notice = form.notice {
                        Text(notice)
                            .font(.system(size: 15))
                            .foregroundStyle(YonababyColor.error)
                    }
                    PrimaryButton(title: "Devam et", enabled: !form.busy) {
                        Task {
                            await form.submit()
                            if let saved = form.saved {
                                onSaved(saved)
                            }
                        }
                    }
                    SecondaryButton(title: "Vazgeç", enabled: !form.busy, action: onClose)
                }
                .padding(20)
            }
            .background(YonababyColor.background)
            .navigationTitle(form.correcting ? "Doğum tarihini düzelt" : "Doğum yaptım")
            .navigationBarTitleDisplayMode(.inline)
        }
    }

    private var summary: some View {
        YonababyCard {
            VStack(alignment: .leading, spacing: 6) {
                Text("Gebelik özeti")
                    .font(.system(size: 17, weight: .semibold))
                    .foregroundStyle(YonababyColor.ink)
                if let start = form.startDate?.nilIfEmpty {
                    Text("Başlangıç \(HomeCopy.dueLine(start) ?? start)")
                        .font(.system(size: 15))
                        .foregroundStyle(YonababyColor.muted)
                }
                if let due = form.dueDate?.nilIfEmpty {
                    Text("Tahmini doğum \(HomeCopy.dueLine(due) ?? due)")
                        .font(.system(size: 15))
                        .foregroundStyle(YonababyColor.muted)
                }
                if let weekLine = form.weekLine {
                    Text(weekLine)
                        .font(.system(size: 15))
                        .foregroundStyle(YonababyColor.muted)
                }
            }
        }
    }
}

struct PostpartumCard: View {
    var babyName: String?
    var birthDate: String?
    var onStory: () -> Void
    var onCorrect: () -> Void
    var onUndo: () -> Void

    var body: some View {
        VStack(alignment: .leading, spacing: 12) {
            Text("Hoş geldin")
                .font(.system(size: 28, weight: .semibold))
                .foregroundStyle(YonababyColor.ink)
            Text(greeting)
                .font(.system(size: 16))
                .foregroundStyle(YonababyColor.muted)
            if let birthDate, let line = HomeCopy.dueLine(birthDate) {
                Text("Doğum tarihi \(line)")
                    .font(.system(size: 16, weight: .semibold))
                    .foregroundStyle(YonababyColor.ink)
            }
            PrimaryButton(title: BirthRules.defaultTitle, action: onStory)
            SecondaryButton(title: "Doğum tarihini düzelt", action: onCorrect)
            Button("Yanlışlıkla işaretledim", action: onUndo)
                .font(.system(size: 15, weight: .semibold))
                .foregroundStyle(YonababyColor.muted)
                .frame(minHeight: 44)
        }
        .padding(20)
        .frame(maxWidth: .infinity, alignment: .leading)
        .background(YonababyColor.fuchsiaWash)
        .clipShape(RoundedRectangle(cornerRadius: 20))
    }

    private var greeting: String {
        if let babyName, !babyName.isEmpty {
            return "\(babyName) ile bu yolculuk burada duruyor. Hamilelik anıların duruyor."
        }
        return "Hamilelik anıların duruyor. Bebek takibi bu ekranda yok."
    }
}

struct StoryView: View {
    @Bindable var story: StoryViewModel
    var babyName: String?
    var birthDate: String?
    var onClose: () -> Void
    var onOpen: (JournalEntry) -> Void

    var body: some View {
        ScrollView {
            VStack(alignment: .leading, spacing: 16) {
                cover
                if story.busy && story.items.isEmpty {
                    ProgressView("Yükleniyor")
                }
                if let notice = story.notice, story.items.isEmpty {
                    Text(notice).foregroundStyle(YonababyColor.error)
                }
                if !story.busy && story.items.isEmpty && story.notice == nil {
                    YonababyCard {
                        VStack(alignment: .leading, spacing: 8) {
                            Text("Henüz bir anın yok.")
                                .font(.system(size: 18, weight: .semibold))
                                .foregroundStyle(YonababyColor.ink)
                            Text("Hamilelik hikâyen, yazdığın anılarla burada toplanacak.")
                                .font(.system(size: 15))
                                .foregroundStyle(YonababyColor.muted)
                        }
                    }
                }
                ForEach(story.sections) { section in
                    Text(sectionTitle(section.week))
                        .font(.system(size: 20, weight: .semibold))
                        .foregroundStyle(YonababyColor.ink)
                    ForEach(section.entries) { entry in
                        Button { onOpen(entry) } label: { memory(entry) }
                            .buttonStyle(.plain)
                    }
                }
            }
            .padding(20)
        }
        .background(YonababyColor.background)
        .safeAreaInset(edge: .top) {
            HStack {
                Button("Kapat", action: onClose)
                    .font(.system(size: 16, weight: .semibold))
                    .foregroundStyle(YonababyColor.deepFuchsia)
                Spacer()
            }
            .padding(.horizontal, 20)
            .padding(.vertical, 12)
            .background(YonababyColor.background)
        }
    }

    private var cover: some View {
        VStack(alignment: .leading, spacing: 8) {
            TextField(BirthRules.defaultTitle, text: $story.title)
                .font(.system(size: 28, weight: .semibold))
                .foregroundStyle(YonababyColor.ink)
                .onSubmit { story.saveTitle(story.title) }
            if let babyName, !babyName.isEmpty {
                Text(babyName)
                    .font(.system(size: 18, weight: .semibold))
                    .foregroundStyle(YonababyColor.fuchsia)
            }
            if let birthDate, let line = HomeCopy.dueLine(birthDate) {
                Text("Doğum tarihi \(line)")
                    .font(.system(size: 15))
                    .foregroundStyle(YonababyColor.muted)
            }
        }
        .padding(20)
        .frame(maxWidth: .infinity, alignment: .leading)
        .background(YonababyColor.fuchsiaWash)
        .clipShape(RoundedRectangle(cornerRadius: 20))
    }

    private func memory(_ entry: JournalEntry) -> some View {
        YonababyCard {
            VStack(alignment: .leading, spacing: 8) {
                Text(entry.displayTitle)
                    .font(.system(size: 17, weight: .semibold))
                    .foregroundStyle(YonababyColor.ink)
                Text(JournalCopy.dateLabel(entry.entryDate))
                    .font(.system(size: 14))
                    .foregroundStyle(YonababyColor.muted)
                if let line = JournalCopy.weekLine(week: entry.pregnancyWeek, day: entry.pregnancyDay) {
                    Text(line)
                        .font(.system(size: 14, weight: .semibold))
                        .foregroundStyle(YonababyColor.deepFuchsia)
                }
                if let mood = JournalCopy.moodLabel(entry.mood) {
                    Text(mood)
                        .font(.system(size: 14))
                        .foregroundStyle(YonababyColor.muted)
                }
                Text(entry.body)
                    .font(.system(size: 16))
                    .foregroundStyle(YonababyColor.ink)
                    .lineSpacing(4)
                    .frame(maxWidth: .infinity, alignment: .leading)
            }
        }
    }

    private func sectionTitle(_ week: Int?) -> String {
        guard let week else { return "Haftası yazılmamış" }
        return "\(week). hafta"
    }
}
