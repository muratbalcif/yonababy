import SwiftUI
import GoogleSignIn

@main
struct YonababyApp: App {
    @UIApplicationDelegateAdaptor(FirebasePushDelegate.self) private var appDelegate
    @State private var model = AppModel(watch: WatchPhoneRelay())

    init() {
        YonababyChrome.install()
    }

    var body: some Scene {
        WindowGroup {
            RootView(model: model)
                .tint(YonababyColor.accent)
                .onOpenURL {
                    if !GIDSignIn.sharedInstance.handle($0) { model.open(url: $0) }
                }
        }
    }
}

struct RootView: View {
    @Bindable var model: AppModel
    @Environment(\.scenePhase) private var scenePhase
    @Environment(\.dynamicTypeSize) private var typeSize

    var body: some View {
        Group {
            if model.entered {
                TabView(selection: $model.tab) {
                    HomeView(home: model.homeScreen, baby: model.babyScreen, shell: model)
                        .modifier(JournalTabContent(model: model, tab: .home))
                        .tabItem { Label(L10n.yonababyappAnaSayfa, image: "tab_home") }
                        .tag(ShellTab.home)
                    BabyView(home: model.homeScreen, baby: model.babyScreen, shell: model)
                        .modifier(JournalTabContent(model: model, tab: .baby))
                        .tabItem { Label(L10n.yonababyappBebegim, image: "tab_heart") }
                        .tag(ShellTab.baby)
                    SpiritualJourneyView(spirit: model.spiritScreen, shell: model)
                        .modifier(JournalTabContent(model: model, tab: .spirit))
                        .tabItem { Label(L10n.yonababyappManevi, image: "tab_book") }
                        .tag(ShellTab.spirit)
                    CommunityView(
                        list: model.communityList,
                        detail: model.topicDetail,
                        composer: model.topicComposer,
                        ads: model.ads,
                        guest: model.session?.status == "guest",
                        onAccount: { model.tab = .profile },
                        onNotifications: { model.inboxOpen = true },
                        onProfile: { model.tab = .profile },
                        forumTopic: model.forumTopic,
                        forumReply: model.forumReply,
                        onOpenedForum: {
                            model.forumTopic = nil
                            model.forumReply = nil
                        },
                        loadUnread: { (try? await model.settings.unreadCount()) ?? 0 }
                    )
                        .modifier(JournalTabContent(model: model, tab: .community))
                        .tabItem { Label(L10n.yonababyappTopluluk, image: "tab_community") }
                        .tag(ShellTab.community)
                    ProfileView(profile: model.profileScreen, activity: model.profileActivity, shell: model)
                        .modifier(JournalTabContent(model: model, tab: .profile))
                        .tabItem { Label(L10n.yonababyappProfil, image: "tab_person") }
                        .tag(ShellTab.profile)
                }
                .yonababyBars()
            } else {
                OnboardingView(model: model)
            }
        }
        .preferredColorScheme(.light)
        .background(YonababyColor.background.ignoresSafeArea())
        .id(typeSize)
        .overlay(alignment: .top) {
            if let banner = model.banner, model.foreground {
                Button {
                    model.openBanner()
                } label: {
                    VStack(alignment: .leading, spacing: 4) {
                        Text(banner.title).font(YonababyFont.cardTitle).foregroundStyle(YonababyColor.ink)
                        Text(banner.body).font(YonababyFont.body).foregroundStyle(YonababyColor.muted)
                    }
                    .frame(maxWidth: .infinity, alignment: .leading)
                    .padding(16)
                    .background(YonababyColor.accentWash)
                    .clipShape(RoundedRectangle(cornerRadius: 16))
                    .padding(.horizontal, 16)
                    .padding(.top, 8)
                }
                .accessibilityLabel(banner.title)
            }
        }
        .sheet(isPresented: $model.explainNotices) {
            NoticePromptView(model: model)
        }
        .onChange(of: scenePhase) { _, phase in
            model.foreground = phase == .active
            model.syncAds(active: phase == .active)
            if phase == .active { Task { await model.syncRegisteredPush() } }
        }
        .onChange(of: model.entered) { _, _ in
            model.syncAds(active: scenePhase == .active)
        }
        .onChange(of: model.crashScreen) { _, name in
            CrashSignals.screen(name)
        }
        .onChange(of: model.session?.userId ?? "") { _, id in
            CrashSignals.bindUser(id)
        }
        .task(id: model.entered ? model.session?.userId : nil) {
            if model.entered { await model.loadSpirit() }
        }
        .task {
            CrashSignals.screen(model.crashScreen)
            CrashSignals.bindUser(model.session?.userId ?? "")
            PushEventRelay.shared.bind { [weak model] notice, foreground in
                model?.deliver(id: notice.id, title: notice.title, body: notice.body, link: notice.link, showBanner: foreground)
            }
            model.syncAds(active: scenePhase == .active)
        }
        .onReceive(NotificationCenter.default.publisher(for: .yonababyPushTokenChanged)) { _ in
            Task { await model.syncRegisteredPush() }
        }
        .sheet(isPresented: $model.editingDate) {
            DateEditSheet(model: model)
        }
        .sheet(isPresented: $model.birthOpen) {
            BirthSheetView(form: model.birthForm, onClose: { model.birthOpen = false }, onSaved: { model.finishBirth($0) })
        }
        .fullScreenCover(isPresented: $model.storyOpen) {
            StoryView(
                story: model.storyScreen,
                babyName: model.board?.babyName,
                birthDate: model.board?.birthDate,
                onClose: {
                    model.storyScreen.saveTitle(model.storyScreen.title)
                    model.storyOpen = false
                },
                onOpen: { model.openStoryEntry($0) }
            )
            .task {
                if let userId = model.session?.userId {
                    await model.storyScreen.load(userId: userId)
                }
            }
        }
        .alert(L10n.yonababyappDogumKaydiGeriAlinsinMi, isPresented: $model.undoBirthConfirm) {
            Button(L10n.yonababyappGeriAl, role: .destructive) { Task { await model.undoBirth() } }
            Button(L10n.yonababyappVazgec, role: .cancel) {}
        } message: {
            Text(L10n.yonababyappGebelikYenidenAcilirAnilarinSilinmez)
        }
        .fullScreenCover(isPresented: $model.namesOpen) {
            BabyNameFlowView(names: model.namesScreen, onClose: { model.namesOpen = false }, onSaved: { model.applyBabyName($0) })
                .task { await model.namesScreen.open(currentName: model.board?.babyName) }
        }
        .fullScreenCover(isPresented: $model.dhikrOpen) {
            DhikrView(
                dhikr: model.dhikrScreen,
                userId: model.session?.userId ?? "",
                onClose: { model.dhikrOpen = false },
                bannerVisible: model.ads.bannerVisible,
                bannerUnitID: model.ads.bannerUnitID
            )
        }
        .fullScreenCover(isPresented: $model.inboxOpen) {
            InboxView(
                inbox: model.inboxScreen,
                onClose: { model.inboxOpen = false },
                bannerVisible: model.ads.bannerVisible,
                bannerUnitID: model.ads.bannerUnitID
            ) { note in
                Task { await model.openInbox(note) }
            }
        }
        .fullScreenCover(isPresented: $model.bagOpen) {
            HospitalBagView(model: model.bagScreen, guide: model.guideScreen, onClose: { model.bagOpen = false })
        }
        .fullScreenCover(isPresented: $model.prenatalOpen) {
            PrenatalView(model: model.prenatalScreen, guide: model.guideScreen, onClose: { model.prenatalOpen = false })
        }
        .fullScreenCover(isPresented: $model.guideOpen, onDismiss: { model.guideSlug = nil }) {
            GuideView(model: model.guideScreen, slug: model.guideSlug, onClose: { model.guideOpen = false })
        }

    }
}


