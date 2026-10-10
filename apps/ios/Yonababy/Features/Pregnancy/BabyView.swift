import SwiftUI

struct BabyView: View {
    @Bindable var home: HomeViewModel
    @Bindable var baby: BabyViewModel
    @Bindable var shell: AppModel

    var body: some View {
        ScrollView {
            VStack(alignment: .leading, spacing: 16) {
                Text("Haftalık gelişim")
                    .font(.title2.weight(.semibold))
                    .foregroundStyle(YonababyColor.ink)
                    .accessibilityAddTraits(.isHeader)
                if home.board == nil && home.busy {
                    ProgressView("Yükleniyor")
                } else if home.board?.week == nil {
                    emptyPregnancy
                } else if let week = home.board?.week, let day = home.board?.day {
                    nameLink
                    Text(HomeCopy.weekLine(week: week, day: day) ?? "")
                        .font(.system(size: 28, weight: .semibold))
                        .foregroundStyle(YonababyColor.ink)
                    if let art = YonababyArt.image("week_baby_\(week)") {
                        Image(uiImage: art)
                            .resizable()
                            .scaledToFill()
                            .frame(maxWidth: .infinity)
                            .frame(height: 220)
                            .clipShape(RoundedRectangle(cornerRadius: 28))
                            .accessibilityLabel("\(week). hafta gelişim çizimi")
                    }
                    if let due = HomeCopy.dueLine(home.board?.dueDate) {
                        Text(due).font(.body).foregroundStyle(YonababyColor.muted)
                    }
                    weekPicker(current: week)
                    detail
                }
            }
            .padding(20)
        }
        .background(YonababyColor.background)
        .task {
            if let week = home.board?.week {
                await baby.openWeek(week)
            }
        }
        .onChange(of: home.board?.week) { _, week in
            guard let week else { return }
            Task { await baby.openWeek(week) }
        }
    }

    private var emptyPregnancy: some View {
        YonababyCard {
            VStack(alignment: .leading, spacing: 8) {
                Text(home.board?.message?.nilIfEmpty ?? "Kayıtlı gebelik tarihi yok.")
                    .font(.body)
                    .foregroundStyle(YonababyColor.ink)
                Text(HomeCopy.missingPregnancy)
                    .font(.body)
                    .foregroundStyle(YonababyColor.muted)
                Button("Gebelik tarihi ekle") { shell.prepareDateEdit() }
                    .font(.body.weight(.semibold))
                    .frame(minHeight: 44)
                    .foregroundStyle(YonababyColor.accent)
                nameLink
            }
        }
    }

    @ViewBuilder
    private var nameLink: some View {
        if home.board?.startDate?.nilIfEmpty != nil || home.board?.week != nil || home.board?.babyName?.nilIfEmpty != nil {
            Button(home.board?.babyName?.nilIfEmpty == nil ? "İsim keşfet" : "İsmi değiştir") {
                shell.openNames()
            }
            .font(.body.weight(.semibold))
            .frame(minHeight: 44)
            .foregroundStyle(YonababyColor.accent)
        }
    }

    private func weekPicker(current: Int) -> some View {
        ScrollView(.horizontal, showsIndicators: false) {
            HStack(spacing: 8) {
                ForEach(0...41, id: \.self) { week in
                    Button("\(week)") { Task { await baby.openWeek(week) } }
                        .font(.body.weight(baby.browsedWeek?.week == week ? .bold : .regular))
                        .frame(minWidth: 44, minHeight: 44)
                        .foregroundStyle(week == current ? YonababyColor.deepFuchsia : YonababyColor.ink)
                        .background(week == current ? YonababyColor.fuchsiaWash : YonababyColor.white)
                        .overlay(Circle().stroke(YonababyColor.border, lineWidth: 1))
                        .clipShape(Circle())
                        .accessibilityLabel("\(week). hafta")
                }
            }
        }
    }

