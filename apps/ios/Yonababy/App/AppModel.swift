import Foundation
import Observation

enum OnboardingStep: Equatable {
    case welcome
    case intro
    case login
    case register
    case reset
    case date
}

enum ShellTab: String, CaseIterable, Identifiable {
    case home = "Ana Sayfa"
    case baby = "Bebeğim"
    case spirit = "Manevi"
    case community = "Topluluk"
    case profile = "Profil"
    var id: String { rawValue }
}

@MainActor
@Observable
final class AppModel {
    var step: OnboardingStep = .welcome {
        didSet {
            if oldValue == .register, step != .register { clearProviderRegistration() }
        }
    }
    var entered = false
    var busy = false
    var notice: String?
    var email = ""
    var password = ""
    var displayName = ""
    var resetToken = ""
    private var pendingGoogleToken: String?
    private var authGeneration = 0
    var googleRegistrationPending = false
    var foreground = true
    var banner: RemoteNotice?
    var explainNotices = false
    var dateKind = "lastPeriod"
    var dateText = ""
    var session: Session?
    var editingDate = false
    var journalOpen = false
    var journalOrigin: ShellTab = .home
    var bagOpen = false
    var prenatalOpen = false
    var guideOpen = false
    var guideSlug: String?
    var birthOpen = false
    var storyOpen = false
    var undoBirthConfirm = false
    var dhikrOpen = false
    var namesOpen = false
    var inboxOpen = false
    var coupleOpen = false
    var resumeCouple = false
    var forumTopic: String?
    var forumReply: String?
    var accountAuth = false
    var tab: ShellTab = .home
    var crashScreen: String {
        CrashContext.route(
            entered: entered,
            step: step,
            tab: tab,
            overlay: CrashContext.overlay(
                account: accountAuth,
                date: editingDate,
                couple: coupleOpen,
                inbox: inboxOpen,
                journal: journalOpen,
                dhikr: dhikrOpen,
                names: namesOpen,
                bag: bagOpen,
                prenatal: prenatalOpen,
                guide: guideOpen,
                birth: birthOpen,
                story: storyOpen,
                forum: forumTopic != nil
            )
        )
    }
    var pendingLink: AppLink?

    let homeScreen: HomeViewModel
    let babyScreen: BabyViewModel
    let spiritScreen: SpiritualJourneyViewModel
    let journalList: JournalListViewModel
    let journalDetail: JournalDetailViewModel
    let journalEditor: JournalEditorViewModel
    let journalPhotos: JournalPhotoModel
    let birthForm: BirthFormModel
    let storyScreen: StoryViewModel
    let communityList: CommunityListViewModel
    let topicDetail: TopicDetailViewModel
    let topicComposer: TopicComposerViewModel
    let profileScreen: ProfileViewModel
    let profileActivity: ProfileActivityModel
    let dhikrScreen: DhikrViewModel
    let namesScreen: BabyNameListViewModel
    let inboxScreen: InboxViewModel
    let coupleScreen: CoupleInviteModel
    let bagScreen: HospitalBagViewModel
    let prenatalScreen: PrenatalViewModel
    let guideScreen: GuideViewModel
    let ads: AdManager
    let settings: SettingsClient
    let watch: any WatchPublishing

    private let tokens: any TokenStore
    private let api: APIClient
    private let homeRepository: HomeRepository
    private let auth: AuthRepository
    private let identity: any IdentityGateway
    private let notices: any NoticePreferences
    private let push: any PushClient
    private let devices: DeviceRegistrationClient
    private var inbox = LinkInbox()
    private var syncingPush = false
    private var enablingNotices = false
    private var leaving = false
    private var noticeWaiters: [CheckedContinuation<Void, Never>] = []

    var board: HomeBoard? {
        get { homeScreen.board }
        set { homeScreen.board = newValue }
    }

    var browsedWeek: WeekPayload? {
        get { babyScreen.browsedWeek }
        set { babyScreen.browsedWeek = newValue }
    }

