import SwiftUI
import UIKit

@main
struct YonababyApp: App {
    @State private var model = AppModel()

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
                .onOpenURL { model.open(url: $0) }
        }
    }
}

struct RootView: View {
    @Bindable var model: AppModel
    @Environment(\.scenePhase) private var scenePhase
    @State private var keyboard = KeyboardObserver()

    var body: some View {
        Group {
            if model.entered {
                TabView(selection: $model.tab) {
                    HomeView(home: model.homeScreen, baby: model.babyScreen, shell: model)
                        .tabItem { Label("Ana Sayfa", systemImage: "house") }
                        .tag(ShellTab.home)
                    BabyView(home: model.homeScreen, baby: model.babyScreen, shell: model)
                        .tabItem { Label("Bebeğim", systemImage: "heart") }
                        .tag(ShellTab.baby)
                    SpiritualJourneyView(spirit: model.spiritScreen, shell: model)
                        .tabItem { Label("Manevi", systemImage: "book") }
                        .tag(ShellTab.spirit)
                    CommunityView(
                        list: model.communityList,
                        detail: model.topicDetail,
                        composer: model.topicComposer,
                        ads: model.ads,
                        guest: model.session?.status == "guest"
                    )
                        .tabItem { Label("Topluluk", systemImage: "bubble.left.and.bubble.right") }
                        .tag(ShellTab.community)
                    ProfileView(profile: model.profileScreen, shell: model)
                        .tabItem { Label("Profil", systemImage: "person") }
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
                        Text(banner.title).font(.headline).foregroundStyle(YonababyColor.ink)
                        Text(banner.body).font(.subheadline).foregroundStyle(YonababyColor.muted)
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
        .safeAreaInset(edge: .bottom, spacing: 0) {
            if model.entered, model.ads.bannerVisible, !keyboard.visible {
                BannerAdView(unitID: model.ads.bannerUnitID)
                    .background(YonababyColor.background)
            }
        }
        .onChange(of: scenePhase) { _, phase in
            model.foreground = phase == .active
            model.syncAds(active: phase == .active)
        }
        .onChange(of: model.entered) { _, _ in
            model.syncAds(active: scenePhase == .active)
        }
        .task {
            model.syncAds(active: scenePhase == .active)
        }
        .sheet(isPresented: $model.editingDate) {
            DateEditSheet(model: model)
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
        .fullScreenCover(isPresented: $model.journalOpen) {
            JournalFlowView(
                list: model.journalList,
                detail: model.journalDetail,
                editor: model.journalEditor,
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
                .font(.title2.weight(.semibold))
                .foregroundStyle(YonababyColor.ink)
            Text("Haftalık gelişim ve günlük içerik için kısa hatırlatmalar. İzin vermezsen uygulama aynı şekilde çalışır. Sistem sorusu yalnızca Bildirimleri aç düğmesine basınca çıkar.")
                .font(.body)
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
