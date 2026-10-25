import SwiftUI

struct SettingsAccountView: View {
    @Bindable var profile: ProfileViewModel
    @Bindable var shell: AppModel

    var body: some View {
        ScrollView {
            VStack(alignment: .leading, spacing: 12) {
                if profile.isGuest {
                    Text(SettingsCatalog.guestAccount)
                        .font(YonababyFont.bodyLarge)
                        .foregroundStyle(YonababyColor.muted)
                        .lineSpacing(4)
                    PrimaryButton(title: L10n.onboardingviewHesapOlustur, enabled: !shell.busy) {
                        shell.openAccountEntry(.register)
                    }
                    SecondaryButton(title: L10n.onboardingviewGirisYap, enabled: !shell.busy) {
                        shell.openAccountEntry(.login)
                    }
                } else {
                    Text(profile.account?.email?.nilIfEmpty ?? SettingsCatalog.missingEmail)
                        .font(YonababyFont.bodyLarge)
                        .foregroundStyle(YonababyColor.ink)
                    if let line = SettingsCatalog.verification(profile.account?.emailVerified) {
                        Text(line).font(YonababyFont.bodyLarge).foregroundStyle(YonababyColor.muted).lineSpacing(4)
                    }
                    if profile.account?.hasGoogle == true {
                        Text(SettingsCatalog.googleLinked)
                            .font(YonababyFont.bodyLarge)
                            .foregroundStyle(YonababyColor.muted)
                            .lineSpacing(4)
                    }
                    if profile.account?.hasPassword == true {
                        SettingsLink(L10n.settingsaccountviewParolaDegistir) {
                            SettingsPasswordView(shell: shell)
                        }
                    } else if profile.account?.hasGoogle == true {
                        Text(SettingsCatalog.noPassword)
                            .font(YonababyFont.bodyLarge)
                            .foregroundStyle(YonababyColor.muted)
                    }
                    if profile.account?.email?.nilIfEmpty != nil {
                        SettingsLink(L10n.onboardingviewParolaSifirlama) {
                            SettingsResetView(profile: profile, shell: shell)
                        }
                    }
                    if profile.account?.hasGoogle == false, profile.account?.email?.nilIfEmpty != nil {
                        Button(L10n.settingsaccountviewGoogleHesabiniBagla) {
                            Task {
                                let message = await shell.linkGoogleAccount()
                                if let message {
                                    profile.notice = message
                                } else if profile.notice == SettingsCatalog.googleLinkedNotice {
                                    _ = await profile.load()
                                    profile.notice = SettingsCatalog.googleLinkedNotice
                                }
                            }
                        }
                        .disabled(shell.busy || profile.saving)
                        .font(YonababyFont.bodySmall)
                        .foregroundStyle(YonababyColor.ink)
                    }
                    if let notice = profile.notice?.nilIfEmpty {
                        Text(notice).font(YonababyFont.bodyLarge).foregroundStyle(YonababyColor.ink)
                    }
                    if let notice = shell.notice?.nilIfEmpty {
                        Text(notice).font(YonababyFont.bodyLarge).foregroundStyle(YonababyColor.ink)
                    }
                    deletion
                    if profile.showsSignOut {
                        SecondaryButton(title: L10n.settingsaccountviewCikisYap, enabled: !shell.busy && !profile.saving) {
                            Task { await shell.leave() }
                        }
                    }
                }
            }
            .padding(.horizontal, 20)
            .padding(.vertical, 8)
        }
        .background(YonababyColor.background)
        .navigationTitle(L10n.settingscatalogHesapVeGuvenlik)
        .navigationBarTitleDisplayMode(.inline)
        .sheet(isPresented: $shell.accountAuth) {
            OnboardingView(model: shell)
        }
        .onChange(of: shell.accountAuth) { _, open in
            if !open { Task { _ = await profile.load() } }
        }
    }

    private var deletion: some View {
        VStack(alignment: .leading, spacing: 8) {
            if let request = profile.account?.deletionRequest {
                Text(ProfileCopy.deletionStatus(request.status))
                    .foregroundStyle(YonababyColor.ink)
                if request.status == "pending" {
                    Button(L10n.settingsaccountviewTalebiIptalEt) { Task { await profile.cancelDeletion() } }
                        .disabled(profile.saving)
                        .foregroundStyle(YonababyColor.accent)
                }
            } else {
                Button(L10n.settingsviewHesapSilmeTalebi) { profile.confirmDeletion = true }
                    .disabled(profile.saving)
                    .foregroundStyle(YonababyColor.ink)
                    .accessibilityHint(L10n.settingsaccountviewHesapHemenSilinmez)
            }
        }
    }
}

struct SettingsPasswordView: View {
    @Bindable var shell: AppModel
    @State private var current = ""
    @State private var next = ""
    @State private var again = ""
    @State private var error: String?
    @Environment(\.dismiss) private var dismiss

    var body: some View {
        ScrollView {
            VStack(alignment: .leading, spacing: 12) {
                SecureField(L10n.settingsaccountviewMevcutParola, text: $current).yonababyField()
                SecureField(L10n.onboardingviewYeniParola, text: $next).yonababyField()
                SecureField(L10n.settingsaccountviewYeniParolaYeniden, text: $again).yonababyField()
                Text(SettingsCatalog.otherSessions)
                    .font(YonababyFont.bodySmall)
                    .foregroundStyle(YonababyColor.muted)
                    .lineSpacing(4)
                if let error {
                    Text(error).font(YonababyFont.bodyLarge).foregroundStyle(YonababyColor.error)
                }
                PrimaryButton(title: L10n.hospitalbagviewKaydet, enabled: !shell.busy) {
                    Task {
                        error = await shell.changePassword(current: current, next: next, again: again)
                        if error == nil { dismiss() }
                    }
                }
            }
            .padding(.horizontal, 20)
            .padding(.vertical, 8)
        }
        .background(YonababyColor.background)
        .navigationTitle(L10n.settingsaccountviewParolaDegistir)
        .navigationBarTitleDisplayMode(.inline)
    }
}

struct SettingsResetView: View {
    @Bindable var profile: ProfileViewModel
    @Bindable var shell: AppModel

    var body: some View {
        ScrollView {
            VStack(alignment: .leading, spacing: 12) {
                Text(profile.account?.email?.nilIfEmpty ?? SettingsCatalog.missingEmail)
                    .font(YonababyFont.bodyLarge)
                    .foregroundStyle(YonababyColor.ink)
                Text(SettingsCatalog.resetReply)
                    .font(YonababyFont.bodyLarge)
                    .foregroundStyle(YonababyColor.muted)
                    .lineSpacing(4)
                if shell.busy { Text(L10n.settingsaccountviewGonderiliyor).foregroundStyle(YonababyColor.muted) }
                if let notice = shell.notice?.nilIfEmpty {
                    Text(notice).font(YonababyFont.bodyLarge).foregroundStyle(YonababyColor.ink)
                }
                PrimaryButton(title: L10n.onboardingviewSifirlamaIste, enabled: !shell.busy && profile.account?.email?.nilIfEmpty != nil) {
                    shell.email = profile.account?.email ?? ""
                    Task { await shell.requestPasswordReset() }
                }
            }
            .padding(.horizontal, 20)
            .padding(.vertical, 8)
        }
        .background(YonababyColor.background)
        .navigationTitle(L10n.onboardingviewParolaSifirlama)
        .navigationBarTitleDisplayMode(.inline)
    }
}