    @ViewBuilder
    private var detail: some View {
        if baby.weekBusy && baby.browsedWeek == nil {
            ProgressView("Gelişim notu yükleniyor")
        }
        if let notice = baby.weekNotice {
            Text(notice).font(.body).foregroundStyle(YonababyColor.error)
            if let week = baby.focusWeek ?? home.board?.week {
                Button("Tekrar dene") { Task { await baby.openWeek(week) } }
                    .font(.body.weight(.semibold))
                    .frame(minHeight: 44)
            }
        }
        if let page = baby.browsedWeek {
            if page.timing == "future" {
                Text("Bu hafta henüz gelmedi. Not, sunucunun yayımladığı metindir.")
                    .font(.body)
                    .foregroundStyle(YonababyColor.muted)
            }
            if let current = page.currentWeek, page.week != current {
                Button("Güncel haftaya dön") { Task { await baby.openWeek(current) } }
                    .font(.body.weight(.semibold))
                    .frame(minHeight: 44)
                    .foregroundStyle(YonababyColor.accent)
            }
            noteCard("Bebekte bu hafta", page.content?.babyDevelopment?.nilIfEmpty ?? page.content?.summary?.nilIfEmpty, empty: "Bu hafta için bebek notu yok.", tinted: true)
            noteCard("Sende bu hafta", page.content?.motherChanges?.nilIfEmpty, empty: "Bu hafta için anne notu yok.", tinted: true)
            if let size = page.size {
                sizeCard(size)
            }
            if let sources = page.content?.sources, !sources.isEmpty {
                YonababyCard {
                    VStack(alignment: .leading, spacing: 6) {
                        Text("Kaynak").font(.headline).foregroundStyle(YonababyColor.ink)
                        ForEach(Array(sources.enumerated()), id: \.offset) { _, source in
                            Text([source.organization, source.title].compactMap { $0?.nilIfEmpty }.joined(separator: " · "))
                                .font(.footnote)
                                .foregroundStyle(YonababyColor.muted)
                        }
                    }
                }
            }
        }
    }

    private func noteCard(_ title: String, _ body: String?, empty: String, tinted: Bool = false) -> some View {
        VStack(alignment: .leading, spacing: 6) {
            Text(title).font(.system(size: 20, weight: .semibold))
            Text(body ?? empty).font(.system(size: tinted ? 15 : 16))
        }
        .foregroundStyle(tinted ? Color.white : YonababyColor.ink)
        .padding(16)
        .frame(maxWidth: .infinity, alignment: .leading)
        .background(
            tinted
                ? AnyShapeStyle(LinearGradient(colors: [YonababyColor.deepFuchsia, YonababyColor.fuchsia], startPoint: .top, endPoint: .bottom))
                : AnyShapeStyle(YonababyColor.white)
        )
        .clipShape(RoundedRectangle(cornerRadius: 20))
        .overlay(RoundedRectangle(cornerRadius: 20).stroke(tinted ? Color.clear : YonababyColor.border, lineWidth: 1))
        .accessibilityElement(children: .combine)
    }

    private func sizeCard(_ size: WeekSize) -> some View {
        YonababyCard {
            VStack(alignment: .leading, spacing: 6) {
                Text(size.comparisonName).font(.headline).foregroundStyle(YonababyColor.ink)
                Text(baby.lengthLine(size.length)).font(.body).foregroundStyle(YonababyColor.muted)
                if let weight = size.weight {
                    Text(baby.weightLine(weight)).font(.body).foregroundStyle(YonababyColor.muted)
                }
                Text(HomeCopy.sizeDisclaimer).font(.footnote).foregroundStyle(YonababyColor.muted)
            }
            .accessibilityElement(children: .combine)
        }
    }
}

struct DateEditSheet: View {
    @Bindable var model: AppModel

    var body: some View {
        NavigationStack {
            VStack(alignment: .leading, spacing: 16) {
                Text("Bir tarihi seç. Haftayı sunucu hesaplar.")
                    .font(.body)
                    .foregroundStyle(YonababyColor.muted)
                Picker("Tarih türü", selection: $model.dateKind) {
                    Text("Son adet").tag("lastPeriod")
                    Text("Tahmini doğum").tag("due")
                }
                .pickerStyle(.segmented)
                .onChange(of: model.dateKind) { _, kind in
                    model.dateText = kind == "due" ? (model.board?.dueDate ?? "") : (model.board?.startDate ?? "")
                }
                TextField("2026-01-15", text: $model.dateText)
                    .textInputAutocapitalization(.never)
                    .yonababyField()
                    .accessibilityIdentifier("pregnancy.edit.date")
                if let notice = model.notice {
                    Text(notice).foregroundStyle(YonababyColor.error)
                }
                PrimaryButton(title: "Kaydet", enabled: !model.busy) {
                    Task { await model.saveDate() }
                }
                Spacer()
            }
            .padding(24)
            .background(YonababyColor.background)
            .navigationTitle("Gebelik tarihi")
            .navigationBarTitleDisplayMode(.inline)
            .toolbar {
                ToolbarItem(placement: .cancellationAction) {
                    Button("Kapat") { model.editingDate = false }
                }
            }
        }
        .presentationDetents([.medium, .large])
    }
}
