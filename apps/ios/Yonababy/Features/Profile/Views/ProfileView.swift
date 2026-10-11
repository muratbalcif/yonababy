import SwiftUI

struct ProfileView: View {
    @Bindable var profile: ProfileViewModel
    @Bindable var activity: ProfileActivityModel
    @Bindable var shell: AppModel

    var body: some View {
        NavigationStack {
            ScrollView {
                VStack(alignment: .leading, spacing: 16) {
                    if profile.busy && profile.account == nil {
                        ProgressView("Yükleniyor")
                            .frame(maxWidth: .infinity)
                    } else if profile.account == nil {
                        Text(profile.notice ?? "Profil alınamadı.")
                            .foregroundStyle(YonababyColor.ink)
                        Button("Yeniden dene") { Task { await open() } }
                            .foregroundStyle(YonababyColor.accent)
                    } else {
                        header
                        ProfileActivitySection(activity: activity, userId: profile.account?.id ?? "") { topic, reply in
                            shell.forumReply = reply
                            shell.forumTopic = topic
                            shell.tab = .community
                        }
                        journey
                        communityMenu
                        accountMenu
                        pregnancyCard
                        nameCard
                        NavigationLink {
                            SettingsView(profile: profile, shell: shell)
                        } label: {
                            HStack {
                                Text("Ayarlar")
                                    .font(YonababyFont.cardTitle)
                                    .foregroundStyle(YonababyColor.ink)
                                Spacer()
                                Text("›")
                                    .font(.system(size: 18))
                                    .foregroundStyle(YonababyColor.deepFuchsia)
                            }
                            .padding(16)
                            .background(YonababyColor.white)
                            .clipShape(RoundedRectangle(cornerRadius: 16))
                            .overlay(RoundedRectangle(cornerRadius: 16).stroke(YonababyColor.border, lineWidth: 1))
                        }
                        .buttonStyle(.plain)
                        .accessibilityHint("Ayarları aç")
                        if let notice = profile.notice {
                            Text(notice).font(YonababyFont.bodySmall).foregroundStyle(YonababyColor.ink)
                        }
                        if profile.showsSignOut {
                            Button("Hesap silme talebi") { profile.confirmDeletion = true }
                                .font(YonababyFont.cardTitle)
                                .frame(maxWidth: .infinity, minHeight: 48)
                                .foregroundStyle(YonababyColor.accent)
                            Button("Çıkış Yap") { Task { await shell.leave() } }
                                .font(YonababyFont.cardTitle)
                                .frame(maxWidth: .infinity, minHeight: 48)
                                .foregroundStyle(YonababyColor.accent)
                                .accessibilityLabel("Çıkış Yap")
                        }
                    }
                }
                .padding(20)
            }
            .background(YonababyColor.background)
            .navigationTitle("Profil")
            .alert("Silme talebi", isPresented: $profile.confirmDeletion) {
                Button("Vazgeç", role: .cancel) {}
                Button("Talep oluştur", role: .destructive) { Task { await profile.requestDeletion() } }
            } message: {
                Text(ProfileCopy.deletionNote)
            }
            .task {
                await open()
                await activity.open(guest: profile.isGuest, userId: profile.account?.id ?? "")
            }
            .refreshable {
                await open()
                await activity.refresh(guest: profile.isGuest, userId: profile.account?.id ?? "")
            }
        }
    }

    private var header: some View {
        VStack(alignment: .leading, spacing: 6) {
            Text(profile.isGuest ? "Misafir oturumu" : (profile.account?.displayName?.nilIfEmpty ?? "Hesap"))
                .font(YonababyFont.sectionTitle)
                .foregroundStyle(YonababyColor.ink)
            if profile.isGuest == false, let forumName = activity.nickname?.nilIfEmpty {
                Text("Forum adı: \(forumName)")
                    .font(YonababyFont.body)
                    .foregroundStyle(YonababyColor.muted)
            }
            if profile.isGuest == false, let week = profile.pregnancy?.week {
                let trimester = profile.pregnancy?.trimester
                Text(trimester.map { $0 >= 1 && $0 <= 3 ? "\(week). hafta · \($0). trimester" : "\(week). hafta" } ?? "\(week). hafta")
                    .font(YonababyFont.body)
                    .foregroundStyle(YonababyColor.muted)
            }
            Text(profile.isGuest ? ProfileCopy.guest : ProfileCopy.registered)
                .font(YonababyFont.bodyLarge)
                .foregroundStyle(YonababyColor.muted)
            if profile.isGuest == false, let email = profile.account?.email?.nilIfEmpty {
                Text(email).font(YonababyFont.body).foregroundStyle(YonababyColor.muted)
            }
            if let line = ProfileCopy.verification(profile.account?.emailVerified) {
                Text(line).font(YonababyFont.bodySmall).foregroundStyle(YonababyColor.muted)
            }
            if profile.account?.hasPassword == true {
                Text("Parola ile giriş bu hesapta kayıtlı.").font(YonababyFont.bodySmall).foregroundStyle(YonababyColor.muted)
            }
            if profile.account?.hasGoogle == true {
                Text("Google ile giriş bu hesapta kayıtlı.").font(YonababyFont.bodySmall).foregroundStyle(YonababyColor.muted)
            }
        }
        .accessibilityElement(children: .combine)
    }

