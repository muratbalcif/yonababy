import SwiftUI

struct SettingsPreferenceView: View {
    @Bindable var profile: ProfileViewModel
    @Bindable var shell: AppModel
    @State private var keyboard = KeyboardObserver()
    
    var body: some View {
        GeometryReader { geometry in
            ScrollView(.vertical) {
                VStack(alignment: .leading, spacing: 12) {
                    Text(SettingsCatalog.preferenceIntro)
                        .font(YonababyFont.bodyLarge)
                        .foregroundStyle(YonababyColor.muted)
                        .lineSpacing(4)
                        .fixedSize(horizontal: false, vertical: true)
                    
                    if let preferences = profile.preferences {
                        VStack(spacing: 0) {
                            preference(L10n.settingscatalogGelisim, \.growth, in: preferences)
                            preference(L10n.settingscatalogManeviIcerik, \.spirit, in: preferences)
                            preference(L10n.inboxviewBakim, \.care, in: preferences)
                            preference(L10n.settingscatalogAniDefteri, \.journal, in: preferences)
                        }
                        .settingsCard()
                        if let notice = profile.notice {
                            Text(notice)
                                .font(YonababyFont.bodySmall)
                                .foregroundStyle(YonababyColor.ink)
                                .fixedSize(horizontal: false, vertical: true)
                        }
                    } else {
                        Text(
                            profile.notice ??
                            L10n.settingssectionsTercihlerAlinamadi
                        )
                        .foregroundStyle(YonababyColor.ink)
                        .fixedSize(horizontal: false, vertical: true)
                        
                        Button(L10n.journallistviewYenidenDene) {
                            Task {
                                _ = await profile.load()
                            }
                        }
                        .foregroundStyle(YonababyColor.accent)
                    }
                }
                .frame(
                    width: max(0, geometry.size.width - 48),
                    alignment: .leading
                )
                .padding(.horizontal, 24)
                .padding(.vertical, 12)
                
                // Reklam ana VStack dışında
                if shell.ads.bannerVisible, !keyboard.visible {
                    BannerAdView(unitID: shell.ads.bannerUnitID)
                        .frame(
                            width: geometry.size.width,
                            alignment: .center
                        )
                }
            }
            .scrollIndicators(.hidden)
            .background(YonababyColor.background)
        }
        .navigationTitle(
            L10n.settingscatalogUygulamaTercihleri
        )
        .navigationBarTitleDisplayMode(.inline)
    }
    
    private func preference(_ title: String, _ key: WritableKeyPath<ProfilePreferences, Bool>, in preferences: ProfilePreferences) -> some View {
        SettingsToggle(title: title, value: preferences[keyPath: key], enabled: !profile.saving) { next in
            var copy = preferences
            copy[keyPath: key] = next
            Task {
                if await profile.savePreferences(copy) {
                    await shell.reloadHome()
                }
            }
        }
    }
}

struct SettingsPrivacyView: View {
    @Bindable var shell: AppModel

    var body: some View {
        ScrollView {
            VStack(spacing: 0) {
                if let url = SettingsCatalog.httpsPolicyURL(SettingsCatalog.privacyPolicyURL) {
                    Link(destination: url) { menuLabel(SettingsCatalog.privacyPolicy) }
                }
                if shell.ads.privacyOptions {
                    MenuRow(title: SettingsCatalog.adPrivacy) {
                        Task { await shell.ads.showPrivacyOptions() }
                    }
                }
            }
            .settingsCard()
            .padding(.horizontal, 20)
            .padding(.vertical, 12)
        }
        .background(YonababyColor.background)
        .navigationTitle(L10n.settingscatalogGizlilik)
        .navigationBarTitleDisplayMode(.inline)
    }
}

struct SettingsSupportView: View {
    @Bindable var shell: AppModel
    @State private var expanded = -1
    @State private var keyboard = KeyboardObserver()

    var body: some View {
        ScrollView {
            VStack(alignment: .leading, spacing: 10) {
                Text(L10n.settingsviewSikcaSorulanSorular)
                    .font(YonababyFont.screenTitle)
                    .foregroundStyle(YonababyColor.ink)
                Text(SettingsCatalog.supportIntro)
                    .font(YonababyFont.bodySmall)
                    .foregroundStyle(YonababyColor.muted)
                    .lineSpacing(4)
                ForEach(Array(SettingsCatalog.questions.enumerated()), id: \.offset) { index, item in
                    Button {
                        expanded = expanded == index ? -1 : index
                    } label: {
                        VStack(alignment: .leading, spacing: 10) {
                            HStack(alignment: .center) {
                                Text(item.0)
                                    .font(YonababyFont.button)
                                    .foregroundStyle(YonababyColor.ink)
                                    .multilineTextAlignment(.leading)
                                Spacer()
                                Text(expanded == index ? L10n.commonCollapse : L10n.commonExpand)
                                    .font(YonababyFont.screenTitle)
                                    .foregroundStyle(YonababyColor.accent)
                            }
                            if expanded == index {
                                Text(item.1)
                                    .font(YonababyFont.bodySmall)
                                    .foregroundStyle(YonababyColor.muted)
                                    .multilineTextAlignment(.leading)
                            }
                        }
                        .padding(16)
                        .frame(maxWidth: .infinity, alignment: .leading)
                        .background(YonababyColor.white)
                        .clipShape(RoundedRectangle(cornerRadius: 16))
                        .overlay(RoundedRectangle(cornerRadius: 16).stroke(YonababyColor.border, lineWidth: 1))
                    }
                    .buttonStyle(.plain)
                }
                if shell.ads.bannerVisible, !keyboard.visible {
                    BannerAdView(unitID: shell.ads.bannerUnitID)
                }
            }
            .padding(.horizontal, 20)
            .padding(.vertical, 12)
        }
        .background(YonababyColor.background)
        .navigationTitle(L10n.settingscatalogYardimVeDestek)
        .navigationBarTitleDisplayMode(.inline)
    }
}

struct SettingsAboutView: View {
    var body: some View {
        ScrollView {
            VStack(alignment: .leading, spacing: 12) {
                Text(SettingsCatalog.aboutName)
                    .font(YonababyFont.bodyLarge)
                    .foregroundStyle(YonababyColor.ink)
                Text(SettingsCatalog.versionLine(Bundle.main.object(forInfoDictionaryKey: "CFBundleShortVersionString") as? String ?? ""))
                    .font(YonababyFont.bodyLarge)
                    .foregroundStyle(YonababyColor.muted)
                Text(SettingsCatalog.aboutDisclaimer)
                    .font(YonababyFont.bodyLarge)
                    .foregroundStyle(YonababyColor.muted)
                    .lineSpacing(4)
            #if DEBUG
                Button(L10n.settingssectionsTestHatasiGonder) { CrashlyticsDebug.sendNonFatal() }
                    .buttonStyle(.plain)
                Button(L10n.settingssectionsTestCokmesi) { CrashlyticsDebug.crash() }
                    .buttonStyle(.plain)
            #endif
            }
            .padding(.horizontal, 20)
            .padding(.vertical, 8)
            .frame(maxWidth: .infinity, alignment: .leading)
        }
        .background(YonababyColor.background)
        .navigationTitle(L10n.settingscatalogHakkinda)
        .navigationBarTitleDisplayMode(.inline)
    }
}
