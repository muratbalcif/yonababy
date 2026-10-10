import SwiftUI

struct SettingsView: View {
    @Bindable var profile: ProfileViewModel
    @Bindable var shell: AppModel
    @State private var keyboard = KeyboardObserver()

    var body: some View {
        ScrollView {
            VStack(alignment: .leading, spacing: 16) {
                Text("İçerik tercihleri")
                    .font(.title3.weight(.semibold))
                    .foregroundStyle(YonababyColor.ink)
                if let preferences = profile.preferences {
                    toggle("Gelişim", preferences.growth) { next in
                        var copy = preferences
                        copy.growth = next
                        await save(copy)
                    }
                    toggle("Manevi içerik", preferences.spirit) { next in
                        var copy = preferences
                        copy.spirit = next
                        await save(copy)
                    }
                    toggle("Bakım", preferences.care) { next in
                        var copy = preferences
                        copy.care = next
                        await save(copy)
                    }
                    toggle("Anı defteri", preferences.journal) { next in
                        var copy = preferences
                        copy.journal = next
                        await save(copy)
                    }
                } else {
                    Text(profile.notice ?? "Tercihler alınamadı.")
                        .foregroundStyle(YonababyColor.ink)
                    Button("Yeniden dene") { Task { _ = await profile.load() } }
                        .foregroundStyle(YonababyColor.accent)
                }
                if shell.ads.privacyOptions {
                    Button("Reklam gizlilik seçenekleri") { Task { await shell.ads.showPrivacyOptions() } }
                        .font(.body.weight(.semibold))
                        .foregroundStyle(YonababyColor.accent)
                }
                Button("Bildirimler") { shell.explainNotices = true }
                    .font(.body.weight(.semibold))
                    .foregroundStyle(YonababyColor.accent)
                    .accessibilityHint("Sistem izni bu düğmeden sonra sorulur")
                if profile.isGuest == false {
                    deletion
                }
                if let notice = profile.notice {
                    Text(notice).font(.footnote).foregroundStyle(YonababyColor.ink)
                }
                if shell.ads.bannerVisible, !keyboard.visible {
                    BannerAdView(unitID: shell.ads.bannerUnitID)
                }
            }
            .padding(20)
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

    private func toggle(_ title: String, _ value: Bool, apply: @escaping (Bool) async -> Void) -> some View {
        Toggle(title, isOn: Binding(
            get: { value },
            set: { next in Task { await apply(next) } }
        ))
        .disabled(profile.saving)
        .tint(YonababyColor.accent)
        .accessibilityLabel(title)
    }

    private var deletion: some View {
        VStack(alignment: .leading, spacing: 8) {
            Text(ProfileCopy.deletionNote)
                .font(.footnote)
                .foregroundStyle(YonababyColor.muted)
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
                    .foregroundStyle(YonababyColor.accent)
                    .accessibilityHint("Hesap hemen silinmez")
            }
        }
    }

    private func save(_ next: ProfilePreferences) async {
        if await profile.savePreferences(next) {
            await shell.reloadHome()
        }
    }
}
