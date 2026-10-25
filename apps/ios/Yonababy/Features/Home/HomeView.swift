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
                    ProgressView("Yükleniyor")
                        .frame(maxWidth: .infinity, minHeight: 120, alignment: .leading)
                }
                if let board = home.board {
                    let cards = homeCards(board)
                    ForEach(Array(cards.enumerated()), id: \.offset) { index, card in
                        card
                        if shell.ads.showsNative(after: index + 1, placement: "home") {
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
                Text("Bugün de birlikte büyüyoruz.")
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
            .accessibilityLabel("Bildirimler")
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
                Button("Gebelik tarihi ekle") { shell.prepareDateEdit() }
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
                Text("Gebelik yolculuğum")
                    .font(YonababyFont.sectionTitle)
                    .foregroundStyle(YonababyColor.watchInk)
                    .lineLimit(1)
                Spacer(minLength: 8)
                if let trimester = board.trimester, (1...3).contains(trimester) {
                    Text("\(trimester). trimester")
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
                Text("Yolculuğun ilerlemesi")
                    .font(YonababyFont.caption)
                    .foregroundStyle(YonababyColor.watchMuted)
                    .lineLimit(1)
                Spacer(minLength: 8)
                if let left = board.daysRemaining {
                    Text("\(left) gün kaldı")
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
            .accessibilityLabel("Takvim ilerlemesi. Tıbbi bir ölçü değildir.")
            Text("Takvim ilerlemesi. Tıbbi bir ölçü değildir.")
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
                    Text("Bu haftayı keşfet")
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
            .accessibilityLabel("Bu haftayı keşfet")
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
                Text("\(week)")
                    .font(YonababyFont.weekNumber)
                    .foregroundStyle(YonababyColor.watchInk)
                Text("hafta")
                    .font(YonababyFont.cardTitle)
                    .foregroundStyle(YonababyColor.watchInk)
                    .padding(.bottom, 6)
            }
            if day > 0 {
                Text("+ \(day) gün")
                    .font(YonababyFont.bodySmall)
                    .foregroundStyle(YonababyColor.watchMuted)
            }
            if let due = compactDue(due) {
                Text("Tahmini doğum: \(due)")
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
        .accessibilityLabel("\(week). hafta gelişim çizimi")
    }

    private func discoveryBlock(_ board: HomeBoard) -> some View {
        VStack(alignment: .leading, spacing: 8) {
            HStack(spacing: 6) {
                Image(systemName: "sparkle")
                    .font(.system(size: 14))
                    .foregroundStyle(YonababyColor.fuchsia)
                Text("Bugünün küçük keşfi")
                    .font(YonababyFont.cardTitle)
                    .foregroundStyle(YonababyColor.ink)
                    .lineLimit(2)
            }
            if board.dailyFailed {
                Text("Şu anda yüklenemiyor.")
                    .font(YonababyFont.body)
                    .foregroundStyle(YonababyColor.muted)
                Button("Tekrar dene") { Task { await shell.reloadHome() } }
                    .font(YonababyFont.button)
                    .foregroundStyle(YonababyColor.deepFuchsia)
                    .frame(minHeight: 48, alignment: .leading)
            } else {
                VStack(alignment: .leading, spacing: 6) {
                    if let week = board.week {
                        Text("\(week). hafta")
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
            Text("Bugün ne yapmak istersin?")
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
                    .accessibilityLabel("\(tile.title). \(tile.note)")
                }
            }
        }
    }

    private func actionTiles(_ board: HomeBoard) -> [(title: String, note: String, symbol: String, action: () -> Void)] {
        var tiles: [(title: String, note: String, symbol: String, action: () -> Void)] = [
            ("Yaklaşan Kontroller", "Hekimin planladığı tahlil ve muayeneler", "calendar", { shell.openPrenatal() }),
            ("Doğum Çantam", "Anne, bebek, belge ve refakatçi", "list.bullet", { shell.openBag() }),
            ("Bugününü yaz", "Bir anı bırak", "square.and.pencil", { shell.openJournal() }),
        ]
        if board.spiritEnabled {
            tiles.append(("Manevi yolculuk", "Niyet ve dua", "heart", { shell.tab = .spirit }))
        }
        tiles.append(("Topluluk", "Annelerle paylaş", "person", { shell.tab = .community }))
        tiles.append(("Bebek isimleri", "İsimleri keşfet", "star", { shell.openNames() }))
        return tiles
    }

    private func compactDue(_ iso: String?) -> String? {
        guard let iso, !iso.isEmpty else { return nil }
        let parts = iso.split(separator: "-")
        guard parts.count == 3, let day = Int(parts[2]), let month = Int(parts[1]), let year = Int(parts[0]),
              (1...12).contains(month) else { return iso }
        let names = ["Ocak", "Şubat", "Mart", "Nisan", "Mayıs", "Haziran", "Temmuz", "Ağustos", "Eylül", "Ekim", "Kasım", "Aralık"]
        var calendar = Calendar(identifier: .gregorian)
        calendar.timeZone = TimeZone(identifier: "Europe/Istanbul") ?? .current
        let todayYear = calendar.component(.year, from: Date())
        if year == todayYear { return "\(day) \(names[month - 1])" }
        return "\(day) \(names[month - 1]) \(year)"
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
