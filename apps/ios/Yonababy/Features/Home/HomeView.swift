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
                        .font(.system(size: 18, weight: .semibold))
                        .foregroundStyle(YonababyColor.fuchsia)
                    Spacer()
                    Button { shell.inboxOpen = true } label: {
                        Image(systemName: "bell")
                            .font(.system(size: 22))
                            .foregroundStyle(YonababyColor.muted)
                            .frame(width: 44, height: 44)
                    }
                    .accessibilityLabel("Bildirimler")
                }
                VStack(alignment: .leading, spacing: 2) {
                    Text(home.headline(displayName: shell.session?.displayName))
                        .font(.system(size: 30, weight: .semibold))
                        .foregroundStyle(YonababyColor.ink)
                        .accessibilityAddTraits(.isHeader)
                    Text("Bugün sana ayrılmış küçük bir yer.")
                        .font(.system(size: 15))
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
                        .font(.system(size: 15))
                    SecondaryButton(title: "Tekrar dene", enabled: !home.busy && !shell.busy) {
                        Task { await shell.loadHome() }
                    }
                }
            }
            .padding(20)
        }
        .background(YonababyColor.background)
        .task { await shell.loadHome() }
    }

    private func homeCards(_ board: HomeBoard) -> [AnyView] {
        var cards: [AnyView] = [AnyView(pregnancyCard(board)), AnyView(pathRow(board))]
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
                            .font(.system(size: 13, weight: .semibold))
                            .foregroundStyle(YonababyColor.fuchsia)
                        HStack(alignment: .lastTextBaseline, spacing: 8) {
                            Text("\(week)")
                                .font(.system(size: 56, weight: .bold))
                            Text("hafta")
                                .font(.system(size: 18, weight: .medium))
                        }
                        .foregroundStyle(YonababyColor.ink)
                        Text(line)
                            .font(.system(size: 15))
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
                    .font(.system(size: 12))
                    .foregroundStyle(YonababyColor.muted)
                if let due = HomeCopy.dueLine(board.dueDate) {
                    Text(due).font(.system(size: 14)).foregroundStyle(YonababyColor.ink)
                }
                Button("Detayları gör") {
                    shell.tab = .baby
                    Task { await baby.openWeek(week) }
                }
                .font(.system(size: 15, weight: .semibold))
                .foregroundStyle(YonababyColor.fuchsia)
                Button("Gebelik tarihini değiştir") { shell.prepareDateEdit() }
                    .font(.system(size: 15, weight: .semibold))
                    .foregroundStyle(YonababyColor.fuchsia)
                    .frame(minHeight: 44, alignment: .leading)
                Button("Doğum yaptım") { shell.openBirth(correcting: false) }
                    .font(.system(size: 15, weight: .semibold))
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
                        .font(.system(size: 18))
                        .foregroundStyle(YonababyColor.ink)
                    Button("Gebelik tarihi ekle") { shell.prepareDateEdit() }
                        .font(.system(size: 16, weight: .semibold))
                        .foregroundStyle(YonababyColor.deepFuchsia)
                        .frame(minHeight: 48, alignment: .leading)
                }
            }
        }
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
                .font(.system(size: 15, weight: .semibold))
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
                    .font(.system(size: 17, weight: .semibold))
                    .foregroundStyle(YonababyColor.ink)
                if let named {
                    Text("Bebeğim \(named) 💗")
                        .font(.system(size: 20, weight: .semibold))
                        .foregroundStyle(YonababyColor.ink)
                    if let line = HomeCopy.weekLine(week: board.week, day: board.day) {
                        Text(line).font(.system(size: 15)).foregroundStyle(YonababyColor.muted)
                    }
                    link("İsmi değiştir") { shell.openNames() }
                } else {
                    Text("Bebeğine bir isim vermek ister misin?")
                        .font(.system(size: 15))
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
            Task { await baby.openWeek(week) }
        } content: {
            if board.developmentFailed {
                EmptyView()
            } else if board.development.isEmpty {
                Text(HomeCopy.missingDevelopment).font(.body).foregroundStyle(YonababyColor.muted)
            } else {
                Text(board.development)
                    .font(.system(size: 15))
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
                    .font(.system(size: 18, weight: .semibold))
                    .foregroundStyle(YonababyColor.ink)
                if board.intentionFailed {
                    Text("Şu anda yüklenemiyor.").font(.system(size: 15)).foregroundStyle(YonababyColor.muted)
                    link("Tekrar dene") { Task { await shell.reloadHome() } }
                } else {
                    Text(board.intentionTitle)
                        .font(.system(size: 15))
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
                    .font(.system(size: 18, weight: .semibold))
                    .foregroundStyle(YonababyColor.ink)
                if board.dailyFailed {
                    Text("Şu anda yüklenemiyor.").font(.system(size: 15)).foregroundStyle(YonababyColor.muted)
                    link("Tekrar dene") { Task { await shell.reloadHome() } }
                } else {
                    Text(board.dailyTitle).font(.system(size: 17, weight: .semibold)).foregroundStyle(YonababyColor.ink)
                    if !board.dailySummary.isEmpty {
                        Text(board.dailySummary)
                            .font(.system(size: 15))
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
                            .font(.system(size: 17, weight: .semibold))
                            .foregroundStyle(YonababyColor.ink)
                        Spacer()
                        Text("›").font(.system(size: 18)).foregroundStyle(YonababyColor.muted)
                    }
                }
                .buttonStyle(.plain)
                Text("Bugün nasıl hissediyorsun?")
                    .font(.system(size: 15))
                    .foregroundStyle(YonababyColor.muted)
                if board.journalFailed {
                    Text("Şu anda yüklenemiyor.").font(.system(size: 15)).foregroundStyle(YonababyColor.muted)
                    link("Tekrar dene") { Task { await shell.reloadHome() } }
                } else if let title = board.journalTitle {
                    Text("Son anın")
                        .font(.system(size: 13, weight: .semibold))
                        .foregroundStyle(YonababyColor.spiritual)
                    Text(title).font(.system(size: 15)).foregroundStyle(YonababyColor.ink)
                    if let preview = board.journalPreview {
                        Text(preview).font(.system(size: 15)).foregroundStyle(YonababyColor.ink).lineLimit(3)
                    }
                }
                link("Bugününü yaz") { shell.openJournal() }
            }
        }
    }

    private func link(_ title: String, action: @escaping () -> Void) -> some View {
        Button(title, action: action)
            .font(.system(size: 15, weight: .semibold))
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
                Text(title).font(.system(size: 20, weight: .semibold)).foregroundStyle(YonababyColor.ink)
                if failed {
                    Text("Şu anda yüklenemiyor.").font(.system(size: 15)).foregroundStyle(YonababyColor.muted)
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
            Text(title).font(.title2.weight(.semibold)).foregroundStyle(YonababyColor.ink)
            Text(note).font(.body).foregroundStyle(YonababyColor.muted)
        }
        .frame(maxWidth: .infinity, maxHeight: .infinity, alignment: .topLeading)
        .padding(24)
        .background(YonababyColor.background)
    }
}
