import SwiftUI
import UIKit
import PDFKit

struct BirthSheetView: View {
    @Bindable var form: BirthFormModel
    var onClose: () -> Void
    var onSaved: (PregnancyProfile) -> Void

    var body: some View {
        NavigationStack {
            ScrollView {
                VStack(alignment: .leading, spacing: 16) {
                    Text("Doğum tarihini kaydetmeden gebelik durumu değişmez.")
                        .font(YonababyFont.body)
                        .foregroundStyle(YonababyColor.muted)
                    summary
                    Text("Doğum tarihi")
                        .font(YonababyFont.button)
                        .foregroundStyle(YonababyColor.ink)
                    if let range = BirthRules.selectableRange(startDate: form.startDate, today: form.today()) {
                        DatePicker(
                            "Doğum tarihi",
                            selection: Binding(
                                get: { BirthRules.date(iso: form.birthDate) ?? range.upperBound },
                                set: {
                                    form.birthDate = BirthRules.iso(from: $0)
                                    form.notice = nil
                                }
                            ),
                            in: range,
                            displayedComponents: .date
                        )
                        .datePickerStyle(.graphical)
                        .labelsHidden()
                        .environment(\.locale, Locale(identifier: "tr_TR"))
                        .environment(\.timeZone, TimeZone(identifier: "Europe/Istanbul") ?? .gmt)
                        .accessibilityIdentifier("birth.date")
                    }
                    Text("Bebeğin adı")
                        .font(YonababyFont.button)
                        .foregroundStyle(YonababyColor.ink)
                    TextField("İsteğe bağlı", text: $form.babyName)
                        .yonababyField()
                        .accessibilityIdentifier("birth.name")
                    if let notice = form.notice {
                        Text(notice)
                            .font(YonababyFont.body)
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
                    .font(YonababyFont.cardTitle)
                    .foregroundStyle(YonababyColor.ink)
                if let start = form.startDate?.nilIfEmpty {
                    Text("Başlangıç \(JournalCopy.dateLabel(start))")
                        .font(YonababyFont.body)
                        .foregroundStyle(YonababyColor.muted)
                }
                if let due = form.dueDate?.nilIfEmpty {
                    Text("Tahmini doğum \(JournalCopy.dateLabel(due))")
                        .font(YonababyFont.body)
                        .foregroundStyle(YonababyColor.muted)
                }
                if let weekLine = form.weekLine {
                    Text(weekLine)
                        .font(YonababyFont.body)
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
                .font(YonababyFont.heroTitle)
                .foregroundStyle(YonababyColor.ink)
            Text(greeting)
                .font(YonababyFont.bodyLarge)
                .foregroundStyle(YonababyColor.muted)
            if let birthDate, !birthDate.isEmpty {
                Text("Doğum tarihi \(JournalCopy.dateLabel(birthDate))")
                    .font(YonababyFont.cardTitle)
                    .foregroundStyle(YonababyColor.ink)
            }
            PrimaryButton(title: BirthRules.defaultTitle, action: onStory)
            SecondaryButton(title: "Doğum tarihini düzelt", action: onCorrect)
            Button("Yanlışlıkla işaretledim", action: onUndo)
                .font(YonababyFont.button)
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
                                .font(YonababyFont.sectionTitle)
                                .foregroundStyle(YonababyColor.ink)
                            Text("Hamilelik hikâyen, yazdığın anılarla burada toplanacak.")
                                .font(YonababyFont.body)
                                .foregroundStyle(YonababyColor.muted)
                        }
                    }
                }
                ForEach(story.sections) { section in
                    Text(sectionTitle(section.week))
                        .font(YonababyFont.sectionTitle)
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
        .task { await story.observeTransactionUpdates() }
        .sheet(item: $story.sharedPdf) { pdf in
            NavigationStack {
                StoryPDFViewer(url: pdf.url)
                    .navigationTitle("Anı Kitabım")
                    .navigationBarTitleDisplayMode(.inline)
                    .toolbar {
                        ToolbarItem(placement: .topBarTrailing) {
                            ShareLink(item: pdf.url) {
                                Label("Paylaş", systemImage: "square.and.arrow.up")
                            }
                        }
                        ToolbarItem(placement: .topBarLeading) {
                            Button("Kapat") { story.sharedPdf = nil }
                        }
                    }
            }
        }
        .safeAreaInset(edge: .top) {
            HStack {
                Button("Kapat", action: onClose)
                    .font(YonababyFont.cardTitle)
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
                .font(YonababyFont.heroTitle)
                .foregroundStyle(YonababyColor.ink)
                .onSubmit { story.saveTitle(story.title) }
            if let babyName, !babyName.isEmpty {
                Text(babyName)
                    .font(YonababyFont.sectionTitle)
                    .foregroundStyle(YonababyColor.fuchsia)
            }
            if let birthDate, !birthDate.isEmpty {
                Text("Doğum tarihi \(JournalCopy.dateLabel(birthDate))")
                    .font(YonababyFont.body)
                    .foregroundStyle(YonababyColor.muted)
            }
            Text("\(story.items.count) anı")
                .font(YonababyFont.bodySmall)
                .foregroundStyle(YonababyColor.muted)
            purchase
        }
        .padding(20)
        .frame(maxWidth: .infinity, alignment: .leading)
        .background(YonababyColor.fuchsiaWash)
        .clipShape(RoundedRectangle(cornerRadius: 20))
    }

    private var purchase: some View {
        VStack(alignment: .leading, spacing: 12) {
            if !story.access.entitled {
                VStack(alignment: .leading, spacing: 10) {
                    HStack(spacing: 12) {
                        Image(systemName: "book.closed.fill")
                            .font(.system(size: 28))
                            .foregroundStyle(YonababyColor.deepFuchsia)
                            .frame(width: 52, height: 52)
                            .background(YonababyColor.fuchsiaWash, in: RoundedRectangle(cornerRadius: 14))
                        VStack(alignment: .leading, spacing: 4) {
                            Text("Anı Kitabım PDF")
                                .font(YonababyFont.sectionTitle)
                                .foregroundStyle(YonababyColor.ink)
                            Text("Gebelik anılarını ve fotoğraflarını tek bir PDF kitapta sakla.")
                                .font(YonababyFont.bodySmall)
                                .foregroundStyle(YonababyColor.muted)
                        }
                    }
                    Text("Tek seferlik satın alma · Abonelik yok")
                        .font(YonababyFont.bodySmall)
                        .foregroundStyle(YonababyColor.deepFuchsia)
                    SecondaryButton(title: "Kitabımı Ön İzle", enabled: !story.purchaseBusy) {
                        Task { await story.previewPdf() }
                    }
                }
                .padding(16)
                .frame(maxWidth: .infinity, alignment: .leading)
                .background(YonababyColor.background, in: RoundedRectangle(cornerRadius: 16))
            }
            if let purchaseNotice = story.purchaseNotice {
                Text(purchaseNotice)
                    .font(YonababyFont.bodySmall)
                    .foregroundStyle(YonababyColor.error)
            }
            #if DEBUG
            PrimaryButton(title: story.purchaseBusy ? "Hazırlanıyor" : "Kitabı indir", enabled: !story.purchaseBusy) {
                Task { await story.createPdf(trial: true) }
            }
            #endif
            if story.access.entitled {
                #if !DEBUG
                PrimaryButton(title: story.purchaseBusy ? "Hazırlanıyor" : "PDF oluştur", enabled: !story.purchaseBusy) {
                    Task { await story.createPdf() }
                }
                #endif
            } else if story.access.configured {
                PrimaryButton(title: "Kitabı Satın Al — \\(story.access.priceLabel)", enabled: !story.purchaseBusy) {
                    Task { await story.buy() }
                }
                SecondaryButton(title: "Satın almayı geri yükle", enabled: !story.purchaseBusy) {
                    Task { await story.restorePurchases() }
                }
            } else {
                #if !DEBUG
                Text("Satın alma henüz yapılandırılmadı.")
                    .font(YonababyFont.bodySmall)
                    .foregroundStyle(YonababyColor.muted)
                #endif
            }
        }
    }

    private func memory(_ entry: JournalEntry) -> some View {
        YonababyCard {
            VStack(alignment: .leading, spacing: 8) {
                Text(entry.displayTitle)
                    .font(YonababyFont.cardTitle)
                    .foregroundStyle(YonababyColor.ink)
                Text(JournalCopy.dateLabel(entry.entryDate))
                    .font(YonababyFont.bodySmall)
                    .foregroundStyle(YonababyColor.muted)
                if let line = JournalCopy.weekLine(week: entry.pregnancyWeek, day: entry.pregnancyDay) {
                    Text(line)
                        .font(YonababyFont.cardTitle)
                        .foregroundStyle(YonababyColor.deepFuchsia)
                }
                if let mood = JournalCopy.moodLabel(entry.mood) {
                    Text(mood)
                        .font(YonababyFont.bodySmall)
                        .foregroundStyle(YonababyColor.muted)
                }
                Text(entry.body)
                    .font(YonababyFont.bodyLarge)
                    .foregroundStyle(YonababyColor.ink)
                    .lineSpacing(4)
                    .frame(maxWidth: .infinity, alignment: .leading)
                if let images = story.photos[entry.id] {
                    ForEach(Array(images.enumerated()), id: \.offset) { _, data in
                        if let image = UIImage(data: data) {
                            Text("Fotoğraf")
                                .font(YonababyFont.badge)
                                .foregroundStyle(YonababyColor.fuchsia)
                            Image(uiImage: image)
                                .resizable()
                                .scaledToFit()
                                .frame(maxWidth: .infinity, alignment: .leading)
                        }
                    }
                }
            }
        }
    }

    private func sectionTitle(_ week: Int?) -> String {
        guard let week else { return "Haftası yazılmamış" }
        return "\(week). hafta"
    }
}

struct StoryShareSheet: UIViewControllerRepresentable {
    var url: URL

    func makeUIViewController(context: Context) -> UIActivityViewController {
        UIActivityViewController(activityItems: [url], applicationActivities: nil)
    }

    func updateUIViewController(_ controller: UIActivityViewController, context: Context) {}
}


private struct StoryPDFViewer: UIViewRepresentable {
    let url: URL

    func makeUIView(context: Context) -> PDFView {
        let view = PDFView()
        view.autoScales = true
        view.displayMode = .singlePageContinuous
        view.displayDirection = .vertical
        view.backgroundColor = .systemGroupedBackground
        view.document = PDFDocument(url: url)
        return view
    }

    func updateUIView(_ view: PDFView, context: Context) {
        if view.document?.documentURL != url {
            view.document = PDFDocument(url: url)
        }
    }
}
