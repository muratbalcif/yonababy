import SwiftUI

struct SpiritualJourneyView: View {
    @Bindable var spirit: SpiritualJourneyViewModel
    @Bindable var shell: AppModel
    @Environment(\.scenePhase) private var scenePhase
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
        ScrollView {
                VStack(alignment: .leading, spacing: 20) {
                    VStack(alignment: .leading, spacing: 8) {
                        HomeHeader(unread: unread, onNotifications: { shell.inboxOpen = true }, onProfile: { shell.tab = .profile })
                        SpiritHeroSection(pill: weekPill)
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

    private var dailyContent: some View {
        VStack(alignment: .leading, spacing: 10) {
            Text(L10n.spiritBugununIcerikleri)
                .font(YonababyFont.homeSection)
                .foregroundStyle(YonababyColor.homeText)
                .accessibilityAddTraits(.isHeader)
            if let message = spirit.refreshNotice ?? (spirit.page == nil ? nil : spirit.favoritesNotice?.nilIfEmpty) {
                Text(message).font(YonababyFont.bodySmall).foregroundStyle(YonababyColor.error)
            }
            if spirit.page != nil {
                // Boş küçük adım yer kaplamaz.
                let stops = SpiritualJourneyCopy.homeStops(spirit.stops).filter { $0.id != "baby" || !$0.empty }
                ForEach(stops.filter { $0.id == "reading" }) { moment($0) }
                let rows = stops.filter { $0.id != "reading" }
                VStack(spacing: 0) {
                    ForEach(rows) { stop in
                        if stop.id != rows.first?.id { RowDivider() }
                        moment(stop)
                    }
                }
                .homeSurface(radius: 18)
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

    private func moment(_ stop: SpiritStop) -> some View {
        let card = card(stop.id)
        return SpiritMomentView(
            stop: stop,
            card: card,
            refreshing: spirit.refreshing.contains(stop.id),
            session: shell.dhikrScreen.saved.session,
            onRefresh: { Task { await spirit.refresh(role: stop.id) } },
            onOpen: {
                if stop.id == "dhikr" { shell.dhikrOpen = true } else if let card { openDetail(card.id) }
            }
        )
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
