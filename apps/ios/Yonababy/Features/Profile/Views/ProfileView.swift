import SwiftUI

struct ProfileView: View {
    @Bindable var profile: ProfileViewModel
    @Bindable var activity: ProfileActivityModel
    @Bindable var shell: AppModel

    var body: some View {
        NavigationStack {
            ScrollView {
                VStack(alignment: .leading, spacing: 20) {
                    if profile.busy {
                        Text("Yükleniyor")
                            .font(YonababyFont.bodySmall)
                            .foregroundStyle(YonababyColor.muted)
                    }
                    if profile.account == nil && profile.busy == false {
                        Text(profile.notice ?? "Profil alınamadı.")
                            .foregroundStyle(YonababyColor.ink)
                        Button("Yeniden dene") { Task { await reload() } }
                            .foregroundStyle(YonababyColor.accent)
                    } else if profile.account != nil {
                        header
                        if let notice = profile.notice?.nilIfEmpty {
                            Text(notice)
                                .font(YonababyFont.bodySmall)
                                .foregroundStyle(YonababyColor.ink)
                                .frame(maxWidth: .infinity, alignment: .leading)
                                .padding(16)
                                .background(YonababyColor.sageWash)
                                .clipShape(RoundedRectangle(cornerRadius: 14))
                        }
                        ProfileActivitySection(activity: activity, userId: profile.account?.id ?? "") { topic, reply in
                            shell.forumReply = reply
                            shell.forumTopic = topic
                            shell.tab = .community
                        }
                        accountCard
                        if profile.showsSignOut {
                            SecondaryButton(title: "Çıkış Yap", enabled: !shell.busy && !profile.saving) {
                                Task { await shell.leave() }
                            }
                            .accessibilityLabel("Çıkış Yap")
                        }
                    }
                }
                .padding(.horizontal, 20)
                .padding(.vertical, 12)
            }
            .background(YonababyColor.background)
            .navigationTitle("Profil")
            .navigationBarTitleDisplayMode(.inline)
            .yonababyBars()
            .toolbar {
                ToolbarItem(placement: .topBarTrailing) {
                    NavigationLink {
                        SettingsView(profile: profile, activity: activity, shell: shell)
                    } label: {
                        Image(systemName: "gearshape")
                            .foregroundStyle(YonababyColor.muted)
                    }
                    .accessibilityLabel("Ayarlar")
                }
            }
            .sheet(isPresented: $shell.accountAuth) {
                OnboardingView(model: shell)
            }
            .sheet(isPresented: $shell.coupleOpen) {
                CoupleInviteView(model: shell.coupleScreen, userId: shell.session?.userId ?? "") {
                    shell.openAccountEntry(.register)
                }
            }
            .onChange(of: shell.accountAuth) { _, open in
                if !open {
                    Task { await reload() }
                    if shell.resumeCouple {
                        shell.resumeCouple = false
                        shell.coupleOpen = true
                    }
                }
            }
            .task {
                await reload()
                await activity.open(guest: profile.isGuest, userId: profile.account?.id ?? "")
            }
            .refreshable {
                await reload()
                await activity.refresh(guest: profile.isGuest, userId: profile.account?.id ?? "")
            }
        }
    }

    private var header: some View {
        HStack(alignment: .center, spacing: 16) {
            Text(monogram(profile.account?.displayName ?? ""))
                .font(YonababyFont.heroTitle)
                .foregroundStyle(YonababyColor.deepFuchsia)
                .frame(width: 72, height: 72)
                .background(YonababyColor.fuchsiaWash)
                .clipShape(Circle())
            VStack(alignment: .leading, spacing: 4) {
                Text(profile.isGuest ? "Misafir oturumu" : (profile.account?.displayName ?? ""))
                    .font(YonababyFont.sectionTitle)
                    .foregroundStyle(YonababyColor.ink)
                    .lineLimit(2)
                if profile.isGuest == false, let forumName = activity.nickname?.nilIfEmpty {
                    Text("Forum adı: \(forumName)")
                        .font(YonababyFont.bodySmall)
                        .foregroundStyle(YonababyColor.muted)
                        .lineLimit(1)
                }
                if profile.isGuest == false, let week = profile.pregnancy?.week {
                    Text(weekLine(week, profile.pregnancy?.trimester))
                        .font(YonababyFont.bodySmall)
                        .foregroundStyle(YonababyColor.muted)
                        .lineLimit(2)
                }
                Button {
                    shell.coupleOpen = true
                } label: {
                    Text("Eşini davet et")
                        .font(YonababyFont.button)
                        .foregroundStyle(YonababyColor.deepFuchsia)
                }
                .buttonStyle(.plain)
                .accessibilityIdentifier("profile.couple")
                if profile.isGuest == false {
                    NavigationLink {
                        ProfileNameEdit(profile: profile, shell: shell)
                    } label: {
                        Text("Profili düzenle")
                            .font(YonababyFont.button)
                            .foregroundStyle(YonababyColor.deepFuchsia)
                    }
                    .buttonStyle(.plain)
                }
            }
            Spacer(minLength: 0)
        }
        .accessibilityElement(children: .combine)
    }

