import SwiftUI

struct BabyView: View {
    @Bindable var home: HomeViewModel
    @Bindable var baby: BabyViewModel
    @Bindable var shell: AppModel
    @State private var section = "bebek"

    private var shownWeek: Int? {
        baby.focusWeek ?? baby.browsedWeek?.week ?? home.board?.week
    }

    private func sizeFor(_ week: Int) -> WeekSize? {
        guard baby.browsedWeek?.week == week else { return nil }
        return baby.browsedWeek?.size
    }

    private func open(_ week: Int) {
        baby.accountId = shell.session?.userId ?? ""
        Task { await baby.openWeek(week) }
    }

    var body: some View {
        ScrollView {
            VStack(alignment: .leading, spacing: 16) {
                header
                Button("Tahlil ve Kontrollerim") { shell.openPrenatal() }
                    .font(YonababyFont.cardTitle)
                    .foregroundStyle(YonababyColor.fuchsia)
                    .frame(minHeight: 48, alignment: .leading)
                Button("Bu haftaya uygun yazılar") { shell.openGuide() }
                    .font(YonababyFont.cardTitle)
                    .foregroundStyle(YonababyColor.fuchsia)
                    .frame(minHeight: 48, alignment: .leading)
                    .accessibilityLabel("Tahlil ve Kontrollerim")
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
            .padding(.horizontal, 20)
            .padding(.vertical, 8)
            .frame(maxWidth: .infinity, alignment: .leading)
        }
        .background(YonababyColor.background)
        .onChange(of: shownWeek) { _, _ in
            section = "bebek"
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
                    .frame(width: 44, height: 44)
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
                    .frame(width: 44, height: 44)
            }
            .accessibilityLabel("Paylaş")
        }
    }