    init(
        tokens: any TokenStore = KeychainTokenStore(),
        baseURL: URL = APIConfiguration.baseURL(),
        transport: any HTTPTransport = URLSessionTransport(),
        identity: any IdentityGateway = FirebaseIdentity(),
        notices: any NoticePreferences = DefaultsNoticePreferences(),
        push: any PushClient = SystemPushClient(),
        watch: any WatchPublishing = IdleWatch()
    ) {
        if ProcessInfo.processInfo.arguments.contains("-reset-session") {
            tokens.clear()
        }
        let container = DependencyContainer(tokens: tokens, baseURL: baseURL, transport: transport)
        self.tokens = tokens
        self.api = container.api
        self.homeRepository = container.home
        self.auth = container.auth
        self.identity = identity
        self.notices = notices
        self.push = push
        self.devices = DeviceRegistrationClient(api: container.api)
        self.settings = SettingsClient(api: container.api)
        let screen = HomeViewModel(home: container.home)
        self.homeScreen = screen
        self.babyScreen = BabyViewModel(home: container.home, screen: screen)
        self.spiritScreen = SpiritualJourneyViewModel(journey: container.spirit)
        self.journalList = JournalListViewModel(journal: container.journal)
        self.journalDetail = JournalDetailViewModel(journal: container.journal)
        self.journalEditor = JournalEditorViewModel(journal: container.journal)
        self.birthForm = BirthFormModel(home: container.home)
        self.storyScreen = StoryViewModel(journal: container.journal, purchases: StoryPurchaseClient(api: container.api), checkout: StoreKitStoryCheckout())
        let ads = AdManager.live()
        let api = container.api
        ads.attachSettings(
            read: { UserDefaults.standard.string(forKey: "ads.settings") },
            write: { UserDefaults.standard.set($0, forKey: "ads.settings") },
            fetch: {
                let loaded: AdsSettings? = try? await api.get("/api/v1/ads/settings")
                return loaded
            }
        )
        self.ads = ads
        self.journalPhotos = JournalPhotoModel(journal: container.journal, rewards: PhotoRewardBridge(ads: ads))
        self.communityList = CommunityListViewModel(community: container.community)
        self.topicDetail = TopicDetailViewModel(community: container.community, ads: ads)
        self.topicComposer = TopicComposerViewModel(community: container.community, ads: ads)
        self.profileScreen = ProfileViewModel(profile: container.profile)
        self.profileActivity = ProfileActivityModel(community: container.community)
        self.dhikrScreen = DhikrViewModel(store: container.dhikr)
        self.namesScreen = BabyNameListViewModel(names: container.babyNames)
        self.inboxScreen = InboxViewModel(api: container.api)
        self.coupleScreen = CoupleInviteModel(api: container.api)
        self.bagScreen = HospitalBagViewModel(bags: container.hospitalBag)
        self.prenatalScreen = PrenatalViewModel(tests: container.prenatal)
        self.guideScreen = GuideViewModel(guides: container.guide)
        self.watch = watch
        watch.onOpen = { [weak self] url in
            self?.open(url: url)
        }
        watch.onDhikr = { [weak self] clock in
            self?.dhikrScreen.absorb(clock)
        }
        dhikrScreen.onClock = { [weak self] clock in
            self?.watch.sendDhikr(clock)
        }
        watch.activate()
        if tokens.read() != nil {
            entered = true
        }
    }

    func openInbox(_ note: InboxNote) async {
        await inboxScreen.markRead(note.id)
        guard note.deepLink.hasPrefix("nur://"), let url = URL(string: note.deepLink) else { return }
        inboxOpen = false
        open(url: url)
    }

    func open(url: URL) {
        deliver(id: url.absoluteString, title: "", body: "", link: url.absoluteString, showBanner: false)
    }

    func deliver(id: String, title: String, body: String, link: String, showBanner: Bool) {
        let bannerOnly = showBanner && noticeSurface(foreground: foreground) == .banner
        if bannerOnly {
            banner = RemoteNotice(id: id, title: title, body: body, link: link)
        }
        if let link = inbox.receive(id: id, rawLink: link, navigationReady: entered && !bannerOnly) {
            follow(link)
        }
    }

    func dismissBanner() {
        banner = nil
        inbox.dropPending()
    }

    func openBanner() {
        banner = nil
        if let link = inbox.flush(navigationReady: entered) {
            follow(link)
        }
    }

