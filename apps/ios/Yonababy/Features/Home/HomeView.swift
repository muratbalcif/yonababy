import SwiftUI

struct HomeView: View {
    @Bindable var home: HomeViewModel
    @Bindable var baby: BabyViewModel
    @Bindable var shell: AppModel
    @State private var unread = 0

    var body: some View {
        ScrollView {
            VStack(alignment: .leading, spacing: 20) {
                HomeHeader(unread: unread, onNotifications: { shell.inboxOpen = true }, onProfile: { shell.tab = .profile })
                PersonalizedGreeting(hello: home.headline(displayName: greetingName))
                if home.busy && home.board == nil {
                    HomeSkeleton()
                }
                if let board = home.board {
                    journeyCard(board)
                    QuickActionsSection(items: quickActions(board))
                    let cards = contentCards(board)
                    // Reklam sırası yalnız hızlı erişimden sonraki içerikte sayılır.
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
        .background(
            LinearGradient(colors: [YonababyColor.homeSurfacePink, YonababyColor.homeBackground], startPoint: .top, endPoint: .center)
                .ignoresSafeArea()
        )
        .task {
            await shell.loadHome()
            while !Task.isCancelled {
                try? await Task.sleep(nanoseconds: IstanbulDay.nanosUntilNextDay())
                if Task.isCancelled { break }
                await shell.refreshHomeForWatch()
            }
        }
        .task(id: shell.session?.userId) {
            guard shell.session != nil else { return }
            await shell.guideScreen.loadSuggested()
        }
        .task(id: UnreadKey(user: shell.session?.userId, inbox: shell.inboxOpen)) {
            guard !shell.inboxOpen, shell.session != nil else {
                if shell.session == nil { unread = 0 }
                return
            }
            unread = (try? await shell.settings.unreadCount()) ?? unread
        }
    }

    private var greetingName: String {
        guard let name = shell.session?.displayName?.nilIfEmpty, name != "Misafir" else { return L10n.homeAnne }
        return name
    }

    private func openWeek(_ week: Int) {
        shell.tab = .baby
        baby.accountId = shell.session?.userId ?? ""
        Task { await baby.openWeek(week) }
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
        } else if let week = board.week, let day = board.day {
            PregnancyHeroCard(
                week: week,
                day: day,
                trimester: board.trimester,
                dueDate: HomeCopy.dueDate(board.dueDate),
                daysRemaining: board.daysRemaining,
                onOpen: { openWeek(week) }
            )
        } else {
            VStack(alignment: .leading, spacing: 8) {
                Text(board.message?.nilIfEmpty ?? HomeCopy.missingPregnancy)
                    .font(YonababyFont.bodyLarge)
                    .foregroundStyle(YonababyColor.homeText)
                Button(L10n.homeviewGebelikTarihiEkle) { shell.prepareDateEdit() }
                    .font(YonababyFont.cardTitle)
                    .foregroundStyle(YonababyColor.homePrimary)
                    .frame(minHeight: 48, alignment: .leading)
            }
            .padding(16)
            .frame(maxWidth: .infinity, alignment: .leading)
            .homeSurface(radius: 26)
        }
    }

    private func contentCards(_ board: HomeBoard) -> [AnyView] {
        var cards: [AnyView] = []
        if board.growthEnabled, board.status != "born", let week = board.week {
            if board.developmentFailed {
                cards.append(AnyView(retry))
            } else {
                // Kart en fazla iki satır gösterir; yayımlanmış kısa özet varsa o önceliklidir.
                let text = board.weekPage?.content?.summary?.nilIfEmpty ?? board.development.nilIfEmpty ?? HomeCopy.missingDevelopment
                cards.append(AnyView(WeeklyDevelopmentCard(week: week, text: text, onOpen: { openWeek(week) })))
            }
        }
        let articles = HomeCopy.articles(shell.guideScreen.suggested)
        if !articles.isEmpty {
            cards.append(AnyView(PersonalizedArticlesSection(
                cards: articles,
                onOpen: { shell.openGuide($0) },
                onSave: { slug in Task { await shell.guideScreen.toggleSuggested(slug) } }
            )))
        }
        cards.append(AnyView(daily(board)))
        return cards
    }

    private func daily(_ board: HomeBoard) -> some View {
        VStack(alignment: .leading, spacing: 12) {
            Text(L10n.homeBugunIcin)
                .font(YonababyFont.homeSection)
                .foregroundStyle(YonababyColor.homeText)
                .accessibilityAddTraits(.isHeader)
            if board.dailyFailed {
                retry
            } else if !board.dailyTitle.isEmpty {
                DailySuggestionCard(title: board.dailyTitle, summary: board.dailySummary)
            }
            QuickActionsSection(items: shortcuts(board))
        }
    }

    private var retry: some View {
        VStack(alignment: .leading, spacing: 0) {
            Text(L10n.homeviewSuAndaYuklenemiyor)
                .font(YonababyFont.body)
                .foregroundStyle(YonababyColor.homeTextSecondary)
            Button(L10n.homeviewTekrarDene) { Task { await shell.reloadHome() } }
                .font(YonababyFont.button)
                .foregroundStyle(YonababyColor.homePrimary)
                .frame(minHeight: 48, alignment: .leading)
        }
    }

    private var journal: QuickAction {
        QuickAction(title: L10n.settingsviewAniDefterim, icon: Image(systemName: "book.closed"), tint: YonababyColor.homeHealth, wash: YonababyColor.homeSurfacePink) { shell.openJournal() }
    }

    private var community: QuickAction {
        QuickAction(title: L10n.yonababyappTopluluk, icon: Image(systemName: "person.2"), tint: YonababyColor.homeBag, wash: YonababyColor.homeSurfaceBlue) { shell.tab = .community }
    }

    /// iOS'ta hatırlatma ekranı yok; sağlık kutusu yerine çalışan anı defteri durur.
    private func quickActions(_ board: HomeBoard) -> [QuickAction] {
        [
            QuickAction(title: L10n.homeviewYaklasanKontroller, icon: Image(systemName: "calendar"), tint: YonababyColor.homeCalendar, wash: YonababyColor.homeSurfaceLavender) { shell.openPrenatal() },
            journal,
            QuickAction(title: L10n.hospitalbagviewDogumCantam, icon: Image(systemName: "checklist"), tint: YonababyColor.homeBag, wash: YonababyColor.homeSurfaceBlue) { shell.openBag() },
            board.spiritEnabled
                ? QuickAction(title: L10n.homeviewManeviYolculuk, icon: Image("HomeDua"), tint: YonababyColor.homeSpirit, wash: YonababyColor.homeSurfaceGreen) { shell.tab = .spirit }
                : community,
        ]
    }

    private func shortcuts(_ board: HomeBoard) -> [QuickAction] {
        let names = QuickAction(title: L10n.homeviewBebekIsimleri, icon: Image(systemName: "heart"), tint: YonababyColor.homeCalendar, wash: YonababyColor.homeSurfaceLavender) { shell.openNames() }
        return board.spiritEnabled ? [names, community] : [names]
    }
}

private struct UnreadKey: Equatable {
    var user: String?
    var inbox: Bool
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
