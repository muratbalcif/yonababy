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
                    Text(L10n.birthviewsDogumTarihiniKaydetmedenGebelikDurumuDegismez)
                        .font(YonababyFont.body)
                        .foregroundStyle(YonababyColor.muted)
                    summary
                    Text(L10n.birthviewsDogumTarihi)
                        .font(YonababyFont.button)
                        .foregroundStyle(YonababyColor.ink)
                    if let range = BirthRules.selectableRange(startDate: form.startDate, today: form.today()) {
                        DatePicker(
                            L10n.birthviewsDogumTarihi,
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
                        .environment(\.locale, L10n.locale)
                        .environment(\.timeZone, TimeZone(identifier: "Europe/Istanbul") ?? .gmt)
                        .accessibilityIdentifier("birth.date")
                    }
                    Text(L10n.birthviewsBebeginAdi)
                        .font(YonababyFont.button)
                        .foregroundStyle(YonababyColor.ink)
                    TextField(L10n.hospitalbagmodelsIstegeBagli, text: $form.babyName)
                        .yonababyField()
                        .accessibilityIdentifier("birth.name")
                    if let notice = form.notice {
                        Text(notice)
                            .font(YonababyFont.body)
                            .foregroundStyle(YonababyColor.error)
                    }
                    PrimaryButton(title: L10n.birthviewsDevamEt, enabled: !form.busy) {
                        Task {
                            await form.submit()
                            if let saved = form.saved {
                                onSaved(saved)
                            }
                        }
                    }
                    SecondaryButton(title: L10n.yonababyappVazgec, enabled: !form.busy, action: onClose)
                }
                .padding(20)
            }
            .background(YonababyColor.background)
            .navigationTitle(form.correcting ? L10n.birthviewsDogumTarihiniDuzelt : L10n.birthviewsDogumYaptim)
            .navigationBarTitleDisplayMode(.inline)
        }
    }

    private var summary: some View {
        YonababyCard {
            VStack(alignment: .leading, spacing: 6) {
                Text(L10n.birthviewsGebelikOzeti)
                    .font(YonababyFont.cardTitle)
                    .foregroundStyle(YonababyColor.ink)
                if let start = form.startDate?.nilIfEmpty {
                    Text(L10n.birthviewsBaslangic(String(describing: JournalCopy.dateLabel(start))))
                        .font(YonababyFont.body)
                        .foregroundStyle(YonababyColor.muted)
                }
                if let due = form.dueDate?.nilIfEmpty {
                    Text(L10n.homemodelsTahminiDogum(String(describing: JournalCopy.dateLabel(due))))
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
            Text(L10n.birthviewsHosGeldin)
                .font(YonababyFont.heroTitle)
                .foregroundStyle(YonababyColor.ink)
            Text(greeting)
                .font(YonababyFont.bodyLarge)
                .foregroundStyle(YonababyColor.muted)
            if let birthDate, !birthDate.isEmpty {
                Text(L10n.birthviewsDogumTarihi1ed103(String(describing: JournalCopy.dateLabel(birthDate))))
                    .font(YonababyFont.cardTitle)
                    .foregroundStyle(YonababyColor.ink)
            }
            PrimaryButton(title: BirthRules.defaultTitle, action: onStory)
            SecondaryButton(title: L10n.birthviewsDogumTarihiniDuzelt, action: onCorrect)
            Button(L10n.birthviewsYanlisliklaIsaretledim, action: onUndo)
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
            return L10n.birthviewsIleBuYolculukBuradaDuruyorHamilelikAnilarinDuruyor(String(describing: babyName))
        }
        return L10n.birthviewsHamilelikAnilarinDuruyorBebekTakibiBuEkrandaYok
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
                    ProgressView(L10n.homeviewYukleniyor)
                }
                if let notice = story.notice, story.items.isEmpty {
                    Text(notice).foregroundStyle(YonababyColor.error)
                }
                if !story.busy && story.items.isEmpty && story.notice == nil {
                    YonababyCard {
                        VStack(alignment: .leading, spacing: 8) {
                            Text(L10n.birthviewsHenuzBirAninYok)
                                .font(YonababyFont.sectionTitle)
                                .foregroundStyle(YonababyColor.ink)
                            Text(L10n.birthviewsHamilelikHikayenYazdiginAnilarlaBuradaToplanacak)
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
                    .navigationTitle(L10n.birthviewsAniKitabim)
                    .navigationBarTitleDisplayMode(.inline)
                    .toolbar {
                        ToolbarItem(placement: .topBarTrailing) {
                            ShareLink(item: pdf.url) {
                                Label(L10n.guideviewPaylas, systemImage: "square.and.arrow.up")
                            }
                        }
                        ToolbarItem(placement: .topBarLeading) {
                            Button(L10n.guideviewKapat) { story.sharedPdf = nil }
                        }
                    }
            }
        }
        .safeAreaInset(edge: .top) {
            HStack {
                Button(L10n.guideviewKapat, action: onClose)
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
                Text(L10n.birthviewsDogumTarihi1ed103(String(describing: JournalCopy.dateLabel(birthDate))))
                    .font(YonababyFont.body)
                    .foregroundStyle(YonababyColor.muted)
            }
            Text(L10n.birthviewsAni(String(describing: story.items.count)))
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
        VStack(alignment: .leading, spacing: 8) {
            if let purchaseNotice = story.purchaseNotice {
                Text(purchaseNotice)
                    .font(YonababyFont.bodySmall)
                    .foregroundStyle(YonababyColor.error)
            }
            #if DEBUG
            PrimaryButton(title: story.purchaseBusy ? L10n.birthviewsHazirlaniyor : L10n.birthviewsKitabiIndir, enabled: !story.purchaseBusy) {
                Task { await story.createPdf(trial: true) }
            }
            #endif
            if story.access.entitled {
                #if !DEBUG
                PrimaryButton(title: story.purchaseBusy ? L10n.birthviewsHazirlaniyor : L10n.birthviewsPdfOlustur, enabled: !story.purchaseBusy) {
                    Task { await story.createPdf() }
                }
                #endif
            } else if story.access.configured {
                SecondaryButton(title: L10n.birthviewsKitabimiOnIzle, enabled: !story.purchaseBusy) {
                    Task { await story.previewPdf() }
                }
                PrimaryButton(title: L10n.birthviewsKitabiSatinAl(String(describing: story.access.priceLabel)), enabled: !story.purchaseBusy) {
                    Task { await story.buy() }
                }
                SecondaryButton(title: L10n.birthviewsSatinAlmayiGeriYukle, enabled: !story.purchaseBusy) {
                    Task { await story.restorePurchases() }
                }
            } else {
                #if !DEBUG
                Text(L10n.storyviewmodelSatinAlmaHenuzYapilandirilmadi)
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
                            Text(L10n.birthviewsFotograf)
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
        guard let week else { return L10n.birthviewsHaftasiYazilmamis }
        return L10n.homeviewHaftad56d40(String(describing: week))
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
