import SwiftUI

struct BabyView: View {
    @Bindable var home: HomeViewModel
    @Bindable var baby: BabyViewModel
    @Bindable var shell: AppModel
    @State private var mother = false

    @Environment(\.accessibilityReduceMotion) private var reduceMotion

    /// Gerçek gebelik haftası; incelenen hafta `shownWeek` ile karışmaz.
    private var currentWeek: Int? { page?.currentWeek ?? home.board?.week }

    private var shownWeek: Int? {
        baby.focusWeek ?? baby.browsedWeek?.week ?? home.board?.week
    }

    private func open(_ week: Int) {
        baby.accountId = shell.session?.userId ?? ""
        Task { await baby.openWeek(week) }
    }

    var body: some View {
        GeometryReader { geometry in
            ScrollViewReader { proxy in
                ScrollView(.vertical) {
                    VStack(alignment: .leading, spacing: 12) {
                        BabyDevelopmentHeader(shareText: home.board?.status == "born" || shownWeek == nil ? nil : shareText)
                            .id("top")
                        if home.board == nil && home.busy {
                            HomeSkeleton()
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
                            PregnancyWeekSelector(selected: week, current: currentWeek, onWeek: open)
                            if let currentWeek, currentWeek != week {
                                HomeLink(title: L10n.babyKendiHaftamaDon) { open(currentWeek) }
                            }
                            weekBody(week)
                        }
                    }
                    .frame(width: max(0, geometry.size.width - 32), alignment: .leading)
                    .padding(.horizontal, 16)
                    .padding(.vertical, 8)
                }
                .scrollIndicators(.hidden)
                .onChange(of: shownWeek) { old, _ in
                    guard old != nil else { return }
                    withAnimation(reduceMotion ? nil : .easeInOut(duration: 0.25)) { proxy.scrollTo("top", anchor: .top) }
                }
            }
            .background(
                LinearGradient(colors: [YonababyColor.homeSurfacePink, YonababyColor.homeBackground], startPoint: .top, endPoint: .center)
                    .ignoresSafeArea()
            )
        }
        .yonababyBars()
        .task(id: shell.session?.userId) {
            guard shell.session != nil, shell.guideScreen.suggested.isEmpty else { return }
            await shell.guideScreen.loadSuggested()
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

    @ViewBuilder
    private func weekBody(_ week: Int) -> some View {
        let content = page?.content
        BabyDevelopmentHeroCard(week: week, measurements: measurements(week), notes: sizeNotes)
        DevelopmentSegmentedControl(mother: $mother)
        VStack(alignment: .leading, spacing: 20) {
            if let notice = baby.weekNotice {
                VStack(alignment: .leading, spacing: 0) {
                    Text(notice).font(YonababyFont.bodySmall).foregroundStyle(YonababyColor.homeText)
                    HomeLink(title: L10n.homeviewTekrarDene) { open(week) }
                }
                .padding(16)
                .frame(maxWidth: .infinity, alignment: .leading)
                .homeSurface(radius: 20)
            }
            if baby.weekBusy && page == nil {
                HomeSkeleton()
            } else {
                if baby.weekNotice == nil, page?.timing == "future" {
                    Text(L10n.babyviewBuHaftaGenelBirBilgilendirmedirKisiselBirTahmin)
                        .font(YonababyFont.bodySmall)
                        .foregroundStyle(YonababyColor.homeTextSecondary)
                }
                WeeklyDevelopmentSection(
                    mother: mother,
                    text: (mother ? content?.motherChanges : content?.babyDevelopment) ?? "",
                    summary: content?.summary?.nilIfEmpty
                )
                .id("\(week)-\(mother)")
                if let note = content?.notes?.nilIfEmpty { WeeklyTipCard(text: note).id(week) }
                if content != nil, shell.ads.showsNative(after: 2, placement: "baby") {
                    NativeAdSlot(unitID: shell.ads.nativeUnitID(for: "baby"), visible: shell.ads.nativeVisible, placement: "baby")
                }
            }
            BabyWorldSection(
                babyName: home.board?.babyName,
                memories: shell.journalList,
                onChooseName: { shell.openNames() },
                onOpenJournal: {
                    shell.journalDetail.reset()
                    shell.journalEditor.reset()
                    shell.openJournal()
                },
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
            // Banner yalnız kayan içeriğin arasında durur.
            if shell.ads.bannerVisible {
                BannerAdView(unitID: shell.ads.bannerUnitID)
            }
            let articles = Array(shell.guideScreen.suggested.filter { $0.suits(week: week) }.prefix(6))
            if !articles.isEmpty {
                PersonalizedArticlesSection(
                    title: L10n.babyYazilar,
                    showCategory: true,
                    cards: articles,
                    onOpen: { shell.openGuide($0) },
                    onSave: { slug in Task { await shell.guideScreen.toggleSuggested(slug) } }
                )
            }
        }
        .padding(.top, 8)
    }

    private var size: WeekSize? {
        page?.timing == "unknown" ? nil : page?.size
    }

    private func measurements(_ week: Int) -> [BabyMeasurement] {
        var items: [BabyMeasurement] = []
        if let size {
            let kind = [L10n.babyviewBoy, baby.measurementShort(size.length.measurementType)].compactMap { $0 }.joined(separator: " · ")
            items.append(BabyMeasurement(symbol: "ruler", value: baby.lengthAmount(size.length), label: kind))
            if let weight = size.weight, let amount = baby.weightAmount(weight) {
                items.append(BabyMeasurement(symbol: "scalemass", value: amount, label: L10n.babyviewAgirlik))
            }
        }
        if let fruit = WeekFruit.forWeek(week) {
            let like = L10n.babyKadar(fruit.name.lowercased(with: Locale(identifier: "tr")))
            items.append(BabyMeasurement(symbol: "", value: fruit.name, label: L10n.babyBuyukluk, asset: fruit.assetName, spoken: like))
        }
        return items
    }

    private var sizeNotes: [String] {
        var lines = [L10n.babyviewGelisimCizimidirTibbiGoruntuVeyaOlcuDegildir]
        if let size {
            lines += [baby.measurementLine(size.length.measurementType), HomeCopy.sizeDisclaimer].compactMap { $0 }
        }
        return lines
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