    private var shareText: String {
        let week = shownWeek ?? 0
        var lines = ["\(week). hafta"]
        if let name = baby.browsedWeek?.size?.comparisonName.nilIfEmpty {
            lines[0] += " · \(name)"
        }
        if let week = shownWeek, let size = sizeFor(week) {
            var measure = baby.amount(size.length.value, size.length.unit)
            if let weight = size.weight {
                measure += ", \(baby.amount(weight.value, weight.unit))"
            }
            lines.append(measure)
            if let kind = baby.measurementShort(size.length.measurementType) {
                lines.append("Ölçüm \(kind.lowercased()) bazlı.")
            }
            lines.append(HomeCopy.sizeDisclaimer)
        }
        if let note = baby.browsedWeek?.content?.babyDevelopment?.nilIfEmpty {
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
        let start = min(max(selected - 2, 0), 35)
        let end = min(start + 6, 41)
        let weeks = Array(start...end)
        return GeometryReader { geo in
            let spacing: CGFloat = 4
            let count = CGFloat(weeks.count)
            let side = min(44, max(32, (geo.size.width - spacing * (count - 1)) / count))
            HStack(spacing: spacing) {
                ForEach(weeks, id: \.self) { week in
                    let on = week == selected
                    Button("\(week)") { open(week) }
                        .font(on ? YonababyFont.button : YonababyFont.body)
                        .frame(width: side, height: side)
                        .foregroundStyle(on ? YonababyColor.deepFuchsia : YonababyColor.ink)
                        .background(on ? YonababyColor.fuchsiaWash : YonababyColor.white)
                        .clipShape(Circle())
                        .overlay(Circle().stroke(on ? YonababyColor.fuchsia : YonababyColor.border, lineWidth: 1))
                        .accessibilityLabel("\(week). hafta")
                        .accessibilityAddTraits(on ? .isSelected : [])
                }
            }
            .frame(maxWidth: .infinity, maxHeight: .infinity)
        }
        .frame(height: 44)
    }

    @ViewBuilder
    private func weekBody(_ week: Int) -> some View {
        if let current = baby.browsedWeek?.currentWeek, baby.browsedWeek?.week != current {
            Button("Güncel haftaya dön") { open(current) }
                .font(YonababyFont.button)
                .frame(minHeight: 44, alignment: .leading)
                .foregroundStyle(YonababyColor.fuchsia)
        }
        if baby.weekBusy && baby.browsedWeek == nil {
            Text("Gelişim notu yükleniyor.")
                .font(YonababyFont.bodyLarge)
                .foregroundStyle(YonababyColor.muted)
        }
        if let notice = baby.weekNotice {
            Text(notice)
                .font(YonababyFont.bodyLarge)
                .foregroundStyle(YonababyColor.muted)
            Button("Tekrar dene") { open(week) }
                .font(YonababyFont.button)
                .frame(minHeight: 44, alignment: .leading)
                .foregroundStyle(YonababyColor.deepFuchsia)
        }
        if baby.browsedWeek?.timing == "future" {
            Text("Bu hafta henüz gelmedi. Not, sunucunun yayımladığı metindir.")
                .font(YonababyFont.bodyLarge)
                .foregroundStyle(YonababyColor.muted)
        }
        titleBlock(week)
        illustration(week)
        sectionTabs
        let developmentShown = section == "anne" || baby.browsedWeek?.content?.babyDevelopment?.nilIfEmpty != nil
        if section == "anne" {
            gradientCard(title: "Sende bu hafta", lines: publishedLines(baby.browsedWeek?.content?.motherChanges ?? ""), empty: "Bu hafta için anne notu yok.")
        } else {
            if let size = sizeFor(week) {
                stats(size)
            }
            if let note = baby.browsedWeek?.content?.babyDevelopment?.nilIfEmpty {
                babyCard(note, notes: baby.browsedWeek?.content?.notes)
            } else if baby.browsedWeek != nil {
                Text("Bu hafta için bebek notu yok.")
                    .font(YonababyFont.bodyLarge)
                    .foregroundStyle(YonababyColor.muted)
            }
        }
        if developmentShown, AdsPolicy.nativeAfterCard(shown: 2, placement: "baby") {
            NativeAdSlot(unitID: shell.ads.nativeUnitID, visible: shell.ads.nativeVisible, placement: "baby")
        }
        if let summary = baby.browsedWeek?.content?.summary?.nilIfEmpty {
            Text(summary)
                .font(YonababyFont.body)
                .foregroundStyle(YonababyColor.muted)
                .lineSpacing(4)
        }
        weekRuler(week)
        if sizeFor(week) != nil {
            Text(HomeCopy.sizeDisclaimer)
                .font(YonababyFont.bodySmall)
                .foregroundStyle(YonababyColor.muted)
                .lineSpacing(4)
        }
    }

    private func titleBlock(_ week: Int) -> some View {
        VStack(alignment: .leading, spacing: 4) {
            let name = sizeFor(week)?.comparisonName.nilIfEmpty
            Text(name == nil ? "\(week). hafta" : "\(week). hafta · \(name ?? "")")
                .font(YonababyFont.heroTitle)
                .foregroundStyle(YonababyColor.ink)
                .fixedSize(horizontal: false, vertical: true)
            if let size = sizeFor(week) {
                let measure = [baby.amount(size.length.value, size.length.unit), size.weight.map { baby.amount($0.value, $0.unit) }]
                    .compactMap { $0 }
                    .joined(separator: ", ")
                Text(measure)
                    .font(YonababyFont.bodyLarge)
                    .foregroundStyle(YonababyColor.ink)
                if let kind = baby.measurementShort(size.length.measurementType) {
                    Text("Ölçüm \(kind.lowercased()) bazlı.")
                        .font(YonababyFont.bodySmall)
                        .foregroundStyle(YonababyColor.muted)
                }
            }
        }
    }

    private func illustration(_ week: Int) -> some View {
        VStack(alignment: .leading, spacing: 8) {
            if let art = YonababyArt.image("week_baby_\(week)") {
                Color.clear
                    .frame(maxWidth: .infinity)
                    .frame(height: 240)
                    .overlay {
                        Image(uiImage: art)
                            .resizable()
                            .scaledToFill()
                    }
                    .clipped()
                    .clipShape(RoundedRectangle(cornerRadius: 28))
                    .accessibilityLabel("\(week). hafta gelişim çizimi")
            } else {
                Text("Bu hafta için gelişim çizimi yok.")
                    .font(YonababyFont.body)
                    .foregroundStyle(YonababyColor.muted)
                    .frame(maxWidth: .infinity, minHeight: 168)
                    .background(YonababyColor.fuchsiaWash)
                    .clipShape(RoundedRectangle(cornerRadius: 28))
            }
            Text("Gelişim çizimidir. Tıbbi görüntü veya ölçü değildir.")
                .font(YonababyFont.caption)
                .foregroundStyle(YonababyColor.muted)
        }
    }

    private var sectionTabs: some View {
        HStack(spacing: 0) {
            ForEach([("bebek", "Bebek"), ("anne", "Anne")], id: \.0) { key, label in
                let on = section == key
                Button(label) { section = key }
                    .font(YonababyFont.cardTitle)
                    .foregroundStyle(on ? Color.white : YonababyColor.ink)
                    .frame(maxWidth: .infinity, minHeight: 44)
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

    private func stats(_ size: WeekSize) -> some View {
        HStack(spacing: 8) {
            stat(baby.amount(size.length.value, size.length.unit), "Boy", YonababyColor.fuchsiaWash)
            if let weight = size.weight {
                stat(baby.amount(weight.value, weight.unit), "Kilo", YonababyColor.sageWash)
            }
            if let kind = baby.measurementShort(size.length.measurementType) {
                stat(kind, "Ölçüm", YonababyColor.border)
            }
        }
    }

    private func stat(_ value: String, _ label: String, _ wash: Color) -> some View {
        VStack(spacing: 2) {
            Text(value)
                .font(YonababyFont.cardTitle)
                .foregroundStyle(YonababyColor.ink)
                .multilineTextAlignment(.center)
                .lineLimit(2)
                .minimumScaleFactor(0.75)
            Text(label)
                .font(YonababyFont.caption)
                .foregroundStyle(YonababyColor.muted)
        }
        .frame(maxWidth: .infinity)
        .padding(.vertical, 14)
        .background(YonababyColor.white)
        .clipShape(RoundedRectangle(cornerRadius: 20))
        .overlay(RoundedRectangle(cornerRadius: 20).stroke(wash, lineWidth: 1))
    }

    private func babyCard(_ body: String, notes: String?) -> some View {
        VStack(alignment: .leading, spacing: 12) {
            Text("Bebekte bu hafta")
                .font(YonababyFont.sectionTitle)
            ForEach(publishedLines(body), id: \.self) { line in
                Text("• \(line)")
                    .font(YonababyFont.body)
                    .lineSpacing(4)
            }
            if let notes = notes?.nilIfEmpty {
                Text(notes)
                    .font(YonababyFont.bodySmall)
                    .lineSpacing(4)
                    .padding(12)
                    .frame(maxWidth: .infinity, alignment: .leading)
                    .background(Color.white.opacity(0.12))
                    .clipShape(RoundedRectangle(cornerRadius: 16))
            }
            Text("Gelişim kişiden kişiye değişebilir. Bu not teşhis veya tedavi önerisi değildir.")
                .font(YonababyFont.caption)
                .foregroundStyle(Color.white.opacity(0.8))
        }
        .foregroundStyle(Color.white)
        .padding(20)
        .frame(maxWidth: .infinity, alignment: .leading)
        .background(LinearGradient(colors: [YonababyColor.deepFuchsia, YonababyColor.fuchsia], startPoint: .top, endPoint: .bottom))
        .clipShape(RoundedRectangle(cornerRadius: 28))
        .accessibilityElement(children: .combine)
    }

    private func gradientCard(title: String, lines: [String], empty: String) -> some View {
        VStack(alignment: .leading, spacing: 12) {
            Text(title).font(YonababyFont.sectionTitle)
            if lines.isEmpty {
                Text(empty)
                    .font(YonababyFont.bodyLarge)
                    .foregroundStyle(Color.white.opacity(0.8))
            } else {
                ForEach(lines, id: \.self) { line in
                    Text("• \(line)")
                        .font(YonababyFont.body)
                        .lineSpacing(4)
                }
            }
        }
        .foregroundStyle(Color.white)
        .padding(20)
        .frame(maxWidth: .infinity, alignment: .leading)
        .background(LinearGradient(colors: [YonababyColor.deepFuchsia, YonababyColor.fuchsia], startPoint: .top, endPoint: .bottom))
        .clipShape(RoundedRectangle(cornerRadius: 28))
        .accessibilityElement(children: .combine)
    }

    private func weekRuler(_ week: Int) -> some View {
        let start = max(week - 8, 0)
        let end = min(week + 8, 41)
        let span = max(end - start, 1)
        return VStack(alignment: .leading, spacing: 8) {
            HStack {
                Text("Haftanın yeri")
                    .font(YonababyFont.sectionTitle)
                    .foregroundStyle(YonababyColor.ink)
                Spacer()
                Text("\(week). hf")
                    .font(YonababyFont.badge)
                    .foregroundStyle(YonababyColor.deepFuchsia)
                    .padding(.horizontal, 10)
                    .padding(.vertical, 4)
                    .background(YonababyColor.fuchsiaWash)
                    .clipShape(Capsule())
            }
            Text("Çubuklar haftayı gösterir. Boy ölçüsü veya normal aralık değildir.")
                .font(YonababyFont.caption)
                .foregroundStyle(YonababyColor.muted)
            HStack(alignment: .bottom, spacing: 4) {
                ForEach(start...end, id: \.self) { mark in
                    RoundedRectangle(cornerRadius: 8)
                        .fill(mark == week ? YonababyColor.fuchsia : YonababyColor.fuchsiaWash)
                        .frame(height: CGFloat(18 + ((mark - start) * 36 / span)))
                        .frame(maxWidth: .infinity)
                }
            }
            .frame(height: 72, alignment: .bottom)
            HStack {
                Text("\(start). hf")
                Spacer()
                Text("\(end). hf")
            }
            .font(YonababyFont.caption)
            .foregroundStyle(YonababyColor.muted)
        }
        .padding(16)
        .background(YonababyColor.white)
        .clipShape(RoundedRectangle(cornerRadius: 28))
        .overlay(RoundedRectangle(cornerRadius: 28).stroke(YonababyColor.fuchsiaWash, lineWidth: 1))
    }

    private func publishedLines(_ text: String) -> [String] {
        let trimmed = text.trimmingCharacters(in: .whitespacesAndNewlines)
        guard !trimmed.isEmpty else { return [] }
        guard let regex = try? NSRegularExpression(pattern: "(?<=[.!?])\\s+|\\n+") else { return [trimmed] }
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
