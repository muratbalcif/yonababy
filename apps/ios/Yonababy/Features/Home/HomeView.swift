import SwiftUI

struct HomeView: View {
    @Bindable var home: HomeViewModel
    @Bindable var baby: BabyViewModel
    @Bindable var shell: AppModel

    var body: some View {
        ScrollView {
            VStack(alignment: .leading, spacing: 16) {
                HStack(alignment: .center) {
                    Text("yonababy")
                        .font(YonababyFont.sectionTitle)
                        .foregroundStyle(YonababyColor.fuchsia)
                    Spacer()
                    Button { shell.inboxOpen = true } label: {
                        Image(systemName: "bell")
                            .font(YonababyFont.screenTitle)
                            .foregroundStyle(YonababyColor.muted)
                            .frame(width: 44, height: 44)
                    }
                    .accessibilityLabel("Bildirimler")
                }
                VStack(alignment: .leading, spacing: 2) {
                    Text(home.headline(displayName: shell.session?.displayName))
                        .font(YonababyFont.heroTitle)
                        .foregroundStyle(YonababyColor.ink)
                        .accessibilityAddTraits(.isHeader)
                    Text("Bugün sana ayrılmış küçük bir yer.")
                        .font(YonababyFont.bodySmall)
                        .foregroundStyle(YonababyColor.muted)
                }
                if home.busy && home.board == nil {
                    ProgressView("Yükleniyor")
                        .frame(maxWidth: .infinity, alignment: .leading)
                }
                if let board = home.board {
                    let cards = homeCards(board)
                    ForEach(Array(cards.enumerated()), id: \.offset) { index, card in
                        card
                        if AdsPolicy.nativeAfterCard(shown: index + 1, placement: "home") {
                            NativeAdSlot(unitID: shell.ads.nativeUnitID, visible: shell.ads.nativeVisible, placement: "home")
                        }
                    }
                }
                if home.board == nil, let notice = home.notice ?? shell.notice {
                    Text(notice)
                        .foregroundStyle(YonababyColor.error)
                        .font(YonababyFont.body)
                    SecondaryButton(title: "Tekrar dene", enabled: !home.busy && !shell.busy) {
                        Task { await shell.loadHome() }
                    }
                }
            }
            .padding(20)
        }
        .background(YonababyColor.background)
        .task {
            await shell.loadHome()
            while !Task.isCancelled {
                try? await Task.sleep(nanoseconds: IstanbulDay.nanosUntilNextDay())
                if Task.isCancelled { break }
                await shell.refreshHomeForWatch()
            }
        }
    }

    private func homeCards(_ board: HomeBoard) -> [AnyView] {
        var cards: [AnyView] = [AnyView(pregnancyCard(board)), AnyView(pathRow(board)), AnyView(prenatalCard()), AnyView(guideCard()), AnyView(bagCard())]
        if board.startDate?.nilIfEmpty != nil || board.week != nil || board.babyName?.nilIfEmpty != nil {
            cards.append(AnyView(nameCard(board)))
        }
        if board.growthEnabled, board.week != nil {
            cards.append(AnyView(developmentCard(board)))
        }
        if board.spiritEnabled {
            cards.append(AnyView(intentionCard(board)))
        }
        cards.append(AnyView(dailyCard(board)))
        cards.append(AnyView(journalCard(board)))
        return cards
    }