/// The journal belongs to the tab that opened it, including its native tab bar.
private struct JournalTabContent: ViewModifier {
    @Bindable var model: AppModel
    var tab: ShellTab

    @ViewBuilder
    func body(content: Content) -> some View {
        if model.journalOpen && model.journalOrigin == tab {
            JournalFlowView(
                list: model.journalList,
                detail: model.journalDetail,
                editor: model.journalEditor,
                photos: model.journalPhotos,
                guest: model.session?.status == "guest",
                babyName: model.board?.babyName,
                onClose: { model.closeJournal() },
                onChanged: { await model.reloadHome() }
            )
        } else {
            content
        }
    }
}

struct NoticePromptView: View {
    @Bindable var model: AppModel

    var body: some View {
        VStack(alignment: .leading, spacing: 16) {
            Text(L10n.yonababyappBildirimler)
                .font(YonababyFont.screenTitle)
                .foregroundStyle(YonababyColor.ink)
            Text(L10n.yonababyappHaftalikGelisimVeGunlukIcerikIcinKisaHatirlatmalar)
                .font(YonababyFont.bodyLarge)
                .foregroundStyle(YonababyColor.muted)
            PrimaryButton(title: L10n.yonababyappBildirimleriAc, enabled: !model.busy) {
                Task { await model.enableNotices() }
            }
            SecondaryButton(title: L10n.yonababyappSimdilikDegil, enabled: !model.busy) {
                model.skipNotices()
            }
        }
        .padding(24)
        .frame(maxWidth: .infinity, maxHeight: .infinity, alignment: .topLeading)
        .background(YonababyColor.background)
    }
}

