import SwiftUI

struct BabyView: View {
    @Bindable var home: HomeViewModel
    @Bindable var baby: BabyViewModel
    @Bindable var shell: AppModel
    @State private var section = "bebek"

    private var shownWeek: Int? {
        baby.focusWeek ?? baby.browsedWeek?.week ?? home.board?.week
    }

    private func open(_ week: Int) {
        baby.accountId = shell.session?.userId ?? ""
        Task { await baby.openWeek(week) }
    }

    var body: some View {
        ScrollView {
            VStack(alignment: .leading, spacing: 16) {
                header
        
                if home.board == nil && home.busy {
                    ProgressView("Yükleniyor")
                } else if home.board?.status == "born" {
                    PostpartumCard(
                        babyName: home.board?.babyName,
                        birthDate: home.board?.birthDate,
                        onStory: { shell.openStory() },
                        onCorrect: { shell.openBirth(correcting: true) },
                        onUndo: { shell.undoBirthConfirm = true }
                    )
                } else if home.board?.week == nil {
                    emptyPregnancy
                } else if let week = shownWeek {
                    weekChips(week)
                    self.weekBody(week)
                }
            }
            .padding(.horizontal, 16)
            .padding(.vertical, 8)
            .frame(maxWidth: .infinity, alignment: .leading)
        }
        .background(Color.white.ignoresSafeArea())
        .yonababyBars()
        .onChange(of: shownWeek) { _, _ in
            section = "bebek"
        }
        .task(id: shownWeek) {
            guard let week = shownWeek, home.board?.status != "born" else { return }
            await shell.journalList.loadMemory(week: week)
        }
        .task {
            baby.accountId = shell.session?.userId ?? ""
            if let week = home.board?.week {
                await baby.openWeek(week)
            }
        }
        .onChange(of: home.board?.week) { _, week in
            guard let week else { return }
            baby.accountId = shell.session?.userId ?? ""
            Task { await baby.openWeek(week) }
        }
    }

    private var header: some View {
        HStack(spacing: 0) {
            Button {
                shell.tab = .home
            } label: {
                Image(systemName: "chevron.left")
                    .font(YonababyFont.sectionTitle)
                    .foregroundStyle(YonababyColor.ink)
                    .frame(width: 48, height: 48)
            }
            .accessibilityLabel("Geri")
            Text("Haftalık gelişim")
                .font(YonababyFont.sectionTitle)
                .foregroundStyle(YonababyColor.ink)
                .lineLimit(1)
                .minimumScaleFactor(0.8)
                .frame(maxWidth: .infinity)
                .accessibilityAddTraits(.isHeader)
            ShareLink(item: shareText) {
                Image(systemName: "square.and.arrow.up")
                    .font(YonababyFont.bodyLarge)
                    .foregroundStyle(YonababyColor.ink)
                    .frame(width: 48, height: 48)
            }
            .accessibilityLabel("Paylaş")
        }
    }

    private var page: WeekPayload? {
        guard let week = shownWeek, baby.browsedWeek?.week == week else { return nil }
        return baby.browsedWeek
    }

    private var shareText: String {
        let week = shownWeek ?? 0
        let name = WeekFruit.forWeek(week)?.name ?? page?.size?.comparisonName.nilIfEmpty
        var lines = [name == nil ? "\(week). hafta" : "\(week). hafta · \(name ?? "")"]
        if let size = page?.size, page?.timing != "unknown" {
            lines.append("Yaklaşık boy: \(baby.lengthAmount(size.length))")
            if let weight = size.weight, let amount = baby.weightAmount(weight) {
                lines.append("Yaklaşık ağırlık: \(amount.replacingOccurrences(of: " gr", with: " g"))")
            }
            if let kind = baby.measurementLine(size.length.measurementType) {
                lines.append(kind)
            }
            lines.append(HomeCopy.sizeDisclaimer)
        }
        if let note = page?.content?.babyDevelopment?.nilIfEmpty {
            lines.append("")
            lines.append(note)
        }
        return lines.joined(separator: "\n")
    }

