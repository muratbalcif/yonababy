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
        GeometryReader { geometry in
            ScrollView(.vertical) {
                VStack(alignment: .leading, spacing: 16) {
                    header

                    if home.board == nil && home.busy {
                        ProgressView(L10n.homeviewYukleniyor)

                    } else if home.board?.status == "born" {
                        PostpartumCard(
                            babyName: home.board?.babyName,
                            birthDate: home.board?.birthDate,
                            onStory: { shell.openStory() },
                            onCorrect: {
                                shell.openBirth(correcting: true)
                            },
                            onUndo: {
                                shell.undoBirthConfirm = true
                            }
                        )

                    } else if home.board?.week == nil {
                        emptyPregnancy

                    } else if let week = shownWeek {
                        weekChips(week)
                        self.weekBody(week)
                    }
                }
                .frame(
                    width: max(0, geometry.size.width - 32),
                    alignment: .leading
                )
                .padding(.horizontal, 16)
                .padding(.vertical, 8)
            }
            .scrollIndicators(.hidden)
            .background(Color.white.ignoresSafeArea())
        }
        .yonababyBars()
        .onChange(of: shownWeek) { _, _ in
            section = "bebek"
        }
        .task(id: shownWeek) {
            guard let week = shownWeek,
                  home.board?.status != "born"
            else { return }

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

            Task {
                await baby.openWeek(week)
            }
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
            .accessibilityLabel(L10n.hospitalbaglibraryviewGeri)
            Text(L10n.babyviewHaftalikGelisim)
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
            .accessibilityLabel(L10n.guideviewPaylas)
        }
    }

    private var page: WeekPayload? {
        guard let week = shownWeek, baby.browsedWeek?.week == week else { return nil }
        return baby.browsedWeek
    }

    private var shareText: String {
        let week = shownWeek ?? 0
        let name = WeekFruit.forWeek(week)?.name ?? page?.size?.comparisonName.nilIfEmpty
        var lines = [name == nil ? L10n.homeviewHaftad56d40(String(describing: week)) : L10n.babyviewHafta(String(describing: week), String(describing: name ?? ""))]
        if let size = page?.size, page?.timing != "unknown" {
            lines.append(L10n.babyviewYaklasikBoy(String(describing: baby.lengthAmount(size.length))))
            if let weight = size.weight, let amount = baby.weightAmount(weight) {
                lines.append(L10n.babyviewYaklasikAgirlik(String(describing: amount.replacingOccurrences(of: " gr", with: " g"))))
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
                Text(home.board?.message?.nilIfEmpty ?? L10n.babyviewKayitliGebelikTarihiYok)
                    .font(YonababyFont.bodyLarge)
                    .foregroundStyle(YonababyColor.ink)
                Text(HomeCopy.missingPregnancy)
                    .font(YonababyFont.bodyLarge)
                    .foregroundStyle(YonababyColor.muted)
                Button(L10n.homeviewGebelikTarihiEkle) { shell.prepareDateEdit() }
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
            Button(home.board?.babyName?.nilIfEmpty == nil ? L10n.babyviewIsimKesfet : L10n.babyviewIsmiDegistir) {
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
                        Button(L10n.commonNumber(String(describing: week))) { open(week) }
                            .buttonStyle(.plain)
                            .font(on ? YonababyFont.button : YonababyFont.bodySmall)
                            .foregroundStyle(on ? Color.white : YonababyColor.ink)
                            .frame(width: 48, height: 48)
                            .background(on ? YonababyColor.fuchsia : YonababyColor.fuchsiaWash)
                            .clipShape(Circle())
                            .overlay(Circle().stroke(on ? YonababyColor.fuchsia : YonababyColor.border, lineWidth: 1))
                            .accessibilityLabel(on ? L10n.babyviewHaftaSecili(String(describing: week)) : L10n.homeviewHaftad56d40(String(describing: week)))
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
            Button(L10n.babyviewGuncelHaftayaDon) { open(current) }
                .buttonStyle(.plain)
                .font(YonababyFont.button)
                .frame(minHeight: 48, alignment: .leading)
                .foregroundStyle(YonababyColor.fuchsia)
        }
        if baby.weekBusy && page == nil {
            Text(L10n.babyviewGelisimNotuYukleniyor)
                .font(YonababyFont.bodyLarge)
                .foregroundStyle(YonababyColor.muted)
        }
        if let notice = baby.weekNotice {
            Text(notice)
                .font(YonababyFont.bodyLarge)
                .foregroundStyle(YonababyColor.muted)
            Button(L10n.homeviewTekrarDene) { open(week) }
                .buttonStyle(.plain)
                .font(YonababyFont.button)
                .frame(minHeight: 48, alignment: .leading)
                .foregroundStyle(YonababyColor.deepFuchsia)
        }
        if baby.weekNotice == nil, page?.timing == "future" {
            Text(L10n.babyviewBuHaftaGenelBirBilgilendirmedirKisiselBirTahmin)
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
            noteCard(title: L10n.babyviewSendeBuHafta, lines: weekParagraphs(page?.content?.motherChanges ?? ""), empty: L10n.babyviewBuHaftaIcinAnneNotuYok)
        } else if page?.content == nil {
            Text(L10n.babyviewBuHaftaIcinBebekNotuYok)
                .font(YonababyFont.bodyLarge)
                .foregroundStyle(YonababyColor.muted)
        } else {
            noteCard(title: L10n.babyviewBebekteBuHafta, lines: weekParagraphs(page?.content?.babyDevelopment ?? ""), empty: nil, footnote: page?.content?.summary?.nilIfEmpty)
        }
        if developmentShown, shell.ads.showsNative(after: 2, placement: "baby") {
            NativeAdSlot(unitID: shell.ads.nativeUnitID(for: "baby"), visible: shell.ads.nativeVisible, placement: "baby")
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
                Text(L10n.homeviewTrimester(String(describing: trimester)))
                    .font(YonababyFont.badge)
                    .foregroundStyle(YonababyColor.fuchsia)
                    .lineLimit(1)
                    .padding(.horizontal, 10)
                    .padding(.vertical, 4)
                    .background(YonababyColor.fuchsiaWash)
                    .clipShape(Capsule())
            }
            Text(L10n.babyviewHaftab922ed(String(describing: week)))
                .font(YonababyFont.heroTitle)
                .foregroundStyle(YonababyColor.ink)
                .lineLimit(1)
            Text(L10n.babyviewBirlikteBuyumeyeDevamEdiyoruz)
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
                    .accessibilityLabel(L10n.homeviewHaftaGelisimCizimi(String(describing: week)))
            } else {
                Text(L10n.babyviewBuHaftaIcinGelisimCizimiYok)
                    .font(YonababyFont.body)
                    .foregroundStyle(YonababyColor.muted)
                    .multilineTextAlignment(.center)
                    .frame(maxWidth: .infinity)
                    .padding(16)
            }
            Text(L10n.babyviewGelisimCizimidirTibbiGoruntuVeyaOlcuDegildir)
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
            ForEach([("bebek", L10n.babyviewBebek), ("anne", L10n.babyviewAnne)], id: \.0) { key, label in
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
                measureCard(L10n.babyviewBoy, baby.lengthAmount(size.length))
                if let weight = size.weight, let amount = baby.weightAmount(weight) {
                    measureCard(L10n.babyviewAgirlik, amount)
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
        .accessibilityLabel(L10n.homeviewFormattedValue8d677d(String(describing: label), String(describing: value)))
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
                Text(L10n.babyviewGelisimKisidenKisiyeDegisebilirBuNotTeshisVeya)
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
                Text(L10n.babyviewBirTarihiSecHaftayiSunucuHesaplar)
                    .font(YonababyFont.bodyLarge)
                    .foregroundStyle(YonababyColor.muted)
                Picker(L10n.babyviewTarihTuru, selection: $model.dateKind) {
                    Text(L10n.babyviewSonAdet).tag("lastPeriod")
                    Text(L10n.babyviewTahminiDogum).tag("due")
                }
                .pickerStyle(.segmented)
                .onChange(of: model.dateKind) { _, kind in
                    model.dateText = kind == "due" ? (model.board?.dueDate ?? "") : (model.board?.startDate ?? "")
                }
                TextField(L10n.babyview20260115, text: $model.dateText)
                    .textInputAutocapitalization(.never)
                    .yonababyField()
                    .accessibilityIdentifier("pregnancy.edit.date")
                if let notice = model.notice {
                    Text(notice).foregroundStyle(YonababyColor.error)
                }
                PrimaryButton(title: L10n.hospitalbagviewKaydet, enabled: !model.busy) {
                    Task { await model.saveDate() }
                }
                if model.board?.status != "born", model.board?.week != nil || model.board?.startDate?.nilIfEmpty != nil {
                    SecondaryButton(title: L10n.birthviewsDogumYaptim, enabled: !model.busy) {
                        model.editingDate = false
                        model.openBirth(correcting: false)
                    }
                }
                Spacer()
            }
            .padding(24)
            .background(YonababyColor.background)
            .navigationTitle(L10n.babyviewGebelikTarihi)
            .navigationBarTitleDisplayMode(.inline)
            .toolbar {
                ToolbarItem(placement: .cancellationAction) {
                    Button(L10n.guideviewKapat) { model.editingDate = false }
                }
            }
        }
        .presentationDetents([.medium, .large])
    }
}
