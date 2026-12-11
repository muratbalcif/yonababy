import SwiftUI

struct SpiritualJourneyView: View {
    @Bindable var spirit: SpiritualJourneyViewModel
    @Bindable var shell: AppModel
    @Environment(\.scenePhase) private var scenePhase
    @Environment(\.accessibilityReduceMotion) private var reduceMotion
    @State private var unread = 0
    @State private var path: [String] = []

    var body: some View {
        NavigationStack(path: $path) {
            journey
                .navigationDestination(for: String.self) { id in
                    SpiritDetailView(contentId: id, spirit: spirit) { next in
                        openDetail(next)
                    }
                }
        }
    }

    private var journey: some View {
        ScrollViewReader { proxy in
            ScrollView {
                VStack(alignment: .leading, spacing: 20) {
                    VStack(alignment: .leading, spacing: 8) {
                        HomeHeader(unread: unread, onNotifications: { shell.inboxOpen = true }, onProfile: { shell.tab = .profile })
                        SpiritHeroSection(pill: weekPill)
                        QuickActionsSection(items: quickActions(proxy))
                    }
                    dailyContent
                    // Sunucudaki yerleşim 0 ise kapalıdır; reklam günlük içeriğin arasına girmez.
                    if spirit.page != nil, (1...6).contains(where: { shell.ads.showsNative(after: $0, placement: "spiritual") }) {
                        NativeAdSlot(unitID: shell.ads.nativeUnitID(for: "spiritual"), visible: shell.ads.nativeVisible, placement: "spiritual")
                    }
                    SpiritLibrarySection(
                        savedCount: spirit.savedIds.count,
                        onSaved: { Task { await spirit.openFavorites() } },
                        onCounter: { shell.dhikrOpen = true }
                    )
                }
                .padding(16)
                .containerRelativeFrame(.horizontal, alignment: .leading)
            }
            .scrollIndicators(.hidden)
        }
        .background(
            LinearGradient(colors: [YonababyColor.homeSurfacePink, YonababyColor.homeBackground], startPoint: .top, endPoint: .center)
                .ignoresSafeArea()
        )
        .toolbar(.hidden, for: .navigationBar)
        .task {
            await shell.loadSpirit()
            while !Task.isCancelled {
                try? await Task.sleep(nanoseconds: IstanbulDay.nanosUntilNextDay())
                if Task.isCancelled { break }
                await shell.loadSpirit()
            }
        }
        .task(id: "\(shell.session?.userId ?? "")-\(shell.inboxOpen)") {
            guard let userId = shell.session?.userId else {
                unread = 0
                return
            }
            shell.dhikrScreen.bind(userId: userId)
            guard !shell.inboxOpen else { return }
            unread = (try? await shell.settings.unreadCount()) ?? unread
        }
        .onChange(of: scenePhase) { _, phase in
            if phase == .active {
                Task { await shell.loadSpirit() }
            }
        }
        .sheet(isPresented: $spirit.favoritesOpen) {
            SpiritFavoritesSheet(spirit: spirit)
        }
    }

    private var weekPill: String? {
        if shell.board?.status == "born" { return L10n.spiritDogumSonrasi }
        let week = shell.board?.week ?? spirit.page?.week
        guard let week else { return nil }
        if let day = shell.board?.day {
            return L10n.spiritualjourneyviewHaftaGun(String(describing: week), String(describing: day))
        }
        return L10n.babyviewHaftab922ed(String(describing: week))
    }

    /// Bugünün kaydını açar; kayıt yoksa ilgili karta kaydırır.
    private func quickActions(_ proxy: ScrollViewProxy) -> [QuickAction] {
        func action(_ title: String, _ role: String, _ run: @escaping () -> Void) -> QuickAction {
            let style = SpiritStyle.of(role)
            return QuickAction(title: title, icon: style.icon, tint: style.tint, wash: style.wash, action: run)
        }
        func open(_ role: String) {
            if let id = card(role)?.id {
                openDetail(id)
            } else {
                withAnimation(reduceMotion ? nil : .easeInOut(duration: 0.25)) { proxy.scrollTo(role, anchor: .center) }
            }
        }
        return [
            action(L10n.spiritualjourneymodelsAyet, "reading") { open("reading") },
            action(L10n.spiritualjourneymodelsDua, "prayer") { open("prayer") },
            action(L10n.spiritDusun, "reflection") { open("reflection") },
            action(L10n.spiritualjourneymodelsZikir, "dhikr") { shell.dhikrOpen = true },
        ]
    }

    private var dailyContent: some View {
        VStack(alignment: .leading, spacing: 10) {
            HStack(spacing: 8) {
                Image(systemName: "calendar").font(.system(size: 18)).foregroundStyle(YonababyColor.homePrimary).accessibilityHidden(true)
                Text(L10n.spiritBugununIcerikleri)
                    .font(YonababyFont.homeSection)
                    .foregroundStyle(YonababyColor.homeText)
                    .accessibilityAddTraits(.isHeader)
            }
            if let message = spirit.refreshNotice ?? (spirit.page == nil ? nil : spirit.favoritesNotice?.nilIfEmpty) {
                Text(message).font(YonababyFont.bodySmall).foregroundStyle(YonababyColor.error)
            }
            if spirit.page != nil {
                ForEach(SpiritualJourneyCopy.homeStops(spirit.stops)) { stop in
                    let card = card(stop.id)
                    SpiritContentCard(
                        stop: stop,
                        card: card,
                        saved: card.map { spirit.savedIds.contains($0.id) } ?? false,
                        refreshing: spirit.refreshing.contains(stop.id),
                        session: shell.dhikrScreen.saved.session,
                        onRefresh: { Task { await spirit.refresh(role: stop.id) } },
                        onFavorite: { id in Task { await spirit.toggleFavorite(id) } },
                        onOpen: {
                            if stop.id == "dhikr" { shell.dhikrOpen = true } else if let card { openDetail(card.id) }
                        }
                    )
                    .id(stop.id)
                }
            } else if let notice = spirit.notice {
                VStack(alignment: .leading, spacing: 4) {
                    Text(notice).font(YonababyFont.cardTitle).foregroundStyle(YonababyColor.homeText)
                    HomeLink(title: L10n.homeviewTekrarDene) {
                        guard let userId = shell.session?.userId else { return }
                        Task { await spirit.retry(userId: userId) }
                    }
                }
                .padding(16)
                .frame(maxWidth: .infinity, alignment: .leading)
                .homeSurface(radius: 22)
            } else {
                HomeSkeleton()
            }
        }
    }

    private func card(_ role: String) -> SpiritCard? {
        switch role {
        case "intention": spirit.page?.intention
        case "prayer": spirit.page?.prayer
        case "reading": spirit.page?.reading
        case "reflection": spirit.page?.reflection
        case "dhikr": spirit.page?.dhikr
        default: nil
        }
    }

    private func openDetail(_ id: String) {
        guard path.last != id else { return }
        path.append(id)
    }
}