    func continueAsGuest() async {
        await runAuth { try await auth.guest() }
    }

    func login() async {
        await runAuth { try await auth.login(email: email.trimmingCharacters(in: .whitespaces), password: password) }
    }

    func register() async {
        await runAuth {
            try await auth.register(
                email: email.trimmingCharacters(in: .whitespaces),
                password: password,
                displayName: displayName.trimmingCharacters(in: .whitespaces)
            )
        }
    }

    func google() async {
        guard !busy else { return }
        let ticket = authGeneration
        busy = true
        defer { if ticket == authGeneration { busy = false } }
        let result = await identity.google()
        guard ticket == authGeneration else { return }
        switch result {
        case .cancelled:
            return
        case .failed(let message):
            notice = message
        case .token(let idToken, let name):
            let resolvedName = name?.nilIfEmpty ?? displayName.nilIfEmpty
            if resolvedName == nil {
                pendingGoogleToken = idToken
                googleRegistrationPending = true
                step = .register
                notice = L10n.appmodelGoogleHesabinDogrulandiKaydiTamamlamakIcinAdiniYaz
                return
            }
            if await finishProvider(idToken: idToken, displayName: resolvedName) {
                clearProviderRegistration()
            }
        }
    }

    func completeGoogleRegistration() async {
        guard !busy, let token = pendingGoogleToken else { return }
        guard let name = displayName.trimmingCharacters(in: .whitespacesAndNewlines).nilIfEmpty else {
            notice = L10n.appmodelKaydiTamamlamakIcinAdiniYaz
            return
        }
        if await finishProvider(idToken: token, displayName: name) { clearProviderRegistration() }
    }

    func apple(identityToken: String, rawNonce: String, displayName: String?) async {
        guard !busy else { return }
        let ticket = authGeneration
        busy = true
        defer { if ticket == authGeneration { busy = false } }
        let result = await identity.apple(identityToken: identityToken, rawNonce: rawNonce, displayName: displayName)
        guard ticket == authGeneration else { return }
        switch result {
        case .failed(let message):
            notice = message
        case .ready(let idToken, let name):
            if await finishProvider(idToken: idToken, displayName: name?.nilIfEmpty ?? self.displayName.nilIfEmpty) {
                clearProviderRegistration()
            }
        }
    }

    @discardableResult
    private func finishProvider(idToken: String, displayName: String?) async -> Bool {
        if session?.status == "guest" {
            guard let name = displayName?.nilIfEmpty else {
                notice = appleNeedsName
                return false
            }
            return await runAuth { try await auth.upgradeGuest(idToken: idToken, displayName: name) }
        }
        return await runAuth { try await auth.firebase(idToken: idToken, displayName: displayName) }
    }

    private func clearProviderRegistration() {
        pendingGoogleToken = nil
        googleRegistrationPending = false
    }

    func openAccountEntry(_ next: OnboardingStep) {
        clearProviderRegistration()
        notice = nil
        step = next
        if coupleOpen {
            resumeCouple = true
            coupleOpen = false
        }
        accountAuth = true
    }

    func changePassword(current: String, next: String, again: String) async -> String? {
        if let error = SettingsCatalog.passwordChangeError(current: current, next: next, again: again) {
            return error
        }
        busy = true
        notice = nil
        defer { busy = false }
        do {
            let nextSession = try await auth.changePassword(currentPassword: current, password: next)
            return store(nextSession, notice: SettingsCatalog.passwordUpdated)
        } catch let failure as APIFailure {
            return failure.message
        } catch {
            return L10n.appmodelBaglantiKurulamadi
        }
    }

    func linkGoogleAccount() async -> String? {
        guard !busy else { return nil }
        let ticket = authGeneration
        busy = true
        defer { if ticket == authGeneration { busy = false } }
        let result = await identity.google()
        guard ticket == authGeneration else { return nil }
        switch result {
        case .cancelled:
            return nil
        case .failed(let message):
            return message
        case .token(let idToken, _):
            notice = nil
            do {
                let nextSession = try await auth.linkFirebase(idToken: idToken)
                guard ticket == authGeneration else { return nil }
                return store(nextSession, notice: SettingsCatalog.googleLinkedNotice)
            } catch let failure as APIFailure {
                guard ticket == authGeneration else { return nil }
                return failure.message
            } catch {
                guard ticket == authGeneration else { return nil }
                return SettingsCatalog.accountsNotMerged
            }
        }
    }

