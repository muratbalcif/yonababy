import SwiftUI

struct ProfileView: View {
    @Bindable var profile: ProfileViewModel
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
                        pregnancyCard
                        nameCard
                        NavigationLink {
                            SettingsView(profile: profile, shell: shell)
                        } label: {
                            HStack {
                                Text("Ayarlar")
                                    .font(.system(size: 14))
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
                        .accessibilityHint("İçerik tercihlerini aç")
                        if let notice = profile.notice {
                            Text(notice).font(.footnote).foregroundStyle(YonababyColor.ink)
                        }
                        if profile.showsSignOut {
                            Button("Çıkış Yap") { Task { await shell.leave() } }
                                .font(.body.weight(.semibold))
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
            .task { await open() }
            .refreshable { await open() }
        }
    }

    private var header: some View {
        VStack(alignment: .leading, spacing: 6) {
            Text(profile.isGuest ? "Misafir oturumu" : (profile.account?.displayName?.nilIfEmpty ?? "Hesap"))
                .font(.title2.weight(.semibold))
                .foregroundStyle(YonababyColor.ink)
            Text(profile.isGuest ? ProfileCopy.guest : ProfileCopy.registered)
                .font(.body)
                .foregroundStyle(YonababyColor.muted)
            if profile.isGuest == false, let email = profile.account?.email?.nilIfEmpty {
                Text(email).font(.subheadline).foregroundStyle(YonababyColor.muted)
            }
            if let line = ProfileCopy.verification(profile.account?.emailVerified) {
                Text(line).font(.footnote).foregroundStyle(YonababyColor.muted)
            }
            if profile.account?.hasPassword == true {
                Text("Parola ile giriş bu hesapta kayıtlı.").font(.footnote).foregroundStyle(YonababyColor.muted)
            }
            if profile.account?.hasGoogle == true {
                Text("Google ile giriş bu hesapta kayıtlı.").font(.footnote).foregroundStyle(YonababyColor.muted)
            }
        }
        .accessibilityElement(children: .combine)
    }

    private var pregnancyCard: some View {
        YonababyCard {
            VStack(alignment: .leading, spacing: 8) {
                Text("Gebelik")
                    .font(.headline)
                    .foregroundStyle(YonababyColor.ink)
                if let pregnancy = profile.pregnancy, pregnancy.isBorn {
                    Text("Doğum kaydı")
                        .foregroundStyle(YonababyColor.ink)
                    if let birth = pregnancy.birthDate?.nilIfEmpty {
                        Text("Doğum tarihi \(birth)")
                            .font(.subheadline)
                            .foregroundStyle(YonababyColor.muted)
                    }
                    if let baby = pregnancy.babyName?.nilIfEmpty {
                        Text(baby).font(.subheadline).foregroundStyle(YonababyColor.muted)
                    }
                    Button(BirthRules.defaultTitle) { shell.openStory() }
                        .font(.body.weight(.semibold))
                        .foregroundStyle(YonababyColor.accent)
                } else if let pregnancy = profile.pregnancy, let week = pregnancy.week, let day = pregnancy.day {
                    Text("\(week). hafta, \(day). gün")
                        .foregroundStyle(YonababyColor.ink)
                    if let due = pregnancy.dueDate?.nilIfEmpty {
                        Text("Tahmini doğum \(due)")
                            .font(.subheadline)
                            .foregroundStyle(YonababyColor.muted)
                    }
                    if let baby = pregnancy.babyName?.nilIfEmpty {
                        Text(baby).font(.subheadline).foregroundStyle(YonababyColor.muted)
                    }
                } else if profile.pregnancyMissing {
                    Text(ProfileCopy.missingPregnancy).foregroundStyle(YonababyColor.muted)
                }
                if profile.pregnancy?.isBorn != true {
                    Button("Gebelik tarihi") { shell.prepareDateEdit() }
                        .font(.body.weight(.semibold))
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
                    .font(.headline)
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

    private func open() async {
        if await profile.load() == .unauthorized {
            shell.signOut()
        }
    }
}
