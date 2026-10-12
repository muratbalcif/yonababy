import SwiftUI
import UIKit
import GoogleSignIn

@main
struct YonababyApp: App {
    @UIApplicationDelegateAdaptor(FirebasePushDelegate.self) private var appDelegate
    @State private var model = AppModel(watch: WatchPhoneRelay())

    init() {
        let bar = UITabBarAppearance()
        bar.configureWithOpaqueBackground()
        bar.backgroundColor = .white
        bar.shadowColor = UIColor(red: 233 / 255, green: 221 / 255, blue: 229 / 255, alpha: 1)
        let item = UITabBarItemAppearance()
        let muted = UIColor(red: 116 / 255, green: 106 / 255, blue: 113 / 255, alpha: 1)
        let selected = UIColor(red: 112 / 255, green: 36 / 255, blue: 87 / 255, alpha: 1)
        let icon = UIColor(red: 140 / 255, green: 48 / 255, blue: 109 / 255, alpha: 1)
        item.normal.iconColor = muted
        item.normal.titleTextAttributes = [.foregroundColor: muted, .font: UIFont.systemFont(ofSize: 11)]
        item.selected.iconColor = icon
        item.selected.titleTextAttributes = [.foregroundColor: selected, .font: UIFont.systemFont(ofSize: 11, weight: .medium)]
        bar.stackedLayoutAppearance = item
        bar.inlineLayoutAppearance = item
        bar.compactInlineLayoutAppearance = item
        UITabBar.appearance().standardAppearance = bar
        UITabBar.appearance().scrollEdgeAppearance = bar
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

    var body: some View {
        Group {
            if model.entered {
                TabView(selection: $model.tab) {
                    HomeView(home: model.homeScreen, baby: model.babyScreen, shell: model)
                        .tabItem { Label("Ana Sayfa", image: "tab_home") }
                        .tag(ShellTab.home)
                    BabyView(home: model.homeScreen, baby: model.babyScreen, shell: model)
                        .tabItem { Label("Bebeğim", image: "tab_heart") }
                        .tag(ShellTab.baby)
                    SpiritualJourneyView(spirit: model.spiritScreen, shell: model)
                        .tabItem { Label("Manevi", image: "tab_book") }
                        .tag(ShellTab.spirit)
                    CommunityView(
                        list: model.communityList,
                        detail: model.topicDetail,
                        composer: model.topicComposer,
                        ads: model.ads,
                        guest: model.session?.status == "guest",
                        onNotifications: { model.inboxOpen = true },
                        forumTopic: model.forumTopic,
                        forumReply: model.forumReply,
                        onOpenedForum: {
                            model.forumTopic = nil
                            model.forumReply = nil
                        },
                        loadUnread: { (try? await model.settings.unreadCount()) ?? 0 }
                    )
                        .tabItem { Label("Topluluk", image: "tab_community") }
                        .tag(ShellTab.community)
                    ProfileView(profile: model.profileScreen, activity: model.profileActivity, shell: model)
                        .tabItem { Label("Profil", image: "tab_person") }
                        .tag(ShellTab.profile)
                }
            } else {
                OnboardingView(model: model)
            }
        }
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
        .task(id: model.session?.userId) {
            if model.entered { await model.loadSpirit() }
        }
        .task {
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
        .alert("Doğum kaydı geri alınsın mı?", isPresented: $model.undoBirthConfirm) {
            Button("Geri al", role: .destructive) { Task { await model.undoBirth() } }
            Button("Vazgeç", role: .cancel) {}
        } message: {
            Text("Gebelik yeniden açılır. Anıların silinmez.")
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
        .fullScreenCover(isPresented: $model.journalOpen) {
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
        }
    }
}

struct NoticePromptView: View {
    @Bindable var model: AppModel

    var body: some View {
        VStack(alignment: .leading, spacing: 16) {
            Text("Bildirimler")
                .font(YonababyFont.screenTitle)
                .foregroundStyle(YonababyColor.ink)
            Text("Haftalık gelişim ve günlük içerik için kısa hatırlatmalar. İzin vermezsen uygulama aynı şekilde çalışır. Sistem sorusu yalnızca Bildirimleri aç düğmesine basınca çıkar.")
                .font(YonababyFont.bodyLarge)
                .foregroundStyle(YonababyColor.muted)
            PrimaryButton(title: "Bildirimleri aç", enabled: !model.busy) {
                Task { await model.enableNotices() }
            }
            SecondaryButton(title: "Şimdilik değil", enabled: !model.busy) {
                model.skipNotices()
            }
        }
        .padding(24)
        .frame(maxWidth: .infinity, maxHeight: .infinity, alignment: .topLeading)
        .background(YonababyColor.background)
    }
}