    func requestPasswordReset() async {
        busy = true
        notice = nil
        defer { busy = false }
        do {
            notice = try await auth.requestPasswordReset(email: email.trimmingCharacters(in: .whitespaces))
        } catch let failure as APIFailure {
            notice = failure.message
        } catch {
            notice = L10n.appmodelBaglantiKurulamadi
        }
    }

    func confirmPasswordReset() async {
        busy = true
        notice = nil
        defer { busy = false }
        do {
            try await auth.confirmPasswordReset(token: resetToken.trimmingCharacters(in: .whitespaces), password: password)
            notice = L10n.appmodelParolaGuncellendiGirisYapabilirsin
            step = .login
        } catch let failure as APIFailure {
            notice = failure.message
        } catch {
            notice = L10n.appmodelBaglantiKurulamadi
        }
    }

    func skipNotices() {
        notices.saveChoice("skip")
        explainNotices = false
    }

    func enableNotices() async {
        guard !enablingNotices, !leaving else { return }
        enablingNotices = true
        defer {
            enablingNotices = false
            let waiting = noticeWaiters
            noticeWaiters = []
            waiting.forEach { $0.resume() }
        }
        let current = await push.authorization()
        if current == .denied || (notices.choice() == "asked" && current != .authorized) {
            notices.saveChoice("asked")
            notice = L10n.appmodelBildirimlerKapaliIosAyarlarUzerindenAcabilirsin
            return
        }
        let next = current == .authorized ? current : await push.requestAuthorization()
        guard next == .authorized else {
            notices.saveChoice("asked")
            notice = L10n.appmodelBildirimIzniVerilmediUygulamaKullanimaDevamEder
            return
        }
        notices.saveChoice("asked")
        guard let token = await push.token(), isFcmRegistrationToken(token) else {
            notice = L10n.appmodelBildirimJetonuAlinamadiKayitYapilmadi
            return
        }
        guard let userId = session?.userId else {
            notice = L10n.appmodelOturumHazirOlmadanCihazKaydiYapilmaz
            return
        }
        guard !leaving else { return }
        let install = notices.installationId()
        guard shouldRegisterDevice(savedToken: notices.savedToken(), ownerId: notices.savedOwner(), serverDeviceId: notices.serverDeviceId(), token: token, userId: userId) else {
            notices.saveChoice("allow")
            explainNotices = false
            return
        }
        do {
            let id = try await devices.register(installationId: install, token: token)
            if leaving, session?.userId == userId {
                notices.saveServerDevice(id: id, token: token, userId: userId)
                return
            }
            guard !leaving, session?.userId == userId else {
                try? await devices.deactivate(id)
                return
            }
            notices.saveServerDevice(id: id, token: token, userId: userId)
            notices.saveChoice("allow")
            explainNotices = false
            notice = nil
        } catch let failure as APIFailure {
            notice = failure.message
        } catch {
            CrashSignals.sync("push")
            notice = L10n.appmodelCihazKaydiYapilamadi
        }
    }

    func syncRegisteredPush() async {
        guard !syncingPush, !leaving, session != nil,
              ["allow", "asked"].contains(notices.choice() ?? ""),
              await push.authorization() == .authorized else { return }
        syncingPush = true
        defer { syncingPush = false }
        await enableNotices()
    }

    func saveDate() async {
        busy = true
        notice = nil
        var saved = false
        let creating = (try? await homeRepository.pregnancy()) == nil
        do {
            _ = try await homeRepository.savePregnancy(kind: dateKind, date: dateText.trimmingCharacters(in: .whitespaces))
            if creating {
                await storeOpeningPreferences()
            }
            entered = true
            flushLinks()
            homeScreen.reset()
            babyScreen.reset()
            editingDate = false
            saved = true
        } catch let failure as APIFailure {
            notice = failure.message
        } catch {
            notice = L10n.appmodelTarihKaydedilemedi
        }
        busy = false
        if saved {
            await loadHome()
            await loadSpirit()
        }
    }

