import SwiftUI

struct SpiritualJourneyView: View {
    @Bindable var spirit: SpiritualJourneyViewModel
    @Bindable var shell: AppModel
    @Environment(\.scenePhase) private var scenePhase
    @State private var keyboard = KeyboardObserver()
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
            VStack(alignment: .leading, spacing: 16) {
                bar
                if let pill = weekPill {
                    Text(pill)
                        .font(YonababyFont.badge)
                        .foregroundStyle(YonababyColor.spiritual)
                        .padding(.horizontal, 12)
                        .padding(.vertical, 6)
                        .background(YonababyColor.white)
                        .clipShape(RoundedRectangle(cornerRadius: 20))
                }
                hero
                if spirit.busy && spirit.page == nil {
                    ProgressView(L10n.homeviewYukleniyor)
                        .frame(maxWidth: .infinity, alignment: .leading)
                }
                if spirit.page != nil {
                    ForEach(Array(spirit.stops.enumerated()), id: \.element.id) { index, stop in
                        stopCard(stop)
                        if shell.ads.showsNative(after: index + 1, placement: "spiritual") {
                            NativeAdSlot(unitID: shell.ads.nativeUnitID, visible: shell.ads.nativeVisible, placement: "spiritual")
                        }
                    }
                }
                if let refreshNotice = spirit.refreshNotice {
                    Text(refreshNotice)
                        .font(YonababyFont.bodySmall)
                        .foregroundStyle(YonababyColor.error)
                }
                Text(L10n.spiritualjourneyviewDogumaHazirlik)
                    .font(YonababyFont.cardTitle)
                    .foregroundStyle(YonababyColor.ink)
                    .accessibilityAddTraits(.isHeader)
                Button(L10n.hospitalbagviewDogumCantam) { shell.openBag() }
                    .font(YonababyFont.button)
                    .frame(minHeight: 48)
                    .accessibilityLabel(L10n.spiritualjourneyviewDogumaHazirlikDogumCantam)
                Button(L10n.spiritualjourneyviewZikirmatik) { shell.dhikrOpen = true }
                    .font(YonababyFont.bodySmall)
                    .frame(minHeight: 44, alignment: .leading)
                    .foregroundStyle(YonababyColor.muted)
                if shell.ads.bannerVisible, !keyboard.visible {
                    BannerAdView(unitID: shell.ads.bannerUnitID)
                }
                if spirit.page == nil, let notice = spirit.notice {
                    Text(notice)
                        .font(YonababyFont.bodyLarge)
                        .foregroundStyle(YonababyColor.ink)
                    QuietLink(title: L10n.homeviewTekrarDene) {
                        guard let userId = shell.session?.userId else { return }
                        Task { await spirit.retry(userId: userId) }
                    }
                }
            }
            .padding(.horizontal, 20)
            .padding(.vertical, 8)
            .frame(maxWidth: .infinity, alignment: .leading)
            .containerRelativeFrame(.horizontal, alignment: .leading)
        }
        .background(YonababyColor.background)
        .toolbar(.hidden, for: .navigationBar)
        .task {
            await shell.loadSpirit()
            while !Task.isCancelled {
                try? await Task.sleep(nanoseconds: IstanbulDay.nanosUntilNextDay())
                if Task.isCancelled { break }
                await shell.loadSpirit()
            }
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
        let week = shell.board?.week ?? spirit.page?.week
        guard let week else { return nil }
        if let day = shell.board?.day {
            return L10n.spiritualjourneyviewHaftaGun(String(describing: week), String(describing: day))
        }
        return L10n.babyviewHaftab922ed(String(describing: week))
    }

    private var bar: some View {
        HStack(spacing: 0) {
            Button {
                shell.tab = .home
            } label: {
                Image(systemName: "chevron.left")
                    .font(YonababyFont.sectionTitle)
                    .foregroundStyle(YonababyColor.ink)
                    .frame(width: 44, height: 44)
            }
            .accessibilityLabel(L10n.hospitalbaglibraryviewGeri)
            Text(L10n.spiritualjourneyviewManeviYolculuk)
                .font(YonababyFont.sectionTitle)
                .foregroundStyle(YonababyColor.ink)
                .lineLimit(1)
                .minimumScaleFactor(0.8)
                .frame(maxWidth: .infinity)
                .accessibilityAddTraits(.isHeader)
            Button {
                Task { await spirit.openFavorites() }
            } label: {
                Image(systemName: "heart")
                    .font(YonababyFont.bodyLarge)
                    .foregroundStyle(YonababyColor.deepFuchsia)
                    .frame(width: 44, height: 44)
            }
            .accessibilityLabel(L10n.spiritualjourneyviewFavoriler)
        }
    }

    private var hero: some View {
        HStack(alignment: .center, spacing: 12) {
            VStack(alignment: .leading, spacing: 8) {
                Text(L10n.spiritualjourneyviewBugununNmaneviYolculugu)
                    .font(YonababyFont.heroTitle)
                    .foregroundStyle(YonababyColor.ink)
                    .lineSpacing(2)
                    .fixedSize(horizontal: false, vertical: true)
                Text(L10n.spiritualjourneyviewBugunKendineAyirdiginBirkacDakikaSeninVeBebegin)
                    .font(YonababyFont.body)
                    .foregroundStyle(YonababyColor.muted)
                    .lineSpacing(4)
                    .fixedSize(horizontal: false, vertical: true)
            }
            .frame(minWidth: 0, maxWidth: .infinity, alignment: .leading)
            heroArt
                .layoutPriority(1)
        }
    }

    private var heroArt: some View {
        Group {
            if let image = YonababyArt.image("manevi_yolculuk") {
                Image(uiImage: image)
                    .resizable()
                    .scaledToFill()
            } else {
                YonababyColor.lavender
            }
        }
        .frame(width: 108, height: 108)
        .clipped()
        .clipShape(RoundedRectangle(cornerRadius: 24))
        .accessibilityLabel(L10n.spiritualjourneyviewSakinBirAnneCizimi)
    }

    private func stopCard(_ stop: SpiritStop) -> some View {
        let wash = Self.wash(stop.id)
        return VStack(alignment: .leading, spacing: 8) {
            HStack(spacing: 10) {
                Image(Self.icon(stop.id))
                    .resizable()
                    .scaledToFit()
                    .frame(width: 18, height: 18)
                    .frame(width: 36, height: 36)
                    .background(wash)
                    .clipShape(Circle())
                Text(Self.cardTitle(stop))
                    .font(YonababyFont.cardTitle)
                    .foregroundStyle(YonababyColor.ink)
                    .lineLimit(2)
                    .frame(minWidth: 0, maxWidth: .infinity, alignment: .leading)
                if stop.id == "prayer" || stop.id == "reading", let card = Self.card(spirit.page, stop.id) {
                    Button {
                        Task { await spirit.toggleFavorite(card.id) }
                    } label: {
                        Image(systemName: spirit.savedIds.contains(card.id) ? "heart.fill" : "heart")
                            .font(YonababyFont.bodyLarge)
                            .foregroundStyle(YonababyColor.deepFuchsia)
                    }
                    .frame(width: 40, height: 40)
                    .accessibilityLabel(spirit.savedIds.contains(card.id) ? L10n.spiritualjourneyviewKaydedildiKaldirmakIcinDokun : L10n.hospitalbagviewKaydet)
                }
                if Self.canRefresh(stop.id), !stop.empty {
                    Button {
                        Task { await spirit.refresh(role: stop.id) }
                    } label: {
                        if spirit.refreshing.contains(stop.id) {
                            ProgressView()
                                .controlSize(.small)
                        } else {
                            Image(systemName: "arrow.clockwise")
                                .font(YonababyFont.bodyLarge)
                                .foregroundStyle(YonababyColor.muted)
                        }
                    }
                    .frame(width: 40, height: 40)
                    .disabled(spirit.refreshing.contains(stop.id))
                    .accessibilityLabel(Self.refreshLabel(stop.id))
                }
            }
            if !stop.empty, stop.id == "intention", !stop.heading.isEmpty {
                Text(stop.heading)
                    .font(YonababyFont.cardTitle)
                    .foregroundStyle(YonababyColor.ink)
                    .lineSpacing(4)
            }
            if let arabic = stop.arabic, !arabic.isEmpty {
                Text(arabic)
                    .font(YonababyFont.arabic)
                    .lineSpacing(8)
                    .foregroundStyle(YonababyColor.ink)
                    .lineLimit(2)
                    .frame(maxWidth: .infinity, alignment: .trailing)
            }
            if !stop.detail.isEmpty {
                Text(stop.detail)
                    .font(YonababyFont.bodySmall)
                    .foregroundStyle(YonababyColor.ink)
                    .lineSpacing(6)
                    .lineLimit(stop.id == "intention" ? 4 : 3)
            } else if stop.empty {
                Text(stop.heading)
                    .font(YonababyFont.bodySmall)
                    .foregroundStyle(YonababyColor.ink)
                    .lineSpacing(6)
            }
            follow(stop)
        }
        .padding(16)
        .frame(maxWidth: .infinity, alignment: .leading)
        .background(YonababyColor.white)
        .clipShape(RoundedRectangle(cornerRadius: 20))
        .overlay {
            RoundedRectangle(cornerRadius: 20)
                .stroke(wash, lineWidth: 1)
                .allowsHitTesting(false)
        }
        .accessibilityElement(children: .contain)
    }

    private static func canRefresh(_ id: String) -> Bool {
        ["intention", "prayer", "reading", "reflection"].contains(id)
    }

    private static func refreshLabel(_ id: String) -> String {
        switch id {
        case "prayer": L10n.spiritualjourneyviewDuayiYenile
        case "reading": L10n.spiritualjourneyviewAyetiYenile
        case "intention": L10n.spiritualjourneyviewNiyetiYenile
        case "reflection": L10n.spiritualjourneyviewBugunDusunIceriginiYenile
        default: L10n.spiritualjourneyviewIcerigiYenile
        }
    }

    @ViewBuilder
    private func follow(_ stop: SpiritStop) -> some View {
        if stop.id == "dhikr" {
            Button(L10n.spiritualjourneyviewZikirmatigiAc) { shell.dhikrOpen = true }
                .font(YonababyFont.cardTitle)
                .foregroundStyle(YonababyColor.deepFuchsia)
                .accessibilityIdentifier("spirit.open.dhikr")
        } else if let id = Self.contentId(spirit.page, stop), stop.empty == false {
            Button {
                openDetail(id)
            } label: {
                Text(stop.id == "reflection" ? L10n.spiritualjourneyviewTumunuOku : L10n.spiritualjourneyviewDevaminiOku)
                    .font(YonababyFont.button)
                    .foregroundStyle(YonababyColor.fuchsia)
            }
            .buttonStyle(.plain)
            .accessibilityLabel(L10n.spiritualjourneyviewDevaminiOku288a36)
            .accessibilityIdentifier("spirit.open.\(stop.id).\(id)")
        }
    }

    private func openDetail(_ id: String) {
        guard path.last != id else { return }
        path.append(id)
    }

    private static func contentId(_ page: JourneyPage?, _ stop: SpiritStop) -> String? {
        switch stop.id {
        case "intention": page?.intention?.id
        case "prayer": page?.prayer?.id
        case "reading": page?.reading?.id
        case "reflection": page?.reflection?.id
        default: nil
        }
    }

    private static func cardTitle(_ stop: SpiritStop) -> String {
        switch stop.id {
        case "intention": L10n.spiritualjourneyviewBugununNiyeti
        case "prayer": L10n.spiritualjourneyviewBugununDuasi
        case "reading": stop.label == L10n.spiritualjourneymodelsAyet ? L10n.spiritualjourneyviewBugununAyeti : L10n.spiritualjourneyviewBugununOkumasi
        case "reflection": L10n.spiritualjourneyviewBugunDusun
        case "dhikr": L10n.spiritualjourneymodelsZikir
        case "baby": L10n.spiritualjourneymodelsKucukAdim
        default: stop.label
        }
    }

    private static func icon(_ id: String) -> String {
        switch id {
        case "prayer": "ic_hands"
        case "reading": "ic_book"
        case "reflection", "baby": "ic_heart"
        case "dhikr": "ic_beads"
        default: "ic_filiz"
        }
    }

    private static func card(_ page: JourneyPage?, _ id: String) -> SpiritCard? {
        switch id {
        case "prayer": page?.prayer
        case "reading": page?.reading
        default: nil
        }
    }

    private static func wash(_ id: String) -> Color {
        id == "prayer" || id == "reflection" ? YonababyColor.lavender : YonababyColor.sageWash
    }
}