    @ViewBuilder
    private func pregnancyCard(_ board: HomeBoard) -> some View {
        if board.status == "born" {
            PostpartumCard(
                babyName: board.babyName,
                birthDate: board.birthDate,
                onStory: { shell.openStory() },
                onCorrect: { shell.openBirth(correcting: true) },
                onUndo: { shell.undoBirthConfirm = true }
            )
        } else if let week = board.week, let line = HomeCopy.weekLine(week: week, day: board.day) {
            let progress = HomeCopy.gestationShare(week: week, day: board.day ?? 0)
            VStack(alignment: .leading, spacing: 10) {
                HStack(alignment: .center, spacing: 12) {
                    VStack(alignment: .leading, spacing: 2) {
                        Text("Hamilelik")
                            .font(YonababyFont.badge)
                            .foregroundStyle(YonababyColor.fuchsia)
                        HStack(alignment: .lastTextBaseline, spacing: 8) {
                            Text("\(week)")
                                .font(YonababyFont.weekNumber)
                            Text("hafta")
                                .font(YonababyFont.sectionTitle)
                        }
                        .foregroundStyle(YonababyColor.ink)
                        Text(line)
                            .font(YonababyFont.body)
                            .foregroundStyle(YonababyColor.muted)
                    }
                    Spacer()
                    ZStack {
                        Circle().fill(YonababyColor.fuchsiaWash).frame(width: 112, height: 112)
                        if let art = YonababyArt.image("week_baby_\(week)") {
                            Image(uiImage: art)
                                .resizable()
                                .scaledToFit()
                                .frame(width: 96, height: 96)
                                .clipShape(Circle())
                                .accessibilityLabel("\(week). hafta gelişim çizimi")
                        }
                    }
                }
                ProgressView(value: progress)
                    .tint(YonababyColor.fuchsia)
                Text("\(week) / 41")
                    .font(YonababyFont.caption)
                    .foregroundStyle(YonababyColor.muted)
                if let due = HomeCopy.dueLine(board.dueDate) {
                    Text(due).font(YonababyFont.bodySmall).foregroundStyle(YonababyColor.ink)
                }
                Button("Detayları gör") {
                    shell.tab = .baby
                    baby.accountId = shell.session?.userId ?? ""
                    Task { await baby.openWeek(week) }
                }
                .font(YonababyFont.button)
                .foregroundStyle(YonababyColor.fuchsia)
                Button("Gebelik tarihini değiştir") { shell.prepareDateEdit() }
                    .font(YonababyFont.button)
                    .foregroundStyle(YonababyColor.fuchsia)
                    .frame(minHeight: 44, alignment: .leading)
                Button("Doğum yaptım") { shell.openBirth(correcting: false) }
                    .font(YonababyFont.button)
                    .foregroundStyle(YonababyColor.ink)
                    .frame(minHeight: 44, alignment: .leading)
                    .accessibilityIdentifier("birth.open")
            }
            .padding(20)
            .frame(maxWidth: .infinity, alignment: .leading)
            .background(Color(red: 250 / 255, green: 245 / 255, blue: 241 / 255))
            .clipShape(RoundedRectangle(cornerRadius: 24))
        } else {
            YonababyCard {
                VStack(alignment: .leading, spacing: 8) {
                    Text(board.message?.nilIfEmpty ?? HomeCopy.missingPregnancy)
                        .font(YonababyFont.bodyLarge)
                        .foregroundStyle(YonababyColor.ink)
                    Button("Gebelik tarihi ekle") { shell.prepareDateEdit() }
                        .font(YonababyFont.cardTitle)
                        .foregroundStyle(YonababyColor.deepFuchsia)
                        .frame(minHeight: 48, alignment: .leading)
                }
            }
        }
    }

    private func guideCard() -> some View {
        Button { shell.openGuide() } label: {
            VStack(alignment: .leading, spacing: 4) {
                Text("Senin için seçilen yazılar").font(YonababyFont.cardTitle).foregroundStyle(YonababyColor.ink)
                Text("Gebelik Rehberi").font(YonababyFont.bodySmall).foregroundStyle(YonababyColor.muted)
            }
            .frame(maxWidth: .infinity, minHeight: 72, alignment: .leading)
            .padding(16)
            .background(Color(red: 250 / 255, green: 241 / 255, blue: 246 / 255))
            .clipShape(RoundedRectangle(cornerRadius: 22))
        }
        .accessibilityLabel("Gebelik Rehberi")
    }

    private func prenatalCard() -> some View {
        Button { shell.openPrenatal() } label: {
            VStack(alignment: .leading, spacing: 4) {
                Text("Yaklaşan Kontroller").font(YonababyFont.cardTitle).foregroundStyle(YonababyColor.ink)
                Text("Hekimin planladığı tahlil ve muayeneler").font(YonababyFont.bodySmall).foregroundStyle(YonababyColor.muted)
            }
            .frame(maxWidth: .infinity, minHeight: 72, alignment: .leading)
            .padding(16)
            .background(Color(red: 250 / 255, green: 241 / 255, blue: 246 / 255))
            .clipShape(RoundedRectangle(cornerRadius: 22))
        }
        .accessibilityLabel("Yaklaşan Kontroller")
    }