    private func storeOpeningPreferences() async {
        let current: ProfilePreferences
        do {
            current = try await api.get(Endpoint.preferences)
        } catch {
            APITrace.event("preferences read failed")
            return
        }
        guard current.spirit else {
            APITrace.event("preferences kept spirit=false")
            return
        }
        do {
            let saved: ProfilePreferences = try await api.patch(
                Endpoint.preferences,
                body: PreferenceWrite(growth: current.growth, spirit: current.spirit, care: current.care, journal: current.journal)
            )
            APITrace.event("preferences stored spirit=\(saved.spirit)")
        } catch {
            APITrace.event("preferences store failed")
        }
    }

    func loadHome() async {
        guard entered else { return }
        if session == nil {
            await restoreSession()
        }
        guard let session else { return }
        await homeScreen.loadIfNeeded(userId: session.userId)
        publishWatch(session)
    }

    func loadSpirit() async {
        guard entered else { return }
        if session == nil {
            await restoreSession()
        }
        guard let session else { return }
        await spiritScreen.load(userId: session.userId)
        publishSpirit(session)
    }

    func refreshHomeForWatch() async {
        guard entered else { return }
        if session == nil {
            await restoreSession()
        }
        guard let session else { return }
        await homeScreen.refresh(userId: session.userId)
        publishWatch(session)
    }

    func reloadHome() async {
        guard entered else { return }
        if session == nil {
            await restoreSession()
        }
        guard let session else { return }
        await homeScreen.reload(userId: session.userId)
        publishWatch(session)
    }

    func openNames() {
        namesOpen = true
    }

    func applyBabyName(_ profile: PregnancyProfile) {
        if var board = homeScreen.board {
            board.babyName = profile.babyName
            homeScreen.board = board
        }
        if profileScreen.pregnancy != nil {
            profileScreen.pregnancy?.babyName = profile.babyName
        }
        namesOpen = false
        tab = .home
    }

    func openBirth(correcting: Bool) {
        birthForm.prepare(board: board, correcting: correcting)
        birthOpen = true
    }

    func finishBirth(_ profile: PregnancyProfile) {
        applyBirth(profile)
        birthOpen = false
        Task { await reloadHome() }
    }

    func applyBirth(_ profile: PregnancyProfile) {
        guard var next = board else { return }
        next.status = profile.status
        next.birthDate = profile.birthDate
        next.babyName = profile.babyName ?? next.babyName
        next.startDate = profile.startDate ?? next.startDate
        next.dueDate = profile.dueDate ?? next.dueDate
        if profile.isBorn {
            next.week = nil
            next.day = nil
            next.daysRemaining = nil
        } else {
            next.week = profile.week
            next.day = profile.day
        }
        board = next
    }

    func undoBirth() async {
        busy = true
        notice = nil
        defer { busy = false }
        do {
            applyBirth(try await homeRepository.undoBirth())
            await reloadHome()
        } catch let failure as APIFailure {
            notice = failure.message
        } catch {
            notice = L10n.appmodelDogumKaydiGeriAlinamadi
        }
    }

    func openStory() {
        storyOpen = true
    }

    func openStoryEntry(_ entry: JournalEntry) {
        journalEditor.reset()
        journalPhotos.clear()
        journalOrigin = tab
        journalDetail.open(entry)
        storyOpen = false
        journalOpen = true
    }

    func openJournal(week: Int? = nil) {
        journalEditor.reset()
        journalDetail.reset()
        journalPhotos.clear()
        journalOrigin = tab
        journalList.weekFilter = week
        journalOpen = true
    }

    func openBag() {
        bagOpen = true
    }

    func openPrenatal() {
        prenatalOpen = true
    }

    func openGuide(_ slug: String? = nil) {
        guideSlug = slug
        guideOpen = true
    }

    func closeJournal() {
        journalOpen = false
        journalPhotos.clear()
        journalEditor.reset()
        journalDetail.reset()
    }

    func openWeek(_ week: Int) async {
        babyScreen.accountId = session?.userId ?? ""
        await babyScreen.openWeek(week)
    }

    func rememberName(_ name: String?) {
        session?.displayName = name
    }