    private var accountCard: some View {
        VStack(alignment: .leading, spacing: 0) {
            if profile.isGuest {
                Button {
                    shell.openAccountEntry(.register)
                } label: {
                    menuLabel("Hesap oluştur")
                }
                .buttonStyle(.plain)
                QuietLink(title: "Zaten hesabım var — Giriş yap", enabled: !shell.busy) {
                    shell.openAccountEntry(.login)
                }
            } else {
                Text(profile.account?.hasGoogle == true ? "Google hesabı bağlı" : "Hesabın aktif")
                    .font(YonababyFont.bodySmall)
                    .foregroundStyle(YonababyColor.muted)
                    .padding(.horizontal, 12)
                    .padding(.vertical, 14)
            }
        }
        .frame(maxWidth: .infinity, alignment: .leading)
        .padding(.horizontal, 4)
        .padding(.vertical, 4)
        .background(YonababyColor.white)
        .clipShape(RoundedRectangle(cornerRadius: 16))
    }

    private func reload() async {
        if await profile.load() == .unauthorized {
            shell.signOut()
        }
    }
}

struct ProfileNameEdit: View {
    @Bindable var profile: ProfileViewModel
    @Bindable var shell: AppModel
    @State private var given = ""
    @State private var family = ""

    var body: some View {
        ScrollView {
            VStack(alignment: .leading, spacing: 12) {
                if profile.saving {
                    Text("Kaydediliyor.")
                        .font(YonababyFont.bodyLarge)
                        .foregroundStyle(YonababyColor.muted)
                }
                Text("Profil")
                    .font(YonababyFont.screenTitle)
                    .foregroundStyle(YonababyColor.ink)
                Text("Seni ve gebelik yolculuğunu doğru şekilde karşılamak için bilgilerini güncel tutabilirsin.")
                    .font(YonababyFont.bodySmall)
                    .foregroundStyle(YonababyColor.muted)
                TextField("Ad", text: $given)
                    .yonababyField()
                    .textInputAutocapitalization(.words)
                TextField("Soyad", text: $family)
                    .yonababyField()
                    .textInputAutocapitalization(.words)
                if profile.isGuest == false {
                    Text(profile.account?.email?.nilIfEmpty ?? "E-posta kayıtlı değil")
                        .font(YonababyFont.bodyLarge)
                        .foregroundStyle(YonababyColor.ink)
                    if let line = ProfileCopy.verification(profile.account?.emailVerified) {
                        Text(line)
                            .font(YonababyFont.bodySmall)
                            .foregroundStyle(YonababyColor.muted)
                    }
                }
                Text("Profil görseli yüklenmez. Varsayılan görsel kullanılır.")
                    .font(YonababyFont.bodySmall)
                    .foregroundStyle(YonababyColor.muted)
                if let notice = profile.notice?.nilIfEmpty {
                    Text(notice)
                        .font(YonababyFont.bodySmall)
                        .foregroundStyle(YonababyColor.error)
                }
                PrimaryButton(title: "Kaydet", enabled: !profile.saving) {
                    Task { await save() }
                }
            }
            .padding(24)
        }
        .background(YonababyColor.background)
        .navigationTitle("Profili düzenle")
        .navigationBarTitleDisplayMode(.inline)
        .yonababyBars()
        .onAppear(perform: split)
    }

    private func split() {
        let name = profile.name.trimmingCharacters(in: .whitespacesAndNewlines)
        guard let space = name.lastIndex(of: " "), space > name.startIndex else {
            given = name
            family = ""
            return
        }
        given = String(name[..<space])
        family = String(name[name.index(after: space)...])
    }

    private func save() async {
        if given.unicodeScalars.contains(where: { $0.value < 32 }) || family.unicodeScalars.contains(where: { $0.value < 32 }) {
            profile.notice = "Ad geçersiz karakter içeriyor."
            return
        }
        profile.name = [given, family]
            .map { $0.trimmingCharacters(in: .whitespacesAndNewlines) }
            .filter { $0.isEmpty == false }
            .joined(separator: " ")
        if await profile.saveName() {
            shell.rememberName(profile.account?.displayName)
        }
    }
}

private func monogram(_ name: String) -> String {
    let trimmed = name.trimmingCharacters(in: .whitespacesAndNewlines)
    guard let letter = trimmed.first(where: { $0.isLetter }) else { return "•" }
    return String(letter).uppercased(with: Locale(identifier: "tr"))
}

private func weekLine(_ week: Int, _ trimester: Int?) -> String {
    if let trimester, (1...3).contains(trimester) {
        return "\(week). hafta · \(trimester). trimester"
    }
    return "\(week). hafta"
}
