import SwiftUI

struct SettingsView: View {
    @Bindable var profile: ProfileViewModel
    @Bindable var activity: ProfileActivityModel
    @Bindable var shell: AppModel
    @Environment(\.dismiss) private var dismiss
    @State private var keyboard = KeyboardObserver()

    var body: some View {
        ScrollView {
            VStack(alignment: .leading, spacing: 12) {
                Text("Yolculuğum")
                    .font(YonababyFont.sectionTitle)
                    .foregroundStyle(YonababyColor.ink)
                pregnancyCard
                menuGroup {
                    MenuRow(title: "Doğum Çantam") { shell.openBag() }
                    MenuRow(title: "Sağlık Takvimim") { shell.openPrenatal() }
                    MenuRow(title: "Bebeğimin ismi") { shell.namesOpen = true }
                    MenuRow(title: "Anı defterim") { shell.openJournal() }
                    MenuRow(title: "Favorilerim") {
                        shell.tab = .spirit
                        Task { await shell.spiritScreen.openFavorites() }
                    }
                }
                Text("Topluluğum")
                    .font(YonababyFont.sectionTitle)
                    .foregroundStyle(YonababyColor.ink)
                menuGroup {
                    MenuRow(title: "Topluluk hareketlerim") { openCommunity(.replies) }
                    MenuRow(title: "Konularım") { openCommunity(.topics) }
                    MenuRow(title: "Yorumlarım") { openCommunity(.comments) }
                    MenuRow(title: "Takip") { openCommunity(.following) }
                }
                Text("Hesap ve ayarlar")
                    .font(YonababyFont.sectionTitle)
                    .foregroundStyle(YonababyColor.ink)
                menuGroup {
                    SettingsLink("Profili düzenle") {
                        ProfileNameEdit(profile: profile, shell: shell)
                    }
                    SettingsLink("Hesap ve güvenlik") {
                        SettingsAccountView(profile: profile, shell: shell)
                    }
                    SettingsLink("Bildirim tercihleri") {
                        SettingsNoticeView(profile: profile, shell: shell)
                    }
                    SettingsLink("Uygulama tercihleri") {
                        SettingsPreferenceView(profile: profile, shell: shell)
                    }
                    SettingsLink("Gizlilik ve güvenlik") {
                        SettingsPrivacyView(profile: profile, shell: shell)
                    }
                    SettingsLink("Sıkça sorulan sorular") {
                        SettingsSupportView(shell: shell)
                    }
                    SettingsLink("Hakkında") {
                        SettingsAboutView()
                    }
                    if profile.isGuest == false {
                        Button {
                            profile.confirmDeletion = true
                        } label: {
                            menuLabel("Hesap silme talebi")
                        }
                        .buttonStyle(.plain)
                        .disabled(profile.saving)
                    }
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
        .yonababyBars()
        .alert("Silme talebi", isPresented: $profile.confirmDeletion) {
            Button("Vazgeç", role: .cancel) {}
            Button("Talep oluştur", role: .destructive) {
                Task { await profile.requestDeletion() }
            }
        } message: {
            Text(ProfileCopy.deletionNote)
        }
    }

    private var pregnancyCard: some View {
        let pregnancy = profile.pregnancy
        let born = pregnancy?.isBorn == true
        return Button {
            if born {
                shell.openStory()
            } else {
                shell.prepareDateEdit()
            }
        } label: {
            VStack(alignment: .leading, spacing: 12) {
                HStack(alignment: .top) {
                    VStack(alignment: .leading, spacing: 0) {
                        Text("BENİM YOLCULUĞUM")
                            .font(YonababyFont.bodySmall)
                            .foregroundStyle(YonababyColor.muted)
                            .tracking(1)
                        Text(journeyTitle(pregnancy))
                            .font(YonababyFont.screenTitle)
                            .foregroundStyle(YonababyColor.ink)
                            .multilineTextAlignment(.leading)
                    }
                    Spacer()
                    Text("🤰")
                        .font(.system(size: 25))
                        .frame(width: 48, height: 48)
                        .background(YonababyColor.white)
                        .clipShape(Circle())
                }
                if born {
                    if let birth = pregnancy?.birthDate?.nilIfEmpty {
                        Text("Doğum tarihi \(turkishDate(birth))")
                            .font(YonababyFont.bodySmall)
                            .foregroundStyle(YonababyColor.muted)
                    }
                    Text("Hamilelik hikâyesi  ›")
                        .font(YonababyFont.button)
                        .foregroundStyle(YonababyColor.deepFuchsia)
                } else if pregnancy?.week != nil {
                    let share = CGFloat(min(max(pregnancy?.week ?? 0, 0), 40)) / 40
                    GeometryReader { proxy in
                        ZStack(alignment: .leading) {
                            Capsule().fill(YonababyColor.white)
                            Capsule()
                                .fill(YonababyColor.fuchsia)
                                .frame(width: proxy.size.width * share)
                        }
                    }
                    .frame(height: 8)
                    if let due = pregnancy?.dueDate?.nilIfEmpty {
                        Text("Tahmini doğum \(turkishDate(due))")
                            .font(YonababyFont.bodySmall)
                            .foregroundStyle(YonababyColor.muted)
                    }
                    Text("Gebelik bilgilerini düzenle  ›")
                        .font(YonababyFont.button)
                        .foregroundStyle(YonababyColor.deepFuchsia)
                } else {
                    Text(pregnancy?.message?.nilIfEmpty ?? "Gebelik tarihini ekleyerek haftanı ve tahmini doğum tarihini görebilirsin.")
                        .font(YonababyFont.bodySmall)
                        .foregroundStyle(YonababyColor.muted)
                        .multilineTextAlignment(.leading)
                    Text("Gebelik bilgilerini düzenle  ›")
                        .font(YonababyFont.button)
                        .foregroundStyle(YonababyColor.deepFuchsia)
                }
            }
            .padding(20)
            .frame(maxWidth: .infinity, alignment: .leading)
            .background(YonababyColor.fuchsiaWash)
            .clipShape(RoundedRectangle(cornerRadius: 20))
        }
        .buttonStyle(.plain)
        .disabled(profile.saving)
    }

    private func menuGroup<Content: View>(@ViewBuilder content: () -> Content) -> some View {
        VStack(spacing: 0) {
            content()
        }
        .padding(.horizontal, 4)
        .padding(.vertical, 4)
        .frame(maxWidth: .infinity, alignment: .leading)
        .background(YonababyColor.white)
        .clipShape(RoundedRectangle(cornerRadius: 16))
    }

    private func openCommunity(_ tab: ProfileActivityTab) {
        Task { await activity.select(tab) }
        dismiss()
    }

    private func journeyTitle(_ pregnancy: PregnancyProfile?) -> String {
        if pregnancy?.isBorn == true {
            return pregnancy?.babyName?.nilIfEmpty ?? "Doğum kaydı"
        }
        if let week = pregnancy?.week, let day = pregnancy?.day {
            return "\(week). hafta, \(day). gün"
        }
        return "Gebelik bilgilerin"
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
            menuLabel(title)
        }
        .buttonStyle(.plain)
    }
}

struct SettingsToggle: View {
    var title: String
    var value: Bool
    var enabled = true
    var apply: (Bool) -> Void

    var body: some View {
        Toggle(isOn: Binding(get: { value }, set: apply)) {
            Text(title)
                .font(YonababyFont.bodyLarge)
                .foregroundStyle(YonababyColor.muted)
        }
        .disabled(!enabled)
        .tint(YonababyColor.accent)
        .accessibilityLabel(title)
    }
}

private func turkishDate(_ iso: String) -> String {
    let parts = iso.split(separator: "-")
    guard parts.count >= 3, let day = Int(parts[2].prefix(2)), let month = Int(parts[1]), let year = Int(parts[0]),
          (1...12).contains(month) else {
        return iso
    }
    let names = ["Ocak", "Şubat", "Mart", "Nisan", "Mayıs", "Haziran", "Temmuz", "Ağustos", "Eylül", "Ekim", "Kasım", "Aralık"]
    return "\(day) \(names[month - 1]) \(year)"
}
