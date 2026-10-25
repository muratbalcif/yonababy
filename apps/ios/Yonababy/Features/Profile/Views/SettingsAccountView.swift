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
                    PrimaryButton(title: "Hesap oluştur", enabled: !shell.busy) {
                        shell.openAccountEntry(.register)
                    }
                    SecondaryButton(title: "Giriş yap", enabled: !shell.busy) {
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
                        SettingsLink("Parola değiştir") {
                            SettingsPasswordView(shell: shell)
                        }
                    } else if profile.account?.hasGoogle == true {
                        Text(SettingsCatalog.noPassword)
                            .font(YonababyFont.bodyLarge)
                            .foregroundStyle(YonababyColor.muted)
                    }
                    if profile.account?.email?.nilIfEmpty != nil {
                        SettingsLink("Parola sıfırlama") {
                            SettingsResetView(profile: profile, shell: shell)
                        }
                    }
                    if profile.account?.hasGoogle == false, profile.account?.email?.nilIfEmpty != nil {
                        Button("Google hesabını bağla") {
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
                        SecondaryButton(title: "Çıkış Yap", enabled: !shell.busy && !profile.saving) {
                            Task { await shell.leave() }
                        }
                    }
                }
            }
            .padding(.horizontal, 20)
            .padding(.vertical, 8)
        }
        .background(YonababyColor.background)
        .navigationTitle("Hesap ve güvenlik")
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
                    Button("Talebi iptal et") { Task { await profile.cancelDeletion() } }
                        .disabled(profile.saving)
                        .foregroundStyle(YonababyColor.accent)
                }
            } else {
                Button("Hesap silme talebi") { profile.confirmDeletion = true }
                    .disabled(profile.saving)
                    .foregroundStyle(YonababyColor.ink)
                    .accessibilityHint("Hesap hemen silinmez")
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
                SecureField("Mevcut parola", text: $current).yonababyField()
                SecureField("Yeni parola", text: $next).yonababyField()
                SecureField("Yeni parola, yeniden", text: $again).yonababyField()
                Text(SettingsCatalog.otherSessions)
                    .font(YonababyFont.bodySmall)
                    .foregroundStyle(YonababyColor.muted)
                    .lineSpacing(4)
                if let error {
                    Text(error).font(YonababyFont.bodyLarge).foregroundStyle(YonababyColor.error)
                }
                PrimaryButton(title: "Kaydet", enabled: !shell.busy) {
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
        .navigationTitle("Parola değiştir")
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
                if shell.busy { Text("Gönderiliyor.").foregroundStyle(YonababyColor.muted) }
                if let notice = shell.notice?.nilIfEmpty {
                    Text(notice).font(YonababyFont.bodyLarge).foregroundStyle(YonababyColor.ink)
                }
                PrimaryButton(title: "Sıfırlama iste", enabled: !shell.busy && profile.account?.email?.nilIfEmpty != nil) {
                    shell.email = profile.account?.email ?? ""
                    Task { await shell.requestPasswordReset() }
                }
            }
            .padding(.horizontal, 20)
            .padding(.vertical, 8)
        }
        .background(YonababyColor.background)
        .navigationTitle("Parola sıfırlama")
        .navigationBarTitleDisplayMode(.inline)
    }
}
