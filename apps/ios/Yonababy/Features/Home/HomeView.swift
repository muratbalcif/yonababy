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
                    today(board)
                    // Sunucudaki yerleşim 1 ise reklam yazılardan önce, daha büyükse sonra durur; 0 kapatır.
                    if shell.ads.showsNative(after: 1, placement: "home") { nativeAd }
                    let articles = HomeCopy.articles(shell.guideScreen.suggested)
                    if !articles.isEmpty {
                        PersonalizedArticlesSection(
                            cards: articles,
                            onOpen: { shell.openGuide($0) },
                            onSave: { slug in Task { await shell.guideScreen.toggleSuggested(slug) } }
                        )
                    }
                    if (2...6).contains(where: { shell.ads.showsNative(after: $0, placement: "home") }) { nativeAd }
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

    private var nativeAd: some View {
        NativeAdSlot(unitID: shell.ads.nativeUnitID(for: "home"), visible: shell.ads.nativeVisible, placement: "home")
    }

    /// Haftanın özeti ve günün önerisi tek kartta, satır satır durur.
    @ViewBuilder
    private func today(_ board: HomeBoard) -> some View {
        let week = board.growthEnabled && board.status != "born" ? board.week : nil
        let hasDaily = board.dailyFailed || !board.dailyTitle.isEmpty
        if week != nil || hasDaily {
            VStack(alignment: .leading, spacing: 12) {
                Text(L10n.homeBugunIcin)
                    .font(YonababyFont.homeSection)
                    .foregroundStyle(YonababyColor.homeText)
                    .accessibilityAddTraits(.isHeader)
                VStack(alignment: .leading, spacing: 0) {
                    if let week {
                        if board.developmentFailed {
                            retry
                        } else {
                            // Satır en fazla iki satır metin gösterir; yayımlanmış kısa özet önceliklidir.
                            let text = board.weekPage?.content?.summary?.nilIfEmpty ?? board.development.nilIfEmpty ?? HomeCopy.missingDevelopment
                            HomeRow(icon: Image(systemName: "heart"), tint: YonababyColor.homeHealth, title: L10n.homeHaftaGelisimi(String(week)), note: text) { openWeek(week) }
                        }
                    }
                    if week != nil, hasDaily { RowDivider() }
                    if board.dailyFailed {
                        retry
                    } else if !board.dailyTitle.isEmpty {
                        // iOS'ta günlük yazının ayrı ekranı yok; satır bu yüzden dokunulabilir görünmez.
                        HomeRow(icon: Image(systemName: "sparkles"), title: L10n.homeBugununOnerisi, note: board.dailyTitle)
                    }
                }
                .homeSurface(radius: 18)
            }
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
        .padding(.horizontal, 16)
        .padding(.top, 12)
    }

    /// Manevi ve Topluluk alt menüde durduğu için burada tekrarlanmaz. iOS'ta hatırlatma ekranı yoktur.
    private func quickActions(_ board: HomeBoard) -> [QuickAction] {
        [
            QuickAction(title: L10n.homeviewYaklasanKontroller, icon: Image(systemName: "calendar"), tint: YonababyColor.homeCalendar, wash: YonababyColor.homeSurfaceLavender) { shell.openPrenatal() },
            QuickAction(title: L10n.hospitalbagviewDogumCantam, icon: Image(systemName: "checklist"), tint: YonababyColor.homeBag, wash: YonababyColor.homeSurfaceBlue) { shell.openBag() },
            QuickAction(title: L10n.settingsviewAniDefterim, icon: Image(systemName: "book.closed"), tint: YonababyColor.homeHealth, wash: YonababyColor.homeSurfacePink) { shell.openJournal() },
            QuickAction(title: L10n.homeviewBebekIsimleri, icon: Image(systemName: "heart"), tint: YonababyColor.homeSpirit, wash: YonababyColor.homeSurfaceGreen) { shell.openNames() },
        ]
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