    private var pregnancyCard: some View {
        YonababyCard {
            VStack(alignment: .leading, spacing: 8) {
                Text("Gebelik")
                    .font(YonababyFont.cardTitle)
                    .foregroundStyle(YonababyColor.ink)
                if let pregnancy = profile.pregnancy, pregnancy.isBorn {
                    Text("Doğum kaydı")
                        .foregroundStyle(YonababyColor.ink)
                    if let birth = pregnancy.birthDate?.nilIfEmpty {
                        Text("Doğum tarihi \(birth)")
                            .font(YonababyFont.body)
                            .foregroundStyle(YonababyColor.muted)
                    }
                    if let baby = pregnancy.babyName?.nilIfEmpty {
                        Text(baby).font(YonababyFont.body).foregroundStyle(YonababyColor.muted)
                    }
                    Button(BirthRules.defaultTitle) { shell.openStory() }
                        .font(YonababyFont.cardTitle)
                        .foregroundStyle(YonababyColor.accent)
                } else if let pregnancy = profile.pregnancy, let week = pregnancy.week, let day = pregnancy.day {
                    Text("\(week). hafta, \(day). gün")
                        .foregroundStyle(YonababyColor.ink)
                    if let due = pregnancy.dueDate?.nilIfEmpty {
                        Text("Tahmini doğum \(due)")
                            .font(YonababyFont.body)
                            .foregroundStyle(YonababyColor.muted)
                    }
                    if let baby = pregnancy.babyName?.nilIfEmpty {
                        Text(baby).font(YonababyFont.body).foregroundStyle(YonababyColor.muted)
                    }
                } else if profile.pregnancyMissing {
                    Text(ProfileCopy.missingPregnancy).foregroundStyle(YonababyColor.muted)
                }
                if profile.pregnancy?.isBorn != true {
                    Button("Gebelik tarihi") { shell.prepareDateEdit() }
                        .font(YonababyFont.cardTitle)
                        .foregroundStyle(YonababyColor.accent)
                        .accessibilityLabel("Gebelik tarihini düzenle")
                }
            }
        }
    }

    private var nameCard: some View {
        YonababyCard {
            VStack(alignment: .leading, spacing: 8) {
                Text("Görünen ad")
                    .font(YonababyFont.cardTitle)
                    .foregroundStyle(YonababyColor.ink)
                TextField("Görünen ad", text: $profile.name)
                    .textFieldStyle(.roundedBorder)
                    .accessibilityLabel("Görünen ad")
                Button(profile.saving ? "Kaydediliyor" : "Adı kaydet") {
                    Task {
                        if await profile.saveName() {
                            shell.rememberName(profile.account?.displayName)
                        }
                    }
                }
                .disabled(profile.saving)
                .foregroundStyle(YonababyColor.accent)
            }
        }
    }

    private var journey: some View {
        VStack(alignment: .leading, spacing: 8) {
            Text("Yolculuğum").font(YonababyFont.sectionTitle).foregroundStyle(YonababyColor.ink)
            menuButton("Gebelik bilgilerim") { shell.prepareDateEdit() }
            menuButton("Doğum Çantam") { shell.openBag() }
            menuButton("Sağlık Takvimim") { shell.openPrenatal() }
            menuButton("Bebeğimin ismi") { shell.namesOpen = true }
            menuButton("Anı defterim") { shell.openJournal() }
            menuButton("Favorilerim") {
                shell.tab = .spirit
                Task { await shell.spiritScreen.openFavorites() }
            }
        }
    }

    private var communityMenu: some View {
        VStack(alignment: .leading, spacing: 8) {
            Text("Topluluğum").font(YonababyFont.sectionTitle).foregroundStyle(YonababyColor.ink)
            menuButton("Topluluk hareketlerim") { Task { await activity.select(.replies) } }
            menuButton("Konularım") { Task { await activity.select(.topics) } }
            menuButton("Yorumlarım") { Task { await activity.select(.comments) } }
            menuButton("Takip ettiklerim") { Task { await activity.select(.following) } }
        }
    }

    private var accountMenu: some View {
        VStack(alignment: .leading, spacing: 8) {
            Text("Hesap ve ayarlar").font(YonababyFont.sectionTitle).foregroundStyle(YonababyColor.ink)
            SettingsLink("Profil düzenle") { SettingsAccountView(profile: profile, shell: shell) }
            SettingsLink("Bildirim tercihleri") { SettingsNoticeView(profile: profile, shell: shell) }
            SettingsLink("Gizlilik ve güvenlik") { SettingsPrivacyView(profile: profile, shell: shell) }
            SettingsLink("Yardım ve destek") { SettingsSupportView(shell: shell) }
        }
    }

    private func menuButton(_ title: String, action: @escaping () -> Void) -> some View {
        Button(action: action) {
            HStack {
                Text(title).font(YonababyFont.bodySmall).foregroundStyle(YonababyColor.ink)
                Spacer()
                Text("›").font(.system(size: 18)).foregroundStyle(YonababyColor.deepFuchsia)
            }
            .padding(16)
            .frame(maxWidth: .infinity, minHeight: 48)
            .background(YonababyColor.white)
            .clipShape(RoundedRectangle(cornerRadius: 16))
            .overlay(RoundedRectangle(cornerRadius: 16).stroke(YonababyColor.border, lineWidth: 1))
        }
        .buttonStyle(.plain)
        .accessibilityLabel(title)
    }

    private func open() async {
        if await profile.load() == .unauthorized {
            shell.signOut()
        }
    }
}