    private func bagCard() -> some View {
        Button { shell.openBag() } label: {
            VStack(alignment: .leading, spacing: 4) {
                Text("Doğum Çantam").font(YonababyFont.cardTitle).foregroundStyle(YonababyColor.ink)
                Text("Anne, bebek, belge ve refakatçi").font(YonababyFont.bodySmall).foregroundStyle(YonababyColor.muted)
            }
            .frame(maxWidth: .infinity, minHeight: 72, alignment: .leading)
            .padding(16)
            .background(Color(red: 250 / 255, green: 241 / 255, blue: 246 / 255))
            .clipShape(RoundedRectangle(cornerRadius: 22))
        }
        .accessibilityLabel("Doğum Çantam")
    }

    private func pathRow(_ board: HomeBoard) -> some View {
        HStack(spacing: 8) {
            pathTile("Bebeğim", YonababyColor.fuchsiaWash) { shell.openNames() }
            if board.spiritEnabled {
                pathTile("Manevi", YonababyColor.lavender) { shell.tab = .spirit }
            }
            pathTile("Anı", YonababyColor.sageWash) { shell.openJournal() }
        }
    }

    private func pathTile(_ title: String, _ wash: Color, action: @escaping () -> Void) -> some View {
        Button(action: action) {
            Text(title)
                .font(YonababyFont.button)
                .foregroundStyle(YonababyColor.ink)
                .frame(maxWidth: .infinity, minHeight: 72, alignment: .leading)
                .padding(12)
                .background(wash)
                .clipShape(RoundedRectangle(cornerRadius: 20))
        }
        .buttonStyle(.plain)
    }

    private func nameCard(_ board: HomeBoard) -> some View {
        let named = board.babyName?.nilIfEmpty
        return YonababyCard {
            VStack(alignment: .leading, spacing: 8) {
                Text("Bebeğim")
                    .font(YonababyFont.cardTitle)
                    .foregroundStyle(YonababyColor.ink)
                if let named {
                    Text("Bebeğim \(named) 💗")
                        .font(YonababyFont.sectionTitle)
                        .foregroundStyle(YonababyColor.ink)
                    if let line = HomeCopy.weekLine(week: board.week, day: board.day) {
                        Text(line).font(YonababyFont.body).foregroundStyle(YonababyColor.muted)
                    }
                    link("İsmi değiştir") { shell.openNames() }
                } else {
                    Text("Bebeğine bir isim vermek ister misin?")
                        .font(YonababyFont.body)
                        .foregroundStyle(YonababyColor.muted)
                    link("İsim keşfet") { shell.openNames() }
                }
            }
            .accessibilityElement(children: .contain)
        }
    }

    private func developmentCard(_ board: HomeBoard) -> some View {
        section("Bebeğin bu hafta", failed: board.developmentFailed, retry: "Tekrar dene") {
            guard let week = board.week else { return }
            baby.accountId = shell.session?.userId ?? ""
            Task { await baby.openWeek(week) }
        } content: {
            if board.developmentFailed {
                EmptyView()
            } else if board.development.isEmpty {
                Text(HomeCopy.missingDevelopment).font(YonababyFont.bodyLarge).foregroundStyle(YonababyColor.muted)
            } else {
                Text(board.development)
                    .font(YonababyFont.body)
                    .foregroundStyle(YonababyColor.muted)
                    .lineLimit(4)
                link("Devamını oku") { shell.tab = .baby }
            }
        }
    }

    private func intentionCard(_ board: HomeBoard) -> some View {
        YonababyCard(fill: YonababyColor.lavender) {
            VStack(alignment: .leading, spacing: 6) {
                Text("Bugünün manevi yolculuğu")
                    .font(YonababyFont.sectionTitle)
                    .foregroundStyle(YonababyColor.ink)
                if board.intentionFailed {
                    Text("Şu anda yüklenemiyor.").font(YonababyFont.body).foregroundStyle(YonababyColor.muted)
                    link("Tekrar dene") { Task { await shell.reloadHome() } }
                } else {
                    Text(board.intentionTitle)
                        .font(YonababyFont.body)
                        .foregroundStyle(YonababyColor.muted)
                        .lineLimit(3)
                    link("Devamını oku") { shell.tab = .spirit }
                }
            }
        }
    }