    func leave() async {
        guard !leaving else { return }
        leaving = true
        defer { leaving = false }
        if enablingNotices {
            await withCheckedContinuation { noticeWaiters.append($0) }
        }
        if let deviceId = notices.serverDeviceId(), !deviceId.isEmpty {
            do {
                try await devices.deactivate(deviceId)
                notices.clearServerDevice()
            } catch is URLError {
                profileScreen.notice = ProfileCopy.sessionHeld
                return
            } catch let failure as APIFailure where failure.status == nil {
                profileScreen.notice = ProfileCopy.sessionHeld
                return
            } catch {
                notices.clearServerDevice()
            }
        }
        guard let refresh = tokens.read()?.refreshToken, !refresh.isEmpty else {
            signOut()
            return
        }
        do {
            try await auth.logout(refreshToken: refresh)
            signOut()
        } catch let failure as APIFailure where failure.status == 401 || failure.status == 403 {
            signOut()
        } catch {
            profileScreen.notice = ProfileCopy.sessionHeld
        }
    }

    func prepareDateEdit() {
        dateKind = "lastPeriod"
        dateText = board?.startDate ?? ""
        editingDate = true
    }

    func restoreSession() async {
        guard let stored = tokens.read() else {
            signOut()
            return
        }
        do {
            let me: MeBody = try await api.get(Endpoint.me)
            guard let id = me.id, !id.isEmpty else {
                signOut()
                return
            }
            let current = tokens.read() ?? stored
            session = Session(
                userId: id,
                displayName: me.displayName,
                status: me.status ?? "",
                accessToken: current.accessToken,
                refreshToken: current.refreshToken
            )
            await syncRegisteredPush()
            flushLinks()
        } catch let failure as APIFailure where failure.status == 401 || failure.status == 403 {
            signOut()
        } catch let failure as APIFailure {
            notice = failure.message
        } catch {
            notice = L10n.appmodelBaglantiKurulamadiOturumDuruyor
        }
    }

    func signOut() {
        authGeneration += 1
        busy = false
        clearProviderRegistration()
        email = ""
        password = ""
        displayName = ""
        resetToken = ""
        dateText = ""
        if let userId = session?.userId {
            homeRepository.journeyCache.clear(userId: userId)
        }
        watch.clear()
        tokens.clear()
        session = nil
        homeScreen.reset()
        babyScreen.reset()
        spiritScreen.reset()
        journalList.reset()
        journalDetail.reset()
        journalEditor.reset()
        clearAdditionalPrivateScreens()
        communityList.reset()
        topicDetail.reset()
        profileActivity.reset()
        forumTopic = nil
        forumReply = nil
        topicComposer.reset()
        profileScreen.reset()
        dhikrScreen.close()
        namesScreen.reset()
        journalOpen = false
        dhikrOpen = false
        namesOpen = false
        inboxOpen = false
        coupleOpen = false
        resumeCouple = false
        coupleScreen.reset()
        accountAuth = false
        editingDate = false
        explainNotices = false
        banner = nil
        ads.bind(userId: "")
        entered = false
        tab = .home
        step = .welcome
        notice = nil
    }

    private func spiritGlance(_ card: SpiritCard?) -> String {
        watchSpiritCard(card)
    }

    private func publishSpirit(_ session: Session) {
        guard let page = spiritScreen.page, page.date == IstanbulDay.key(for: Date()) else { return }
        watch.publishSpirit(
            userId: session.userId,
            draft: WatchSpiritDraft(
                day: page.date,
                intention: spiritGlance(page.intention),
                prayer: spiritGlance(page.prayer),
                verse: spiritGlance(page.reading),
                thought: spiritGlance(page.reflection),
                step: spiritGlance(page.babyPrompt),
                intentionId: page.intention?.id ?? "",
                prayerId: page.prayer?.id ?? "",
                verseId: page.reading?.id ?? "",
                thoughtId: page.reflection?.id ?? "",
                stepId: page.babyPrompt?.id ?? ""
            )
        )
    }

    private func publishWatch(_ session: Session) {
        if let board = homeScreen.board, homeScreen.notice == nil {
            watch.publish(userId: session.userId, status: session.status, board: board)
        } else if homeScreen.notice != nil {
            watch.fail(userId: session.userId)
        }
    }

