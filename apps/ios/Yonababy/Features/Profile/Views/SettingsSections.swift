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
                        preference(
                            L10n.settingscatalogGelisim,
                            preferences.growth
                        ) {
                            var copy = preferences
                            copy.growth = $0
                            return copy
                        }
                        
                        preference(
                            L10n.settingscatalogManeviIcerik,
                            preferences.spirit
                        ) {
                            var copy = preferences
                            copy.spirit = $0
                            return copy
                        }
                        
                        preference(
                            L10n.inboxviewBakim,
                            preferences.care
                        ) {
                            var copy = preferences
                            copy.care = $0
                            return copy
                        }
                        
                        preference(
                            L10n.settingscatalogAniDefteri,
                            preferences.journal
                        ) {
                            var copy = preferences
                            copy.journal = $0
                            return copy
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
                    
                    if let notice = profile.notice {
                        Text(notice)
                            .font(YonababyFont.bodySmall)
                            .foregroundStyle(YonababyColor.ink)
                            .fixedSize(horizontal: false, vertical: true)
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
    
    private func preference(_ title: String, _ value: Bool, edit: @escaping (Bool) -> ProfilePreferences) -> some View {
        SettingsToggle(title: title, value: value, enabled: !profile.saving) { next in
            Task {
                if await profile.savePreferences(edit(next)) {
                    await shell.reloadHome()
                }
            }
        }
    }
}
struct SettingsPrivacyView: View {
    @Bindable var profile: ProfileViewModel
    @Bindable var shell: AppModel

    var body: some View {
        ScrollView {
            VStack(alignment: .leading, spacing: 12) {
                Text(SettingsCatalog.privacyIntro)
                    .font(YonababyFont.bodyLarge)
                    .foregroundStyle(YonababyColor.muted)
                    .lineSpacing(4)
                if let url = SettingsCatalog.httpsPolicyURL(SettingsCatalog.privacyPolicyURL) {
                    Link(destination: url) {
                        settingsRow(SettingsCatalog.privacyPolicy)
                    }
                }
                if shell.ads.privacyOptions {
                    Button {
                        Task { await shell.ads.showPrivacyOptions() }
                    } label: {
                        settingsRow(SettingsCatalog.adPrivacy)
                    }
                    .buttonStyle(.plain)
                }
                if profile.isGuest == false {
                    Button(L10n.settingsviewHesapSilmeTalebi) { profile.confirmDeletion = true }
                        .disabled(profile.saving)
                        .foregroundStyle(YonababyColor.ink)
                        .accessibilityHint(L10n.settingsaccountviewHesapHemenSilinmez)
                    if let request = profile.account?.deletionRequest {
                        Text(ProfileCopy.deletionStatus(request.status))
                            .foregroundStyle(YonababyColor.ink)
                    }
                }
            }
            .padding(.horizontal, 20)
            .padding(.vertical, 8)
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
            Spacer()
        }
        .padding(.horizontal, 20)
        .padding(.vertical, 8)
        .frame(maxWidth: .infinity, maxHeight: .infinity, alignment: .topLeading)
        .background(YonababyColor.background)
        .navigationTitle(L10n.settingscatalogHakkinda)
        .navigationBarTitleDisplayMode(.inline)
    }
}

private func settingsRow(_ title: String) -> some View {
    HStack {
        Text(title)
            .font(YonababyFont.cardTitle)
            .foregroundStyle(YonababyColor.ink)
        Spacer()
        Text(L10n.commonDisclosure)
            .font(.system(size: 18))
            .foregroundStyle(YonababyColor.deepFuchsia)
    }
    .padding(16)
    .frame(maxWidth: .infinity)
    .background(YonababyColor.white)
    .clipShape(RoundedRectangle(cornerRadius: 16))
    .overlay(RoundedRectangle(cornerRadius: 16).stroke(YonababyColor.border, lineWidth: 1))
}