    private func dailyCard(_ board: HomeBoard) -> some View {
        YonababyCard {
            VStack(alignment: .leading, spacing: 6) {
                Text("Günlük içerik")
                    .font(YonababyFont.sectionTitle)
                    .foregroundStyle(YonababyColor.ink)
                if board.dailyFailed {
                    Text("Şu anda yüklenemiyor.").font(YonababyFont.body).foregroundStyle(YonababyColor.muted)
                    link("Tekrar dene") { Task { await shell.reloadHome() } }
                } else {
                    Text(board.dailyTitle).font(YonababyFont.cardTitle).foregroundStyle(YonababyColor.ink)
                    if !board.dailySummary.isEmpty {
                        Text(board.dailySummary)
                            .font(YonababyFont.body)
                            .foregroundStyle(YonababyColor.muted)
                            .lineLimit(3)
                    }
                }
            }
        }
    }

    private func journalCard(_ board: HomeBoard) -> some View {
        YonababyCard {
            VStack(alignment: .leading, spacing: 6) {
                Button { shell.openJournal() } label: {
                    HStack {
                        Text("Anne Günlüğüm")
                            .font(YonababyFont.cardTitle)
                            .foregroundStyle(YonababyColor.ink)
                        Spacer()
                        Text("›").font(.system(size: 18)).foregroundStyle(YonababyColor.muted)
                    }
                }
                .buttonStyle(.plain)
                Text("Bugün nasıl hissediyorsun?")
                    .font(YonababyFont.body)
                    .foregroundStyle(YonababyColor.muted)
                if board.journalFailed {
                    Text("Şu anda yüklenemiyor.").font(YonababyFont.body).foregroundStyle(YonababyColor.muted)
                    link("Tekrar dene") { Task { await shell.reloadHome() } }
                } else if let title = board.journalTitle {
                    Text("Son anın")
                        .font(YonababyFont.badge)
                        .foregroundStyle(YonababyColor.spiritual)
                    Text(title).font(YonababyFont.body).foregroundStyle(YonababyColor.ink)
                    if let preview = board.journalPreview {
                        Text(preview).font(YonababyFont.body).foregroundStyle(YonababyColor.ink).lineLimit(3)
                    }
                }
                link("Bugününü yaz") { shell.openJournal() }
            }
        }
    }

    private func link(_ title: String, action: @escaping () -> Void) -> some View {
        Button(title, action: action)
            .font(YonababyFont.button)
            .foregroundStyle(YonababyColor.deepFuchsia)
            .frame(minHeight: 48, alignment: .leading)
    }

    private func section<Content: View>(
        _ title: String,
        failed: Bool,
        retry: String,
        reload: @escaping () -> Void,
        @ViewBuilder content: @escaping () -> Content
    ) -> some View {
        YonababyCard {
            VStack(alignment: .leading, spacing: 8) {
                Text(title).font(YonababyFont.sectionTitle).foregroundStyle(YonababyColor.ink)
                if failed {
                    Text("Şu anda yüklenemiyor.").font(YonababyFont.body).foregroundStyle(YonababyColor.muted)
                    link(retry, action: reload)
                } else {
                    content()
                }
            }
            .accessibilityElement(children: .combine)
        }
    }
}

struct LaterView: View {
    var title: String
    var note: String

    var body: some View {
        VStack(alignment: .leading, spacing: 12) {
            Text(title).font(YonababyFont.screenTitle).foregroundStyle(YonababyColor.ink)
            Text(note).font(YonababyFont.bodyLarge).foregroundStyle(YonababyColor.muted)
        }
        .frame(maxWidth: .infinity, maxHeight: .infinity, alignment: .topLeading)
        .padding(24)
        .background(YonababyColor.background)
    }
}
