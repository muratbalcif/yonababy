import SwiftUI

struct SettingsView: View {
    @Bindable var profile: ProfileViewModel
    @Bindable var shell: AppModel
    @State private var keyboard = KeyboardObserver()

    var body: some View {
        ScrollView {
            VStack(alignment: .leading, spacing: 8) {
                SettingsLink("Hesap ve güvenlik") {
                    SettingsAccountView(profile: profile, shell: shell)
                }
                SettingsLink("Bildirimler") {
                    SettingsNoticeView(profile: profile, shell: shell)
                }
                SettingsLink("Uygulama tercihleri") {
                    SettingsPreferenceView(profile: profile, shell: shell)
                }
                SettingsLink("Gizlilik") {
                    SettingsPrivacyView(profile: profile, shell: shell)
                }
                SettingsLink("Yardım ve destek") {
                    SettingsSupportView(shell: shell)
                }
                SettingsLink("Hakkında") {
                    SettingsAboutView()
                }
                if shell.ads.bannerVisible, !keyboard.visible {
                    BannerAdView(unitID: shell.ads.bannerUnitID)
                }
            }
            .padding(.horizontal, 20)
            .padding(.vertical, 8)
        }
        .background(YonababyColor.background)
        .navigationTitle("Ayarlar")
        .navigationBarTitleDisplayMode(.inline)
        .alert("Silme talebi", isPresented: $profile.confirmDeletion) {
            Button("Vazgeç", role: .cancel) {}
            Button("Talep oluştur", role: .destructive) {
                Task { await profile.requestDeletion() }
            }
        } message: {
            Text(ProfileCopy.deletionNote)
        }
    }
}

struct SettingsLink<Destination: View>: View {
    var title: String
    @ViewBuilder var destination: () -> Destination

    init(_ title: String, @ViewBuilder destination: @escaping () -> Destination) {
        self.title = title
        self.destination = destination
    }

    var body: some View {
        NavigationLink {
            destination()
        } label: {
            HStack {
                Text(title)
                    .font(YonababyFont.cardTitle)
                    .foregroundStyle(YonababyColor.ink)
                Spacer()
                Text("›")
                    .font(.system(size: 18))
                    .foregroundStyle(YonababyColor.deepFuchsia)
            }
            .padding(16)
            .frame(maxWidth: .infinity)
            .background(YonababyColor.white)
            .clipShape(RoundedRectangle(cornerRadius: 16))
            .overlay(RoundedRectangle(cornerRadius: 16).stroke(YonababyColor.border, lineWidth: 1))
        }
        .buttonStyle(.plain)
        .accessibilityLabel(title)
    }
}

struct SettingsToggle: View {
    var title: String
    var value: Bool
    var enabled = true
    var apply: (Bool) -> Void

    var body: some View {
        Toggle(title, isOn: Binding(get: { value }, set: apply))
            .disabled(!enabled)
            .tint(YonababyColor.accent)
            .accessibilityLabel(title)
    }
}
