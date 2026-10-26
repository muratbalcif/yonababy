import SwiftUI

struct HomeView: View {
    @Bindable var home: HomeViewModel
    @Bindable var baby: BabyViewModel
    @Bindable var shell: AppModel

    var body: some View {
        ScrollView {
            VStack(alignment: .leading, spacing: 20) {
                mast
                if home.busy && home.board == nil {
                    ProgressView(L10n.homeviewYukleniyor)
                        .frame(maxWidth: .infinity, minHeight: 120, alignment: .leading)
                }
                if let board = home.board {
                    let cards = homeCards(board)
                    ForEach(Array(cards.enumerated()), id: \.offset) { index, card in
                        card
                        if shell.ads.showsNative(after: index + 1, placement: "home") {
                            NativeAdSlot(unitID: shell.ads.nativeUnitID(for: "home"), visible: shell.ads.nativeVisible, placement: "home")
                        }
                    }
                }
                if home.board == nil, let notice = home.notice ?? shell.notice {
                    Text(notice)
                        .foregroundStyle(YonababyColor.error)
                        .font(YonababyFont.body)
                    SecondaryButton(title: L10n.homeviewTekrarDene, enabled: !home.busy && !shell.busy) {
                        Task { await shell.loadHome() }
                    }
                }
            }
            .padding(16)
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

    private var mast: some View {
        HStack(alignment: .center, spacing: 8) {
            VStack(alignment: .leading, spacing: 2) {
                Text(home.headline(displayName: shell.session?.displayName))
                    .font(YonababyFont.sectionTitle)
                    .foregroundStyle(YonababyColor.ink)
                    .lineLimit(2)
                    .accessibilityAddTraits(.isHeader)
                Text(L10n.homeviewBugunDeBirlikteBuyuyoruz)
                    .font(YonababyFont.bodySmall)
                    .foregroundStyle(YonababyColor.muted)
                    .lineLimit(2)
            }
            Spacer(minLength: 8)
            Button { shell.inboxOpen = true } label: {
                Image(systemName: "bell")
                    .font(.system(size: 18, weight: .regular))
                    .foregroundStyle(YonababyColor.fuchsia)
                    .frame(width: 42, height: 42)
                    .background(YonababyColor.discovery)
                    .clipShape(Circle())
                    .frame(width: 48, height: 48)
            }
            .buttonStyle(.plain)
            .accessibilityLabel(L10n.yonababyappBildirimler)
        }
        .padding(.top, 24)
    }

    private func homeCards(_ board: HomeBoard) -> [AnyView] {
        var cards: [AnyView] = [AnyView(journeyCard(board))]
        if board.dailyFailed || !board.dailyTitle.isEmpty {
            cards.append(AnyView(discoveryBlock(board)))
        }
        cards.append(AnyView(actionsBlock(board)))
        return cards
    }

    @ViewBuilder
    private func journeyCard(_ board: HomeBoard) -> some View {
        if board.status == "born" {
            PostpartumCard(
                babyName: board.babyName,
                birthDate: board.birthDate,
                onStory: { shell.openStory() },
                onCorrect: { shell.openBirth(correcting: true) },
                onUndo: { shell.undoBirthConfirm = true }
            )
        } else if let week = board.week, board.day != nil {
            hero(board, week: week)
        } else {
            VStack(alignment: .leading, spacing: 8) {
                Text(board.message?.nilIfEmpty ?? HomeCopy.missingPregnancy)
                    .font(YonababyFont.bodyLarge)
                    .foregroundStyle(YonababyColor.ink)
                Button(L10n.homeviewGebelikTarihiEkle) { shell.prepareDateEdit() }
                    .font(YonababyFont.cardTitle)
                    .foregroundStyle(YonababyColor.deepFuchsia)
                    .frame(minHeight: 48, alignment: .leading)
            }
            .padding(20)
            .frame(maxWidth: .infinity, alignment: .leading)
            .background(YonababyColor.white)
            .clipShape(RoundedRectangle(cornerRadius: 24))
            .overlay(RoundedRectangle(cornerRadius: 24).stroke(YonababyColor.border, lineWidth: 1))
        }
    }

    private func hero(_ board: HomeBoard, week: Int) -> some View {
        let day = board.day ?? 0
        let progress = HomeCopy.gestationShare(week: week, day: day)
        let artSide: CGFloat = 116
        return VStack(alignment: .leading, spacing: 8) {
            HStack(spacing: 6) {
                Image(systemName: "heart.fill")
                    .font(.system(size: 14))
                    .foregroundStyle(YonababyColor.fuchsia)
                Text(L10n.homeviewGebelikYolculugum)
                    .font(YonababyFont.sectionTitle)
                    .foregroundStyle(YonababyColor.watchInk)
                    .lineLimit(1)
                Spacer(minLength: 8)
                if let trimester = board.trimester, (1...3).contains(trimester) {
                    Text(L10n.homeviewTrimester(String(describing: trimester)))
                        .font(YonababyFont.badge)
                        .foregroundStyle(YonababyColor.fuchsia)
                        .lineLimit(1)
                }
            }
            ViewThatFits(in: .horizontal) {
                HStack(alignment: .center, spacing: 8) {
                    weekFacts(week: week, day: day, due: board.dueDate)
                    weekArt(week: week, side: artSide)
                }
                VStack(alignment: .leading, spacing: 8) {
                    weekFacts(week: week, day: day, due: board.dueDate)
                    weekArt(week: week, side: 110)
                }
            }
            HStack {
                Text(L10n.homeviewYolculugunIlerlemesi)
                    .font(YonababyFont.caption)
                    .foregroundStyle(YonababyColor.watchMuted)
                    .lineLimit(1)
                Spacer(minLength: 8)
                if let left = board.daysRemaining {
                    Text(L10n.homeviewGunKaldi(String(describing: left)))
                        .font(YonababyFont.button)
                        .foregroundStyle(YonababyColor.watchInk)
                        .lineLimit(1)
                }
            }
            GeometryReader { geo in
                ZStack(alignment: .leading) {
                    Capsule().fill(YonababyColor.fuchsiaWash)
                    Capsule().fill(YonababyColor.fuchsia).frame(width: geo.size.width * progress)
                }
            }
            .frame(height: 6)
            .accessibilityLabel(L10n.homeviewTakvimIlerlemesiTibbiBirOlcuDegildir)
            Text(L10n.homeviewTakvimIlerlemesiTibbiBirOlcuDegildir)
                .font(YonababyFont.caption)
                .foregroundStyle(YonababyColor.watchMuted)
                .lineLimit(2)
            Button {
                shell.tab = .baby
                baby.accountId = shell.session?.userId ?? ""
                Task { await baby.openWeek(week) }
            } label: {
                HStack(spacing: 8) {
                    Image(systemName: "heart")
                        .font(.system(size: 16))
                    Text(L10n.homeviewBuHaftayiKesfet)
                        .font(YonababyFont.button)
                        .lineLimit(1)
                    Spacer(minLength: 8)
                    Image(systemName: "chevron.right")
                        .font(.system(size: 14, weight: .semibold))
                }
                .foregroundStyle(YonababyColor.fuchsia)
                .padding(.horizontal, 12)
                .frame(maxWidth: .infinity, minHeight: 48)
                .background(YonababyColor.fuchsiaWash)
                .clipShape(RoundedRectangle(cornerRadius: 14))
            }
            .buttonStyle(.plain)
            .accessibilityLabel(L10n.homeviewBuHaftayiKesfet)
        }
        .padding(16)
        .frame(maxWidth: .infinity, alignment: .leading)
        .background(YonababyColor.white)
        .clipShape(RoundedRectangle(cornerRadius: 24))
        .overlay(RoundedRectangle(cornerRadius: 24).stroke(YonababyColor.border, lineWidth: 1))
    }

    private func weekFacts(week: Int, day: Int, due: String?) -> some View {
        VStack(alignment: .leading, spacing: 0) {
            HStack(alignment: .bottom, spacing: 6) {
                Text(L10n.commonNumber(String(describing: week)))
                    .font(YonababyFont.weekNumber)
                    .foregroundStyle(YonababyColor.watchInk)
                Text(L10n.homeviewHafta)
                    .font(YonababyFont.cardTitle)
                    .foregroundStyle(YonababyColor.watchInk)
                    .padding(.bottom, 6)
            }
            if day > 0 {
                Text(L10n.homeviewGun(String(describing: day)))
                    .font(YonababyFont.bodySmall)
                    .foregroundStyle(YonababyColor.watchMuted)
            }
            if let due = compactDue(due) {
                Text(L10n.homeviewTahminiDogum(String(describing: due)))
                    .font(YonababyFont.bodySmall)
                    .foregroundStyle(YonababyColor.watchInk)
                    .lineLimit(1)
                    .padding(.top, 2)
            }
        }
        .frame(maxWidth: .infinity, alignment: .leading)
    }

    private func weekArt(week: Int, side: CGFloat) -> some View {
        ZStack {
            RoundedRectangle(cornerRadius: 16).fill(YonababyColor.fuchsiaWash)
            if let art = YonababyArt.image("week_baby_\(week)") {
                Image(uiImage: art)
                    .resizable()
                    .scaledToFill()
                    .frame(width: side, height: side)
                    .clipped()
            }
        }
        .frame(width: side, height: side)
        .clipShape(RoundedRectangle(cornerRadius: 16))
        .accessibilityLabel(L10n.homeviewHaftaGelisimCizimi(String(describing: week)))
    }

    private func discoveryBlock(_ board: HomeBoard) -> some View {
        VStack(alignment: .leading, spacing: 8) {
            HStack(spacing: 6) {
                Image(systemName: "sparkle")
                    .font(.system(size: 14))
                    .foregroundStyle(YonababyColor.fuchsia)
                Text(L10n.homeviewBugununKucukKesfi)
                    .font(YonababyFont.cardTitle)
                    .foregroundStyle(YonababyColor.ink)
                    .lineLimit(2)
            }
            if board.dailyFailed {
                Text(L10n.homeviewSuAndaYuklenemiyor)
                    .font(YonababyFont.body)
                    .foregroundStyle(YonababyColor.muted)
                Button(L10n.homeviewTekrarDene) { Task { await shell.reloadHome() } }
                    .font(YonababyFont.button)
                    .foregroundStyle(YonababyColor.deepFuchsia)
                    .frame(minHeight: 48, alignment: .leading)
            } else {
                VStack(alignment: .leading, spacing: 6) {
                    if let week = board.week {
                        Text(L10n.homeviewHaftad56d40(String(describing: week)))
                            .font(YonababyFont.bodySmall)
                            .foregroundStyle(YonababyColor.watchMuted)
                    }
                    Text(board.dailyTitle)
                        .font(YonababyFont.cardTitle)
                        .foregroundStyle(YonababyColor.watchInk)
                        .lineLimit(2)
                    if !board.dailySummary.isEmpty {
                        Text(board.dailySummary)
                            .font(YonababyFont.bodySmall)
                            .foregroundStyle(YonababyColor.watchMuted)
                            .lineLimit(2)
                    }
                }
                .padding(16)
                .frame(maxWidth: .infinity, alignment: .leading)
                .background(YonababyColor.discovery)
                .clipShape(RoundedRectangle(cornerRadius: 16))
            }
        }
    }

    private func actionsBlock(_ board: HomeBoard) -> some View {
        let tiles = actionTiles(board)
        return VStack(alignment: .leading, spacing: 8) {
            Text(L10n.homeviewBugunNeYapmakIstersin)
                .font(YonababyFont.sectionTitle)
                .foregroundStyle(YonababyColor.ink)
                .lineLimit(2)
            LazyVGrid(columns: [GridItem(.flexible(), spacing: 8), GridItem(.flexible(), spacing: 8)], spacing: 8) {
                ForEach(Array(tiles.enumerated()), id: \.offset) { _, tile in
                    Button(action: tile.action) {
                        VStack(alignment: .leading, spacing: 6) {
                            HStack {
                                Image(systemName: tile.symbol)
                                    .font(.system(size: 16))
                                    .foregroundStyle(YonababyColor.fuchsia)
                                    .frame(width: 32, height: 32)
                                    .background(YonababyColor.fuchsiaWash)
                                    .clipShape(Circle())
                                Spacer(minLength: 4)
                                Image(systemName: "chevron.right")
                                    .font(.system(size: 12, weight: .semibold))
                                    .foregroundStyle(YonababyColor.watchMuted)
                            }
                            Text(tile.title)
                                .font(YonababyFont.cardTitle)
                                .foregroundStyle(YonababyColor.watchInk)
                                .lineLimit(2)
                                .multilineTextAlignment(.leading)
                            Text(tile.note)
                                .font(YonababyFont.caption)
                                .foregroundStyle(YonababyColor.watchMuted)
                                .lineLimit(2)
                                .multilineTextAlignment(.leading)
                        }
                        .padding(12)
                        .frame(maxWidth: .infinity, minHeight: 112, alignment: .topLeading)
                        .background(YonababyColor.white)
                        .clipShape(RoundedRectangle(cornerRadius: 20))
                        .overlay(RoundedRectangle(cornerRadius: 20).stroke(YonababyColor.border, lineWidth: 1))
                    }
                    .buttonStyle(.plain)
                    .accessibilityLabel(L10n.homeviewFormattedValue(String(describing: tile.title), String(describing: tile.note)))
                }
            }
        }
    }

    private func actionTiles(_ board: HomeBoard) -> [(title: String, note: String, symbol: String, action: () -> Void)] {
        var tiles: [(title: String, note: String, symbol: String, action: () -> Void)] = [
            (L10n.homeviewYaklasanKontroller, L10n.homeviewHekiminPlanladigiTahlilVeMuayeneler, "calendar", { shell.openPrenatal() }),
            (L10n.hospitalbagviewDogumCantam, L10n.homeviewAnneBebekBelgeVeRefakatci, "list.bullet", { shell.openBag() }),
            (L10n.settingsviewAniDefterim, L10n.babyworldviewTumAnilariGor, "book.closed", { shell.openJournal() }),
        ]
        if board.spiritEnabled {
            tiles.append((L10n.homeviewManeviYolculuk, L10n.homeviewNiyetVeDua, "heart", { shell.tab = .spirit }))
        }
        tiles.append((L10n.yonababyappTopluluk, L10n.homeviewAnnelerlePaylas, "person", { shell.tab = .community }))
        tiles.append((L10n.homeviewBebekIsimleri, L10n.homeviewIsimleriKesfet, "star", { shell.openNames() }))
        return tiles
    }

    private func compactDue(_ iso: String?) -> String? {
        guard let iso, !iso.isEmpty else { return nil }
        let parts = iso.split(separator: "-")
        guard parts.count == 3, let day = Int(parts[2]), let month = Int(parts[1]), let year = Int(parts[0]),
              (1...12).contains(month) else { return iso }
        let names = [L10n.homeviewOcak, L10n.homeviewSubat, L10n.homeviewMart, L10n.homeviewNisan, L10n.homeviewMayis, L10n.homeviewHaziran, L10n.homeviewTemmuz, L10n.homeviewAgustos, L10n.homeviewEylul, L10n.homeviewEkim, L10n.homeviewKasim, L10n.homeviewAralik]
        var calendar = Calendar(identifier: .gregorian)
        calendar.timeZone = TimeZone(identifier: "Europe/Istanbul") ?? .current
        let todayYear = calendar.component(.year, from: Date())
        if year == todayYear { return L10n.homeviewFormattedValue8d677d(String(describing: day), String(describing: names[month - 1])) }
        return L10n.homeviewFormattedValue974b44(String(describing: day), String(describing: names[month - 1]), String(describing: year))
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