    private var emptyPregnancy: some View {
        YonababyCard {
            VStack(alignment: .leading, spacing: 8) {
                Text(home.board?.message?.nilIfEmpty ?? "Kayıtlı gebelik tarihi yok.")
                    .font(YonababyFont.bodyLarge)
                    .foregroundStyle(YonababyColor.ink)
                Text(HomeCopy.missingPregnancy)
                    .font(YonababyFont.bodyLarge)
                    .foregroundStyle(YonababyColor.muted)
                Button("Gebelik tarihi ekle") { shell.prepareDateEdit() }
                    .font(YonababyFont.cardTitle)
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
            .font(YonababyFont.cardTitle)
            .frame(minHeight: 44)
            .foregroundStyle(YonababyColor.accent)
        }
    }

    private func weekChips(_ selected: Int) -> some View {
        ScrollViewReader { proxy in
            ScrollView(.horizontal, showsIndicators: false) {
                HStack(spacing: 8) {
                    ForEach(0...41, id: \.self) { week in
                        let on = week == selected
                        Button("\(week)") { open(week) }
                            .buttonStyle(.plain)
                            .font(on ? YonababyFont.button : YonababyFont.bodySmall)
                            .foregroundStyle(on ? Color.white : YonababyColor.ink)
                            .frame(width: 48, height: 48)
                            .background(on ? YonababyColor.fuchsia : YonababyColor.fuchsiaWash)
                            .clipShape(Circle())
                            .overlay(Circle().stroke(on ? YonababyColor.fuchsia : YonababyColor.border, lineWidth: 1))
                            .accessibilityLabel(on ? "\(week). hafta, seçili" : "\(week). hafta")
                            .accessibilityAddTraits(on ? .isSelected : [])
                            .id(week)
                    }
                }
            }
            .onAppear { proxy.scrollTo(selected, anchor: .center) }
            .onChange(of: selected) { _, week in
                withAnimation { proxy.scrollTo(week, anchor: .center) }
            }
        }
    }

    @ViewBuilder
    private func weekBody(_ week: Int) -> some View {
        if let current = page?.currentWeek, page?.week != current {
            Button("Güncel haftaya dön") { open(current) }
                .buttonStyle(.plain)
                .font(YonababyFont.button)
                .frame(minHeight: 48, alignment: .leading)
                .foregroundStyle(YonababyColor.fuchsia)
        }
        if baby.weekBusy && page == nil {
            Text("Gelişim notu yükleniyor.")
                .font(YonababyFont.bodyLarge)
                .foregroundStyle(YonababyColor.muted)
        }
        if let notice = baby.weekNotice {
            Text(notice)
                .font(YonababyFont.bodyLarge)
                .foregroundStyle(YonababyColor.muted)
            Button("Tekrar dene") { open(week) }
                .buttonStyle(.plain)
                .font(YonababyFont.button)
                .frame(minHeight: 48, alignment: .leading)
                .foregroundStyle(YonababyColor.deepFuchsia)
        }
        if baby.weekNotice == nil, page?.timing == "future" {
            Text("Bu hafta genel bir bilgilendirmedir. Kişisel bir tahmin değildir.")
                .font(YonababyFont.bodyLarge)
                .foregroundStyle(YonababyColor.muted)
        }
        titleBlock(week)
        illustration(week)
        if let fruit = WeekFruit.forWeek(week) { WeekFruitCard(fruit: fruit) }
        if let size = page?.size, page?.timing != "unknown" {
            measurements(size)
        }
        sectionTabs
        let developmentShown = section == "anne" || page?.content != nil
        if section == "anne" {
            noteCard(title: "Sende bu hafta", lines: weekParagraphs(page?.content?.motherChanges ?? ""), empty: "Bu hafta için anne notu yok.")
        } else if page?.content == nil {
            Text("Bu hafta için bebek notu yok.")
                .font(YonababyFont.bodyLarge)
                .foregroundStyle(YonababyColor.muted)
        } else {
            noteCard(title: "Bebekte bu hafta", lines: weekParagraphs(page?.content?.babyDevelopment ?? ""), empty: nil, footnote: page?.content?.summary?.nilIfEmpty)
        }
        if developmentShown, shell.ads.showsNative(after: 2, placement: "baby") {
            NativeAdSlot(unitID: shell.ads.nativeUnitID, visible: shell.ads.nativeVisible, placement: "baby")
        }
        BabyWorldCard(
            babyName: home.board?.babyName,
            memories: shell.journalList,
            onChooseName: { shell.openNames() },
            onAddMemory: {
                shell.journalPhotos.clear()
                shell.journalDetail.reset()
                shell.journalEditor.beginCreate()
                shell.openJournal()
            },
            onOpenMemory: { entry in
                shell.journalEditor.reset()
                shell.journalDetail.open(entry)
                shell.openJournal()
            },
            onOpenMemories: {
                shell.journalDetail.reset()
                shell.journalEditor.reset()
                shell.openJournal(week: week)
            },
            onRetryMemories: { Task { await shell.journalList.loadMemory(week: week) } }
        )
        if shell.ads.bannerVisible {
            BannerAdView(unitID: shell.ads.bannerUnitID)
        }
    }

    private func titleBlock(_ week: Int) -> some View {
        VStack(alignment: .leading, spacing: 4) {
            if let trimester = home.board?.trimester, (1...3).contains(trimester) {
                Text("\(trimester). trimester")
                    .font(YonababyFont.badge)
                    .foregroundStyle(YonababyColor.fuchsia)
                    .lineLimit(1)
                    .padding(.horizontal, 10)
                    .padding(.vertical, 4)
                    .background(YonababyColor.fuchsiaWash)
                    .clipShape(Capsule())
            }
            Text("\(week). Hafta")
                .font(YonababyFont.heroTitle)
                .foregroundStyle(YonababyColor.ink)
                .lineLimit(1)
            Text("Birlikte büyümeye devam ediyoruz.")
                .font(YonababyFont.body)
                .foregroundStyle(YonababyColor.muted)
                .lineLimit(2)
        }
    }

    private func illustration(_ week: Int) -> some View {
        VStack(alignment: .leading, spacing: 12) {
            if (2...41).contains(week), let art = YonababyArt.image("week_baby_\(week)") {
                Color.clear
                    .aspectRatio(16 / 9, contentMode: .fit)
                    .overlay {
                        Image(uiImage: art)
                            .resizable()
                            .scaledToFill()
                    }
                    .clipped()
                    .clipShape(RoundedRectangle(cornerRadius: 16))
                    .accessibilityLabel("\(week). hafta gelişim çizimi")
            } else {
                Text("Bu hafta için gelişim çizimi yok.")
                    .font(YonababyFont.body)
                    .foregroundStyle(YonababyColor.muted)
                    .multilineTextAlignment(.center)
                    .frame(maxWidth: .infinity)
                    .padding(16)
            }
            Text("Gelişim çizimidir. Tıbbi görüntü veya ölçü değildir.")
                .font(YonababyFont.caption)
                .foregroundStyle(YonababyColor.muted)
        }
        .padding(16)
        .frame(maxWidth: .infinity, alignment: .leading)
        .background(YonababyColor.fuchsiaWash)
        .clipShape(RoundedRectangle(cornerRadius: 24))
        .shadow(color: Color.black.opacity(0.08), radius: 2, y: 1)
    }

    private var sectionTabs: some View {
        HStack(spacing: 0) {
            ForEach([("bebek", "Bebek"), ("anne", "Anne")], id: \.0) { key, label in
                let on = section == key
                Button(label) { section = key }
                    .buttonStyle(.plain)
                    .font(YonababyFont.bodySmall)
                    .foregroundStyle(on ? Color.white : YonababyColor.ink)
                    .padding(.vertical, 12)
                    .frame(maxWidth: .infinity, minHeight: 40)
                    .contentShape(Rectangle())
                    .background(on ? YonababyColor.fuchsia : Color.clear)
                    .clipShape(RoundedRectangle(cornerRadius: 12))
                    .accessibilityAddTraits(on ? .isSelected : [])
            }
        }
        .padding(4)
        .background(YonababyColor.white)
        .clipShape(RoundedRectangle(cornerRadius: 16))
        .overlay(RoundedRectangle(cornerRadius: 16).stroke(YonababyColor.border, lineWidth: 1))
    }

    private func measurements(_ size: WeekSize) -> some View {
        VStack(alignment: .leading, spacing: 8) {
            HStack(spacing: 8) {
                measureCard("Boy", baby.lengthAmount(size.length))
                if let weight = size.weight, let amount = baby.weightAmount(weight) {
                    measureCard("Ağırlık", amount)
                }
            }
            if let line = baby.measurementLine(size.length.measurementType) {
                Text(line)
                    .font(YonababyFont.bodySmall)
                    .foregroundStyle(YonababyColor.muted)
            }
            Text(HomeCopy.sizeDisclaimer)
                .font(YonababyFont.bodySmall)
                .foregroundStyle(YonababyColor.muted)
        }
    }

    private func measureCard(_ label: String, _ value: String) -> some View {
        VStack(alignment: .leading, spacing: 4) {
            Text(label)
                .font(YonababyFont.bodySmall)
                .foregroundStyle(YonababyColor.muted)
            Text(value)
                .font(YonababyFont.sectionTitle)
                .foregroundStyle(YonababyColor.ink)
        }
        .frame(maxWidth: .infinity, alignment: .leading)
        .padding(16)
        .background(Color.white)
        .clipShape(RoundedRectangle(cornerRadius: 20))
        .overlay(RoundedRectangle(cornerRadius: 20).stroke(YonababyColor.border, lineWidth: 1))
        .accessibilityLabel("\(label) \(value)")
    }

    private func noteCard(title: String, lines: [String], empty: String?, footnote: String? = nil) -> some View {
        VStack(alignment: .leading, spacing: 12) {
            Text(title)
                .font(YonababyFont.button)
                .foregroundStyle(YonababyColor.ink)
            if lines.isEmpty, let empty {
                Text(empty)
                    .font(YonababyFont.bodyLarge)
                    .foregroundStyle(YonababyColor.muted)
            }
            ForEach(Array(lines.enumerated()), id: \.offset) { _, line in
                Text(line)
                    .font(YonababyFont.bodySmall)
                    .foregroundStyle(YonababyColor.ink)
            }
            if empty == nil {
                Text("Gelişim kişiden kişiye değişebilir. Bu not teşhis veya tedavi önerisi değildir.")
                    .font(YonababyFont.caption)
                    .foregroundStyle(YonababyColor.muted)
                if let footnote {
                    Text(footnote)
                        .font(YonababyFont.badge)
                        .foregroundStyle(YonababyColor.muted)
                }
            }
        }
        .padding(20)
        .frame(maxWidth: .infinity, alignment: .leading)
        .background(Color.white)
        .clipShape(RoundedRectangle(cornerRadius: 24))
        .overlay(RoundedRectangle(cornerRadius: 24).stroke(YonababyColor.border, lineWidth: 1))
        .accessibilityElement(children: .combine)
    }

    private func weekParagraphs(_ text: String) -> [String] {
        let trimmed = text.trimmingCharacters(in: .whitespacesAndNewlines)
        guard !trimmed.isEmpty else { return [] }
        guard let regex = try? NSRegularExpression(pattern: "\\n\\s*\\n") else { return [trimmed] }
        let ns = trimmed as NSString
        var parts: [String] = []
        var cursor = 0
        for match in regex.matches(in: trimmed, range: NSRange(location: 0, length: ns.length)) {
            let piece = ns.substring(with: NSRange(location: cursor, length: match.range.location - cursor))
                .trimmingCharacters(in: .whitespacesAndNewlines)
            if !piece.isEmpty { parts.append(piece) }
            cursor = match.range.location + match.range.length
        }
        let tail = ns.substring(from: cursor).trimmingCharacters(in: .whitespacesAndNewlines)
        if !tail.isEmpty { parts.append(tail) }
        return parts.isEmpty ? [trimmed] : parts
    }
}

struct DateEditSheet: View {
    @Bindable var model: AppModel

    var body: some View {
        NavigationStack {
            VStack(alignment: .leading, spacing: 16) {
                Text("Bir tarihi seç. Haftayı sunucu hesaplar.")
                    .font(YonababyFont.bodyLarge)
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
                if model.board?.status != "born", model.board?.week != nil || model.board?.startDate?.nilIfEmpty != nil {
                    SecondaryButton(title: "Doğum yaptım", enabled: !model.busy) {
                        model.editingDate = false
                        model.openBirth(correcting: false)
                    }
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