    func syncAds(active: Bool, now: Date = Date()) {
        ads.bind(userId: session?.userId ?? "")
        if entered {
            ads.markNavigationReady()
        }
        ads.scene(active: active, now: now)
    }

    private func follow(_ link: AppLink) {
        pendingLink = link
        switch link {
        case .home, .inbox, .subscription, .daily, .care:
            tab = .home
        case .week(let week):
            tab = .baby
            Task { await openWeek(week) }
        case .spirit:
            tab = .spirit
        case .forum(let topic, let reply):
            forumTopic = topic
            forumReply = reply
            tab = .community
        case .profile, .security:
            tab = .profile
        case .couple:
            tab = .profile
            coupleOpen = true
        }
    }

    func applyPendingForTest() {
        flushLinks()
    }

    private func flushLinks() {
        if let link = inbox.flush(navigationReady: entered) {
            follow(link)
        }
    }

    private func adopt(_ next: Session) {
        if let previous = session?.userId, !previous.isEmpty, previous != next.userId {
            watch.clear()
            homeScreen.reset()
            babyScreen.reset()
            spiritScreen.reset()
            journalList.reset()
            journalDetail.reset()
            journalEditor.reset()
            communityList.reset()
            topicDetail.reset()
            topicComposer.reset()
            profileScreen.reset()
            profileActivity.reset()
            namesScreen.reset()
            dhikrScreen.close()
            clearAdditionalPrivateScreens()
            homeRepository.journeyCache.clear(userId: previous)
            coupleOpen = false
            resumeCouple = false
            coupleScreen.reset()
        }
        session = next
    }

    private func clearAdditionalPrivateScreens() {
        journalPhotos.clear()
        prenatalScreen.clearSession()
        bagScreen.clearSession()
        inboxScreen.reset()
        birthForm.clearSession()
        storyScreen.clearSession()
        guideScreen.clearSuggested()
        journalOpen = false
        bagOpen = false
        prenatalOpen = false
        inboxOpen = false
        birthOpen = false
        storyOpen = false
        guideOpen = false
        guideSlug = nil
        pendingLink = nil
        banner = nil
        inbox = LinkInbox()
        JournalMediaAccess.closed = false
    }

    private func store(_ next: Session, notice saved: String) -> String? {
        let stored = tokens.save(StoredTokens(accessToken: next.accessToken, refreshToken: next.refreshToken))
        guard stored == errSecSuccess else { return L10n.appmodelOturumBuCihazdaSaklanamadi }
        adopt(next)
        profileScreen.notice = saved
        return nil
    }

    @discardableResult
    private func runAuth(_ work: () async throws -> Session) async -> Bool {
        let ticket = authGeneration
        busy = true
        notice = nil
        defer { if ticket == authGeneration { busy = false } }
        do {
            let next = try await work()
            guard ticket == authGeneration else { return false }
            let stored = tokens.save(StoredTokens(accessToken: next.accessToken, refreshToken: next.refreshToken))
            guard stored == errSecSuccess else {
                notice = L10n.appmodelOturumBuCihazdaSaklanamadi
                return false
            }
            adopt(next)
            await syncRegisteredPush()
            guard ticket == authGeneration else { return false }
            accountAuth = false
            flushLinks()
            do {
                let pregnancy = try await homeRepository.pregnancy()
                guard ticket == authGeneration else { return false }
                if pregnancy == nil {
                    step = .date
                } else {
                    entered = true
                    flushLinks()
                }
            } catch let failure as APIFailure where failure.status == 401 || failure.status == 403 {
                guard ticket == authGeneration else { return false }
                signOut()
                notice = failure.message
                return false
            } catch let failure as APIFailure {
                guard ticket == authGeneration else { return false }
                entered = true
                flushLinks()
                notice = failure.message
            } catch {
                guard ticket == authGeneration else { return false }
                entered = true
                flushLinks()
                notice = L10n.appmodelGebelikBilgisiAlinamadi
            }
            return true
        } catch let failure as APIFailure {
            guard ticket == authGeneration else { return false }
            notice = failure.message
        } catch {
            guard ticket == authGeneration else { return false }
            notice = L10n.appmodelOturumAcilamadi
        }
        return false
    }
}

