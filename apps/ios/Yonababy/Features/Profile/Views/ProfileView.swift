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
                        Text(L10n.homeviewYukleniyor)
                            .font(YonababyFont.bodySmall)
                            .foregroundStyle(YonababyColor.muted)
                    }
                    if profile.account == nil && profile.busy == false {
                        Text(profile.notice ?? L10n.profileviewProfilAlinamadi)
                            .foregroundStyle(YonababyColor.ink)
                        Button(L10n.journallistviewYenidenDene) { Task { await reload() } }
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
                        coupleCard
                        ProfileActivitySection(activity: activity, userId: profile.account?.id ?? "") { topic, reply in
                            shell.forumReply = reply
                            shell.forumTopic = topic
                            shell.tab = .community
                        }
                        if profile.isGuest { accountCard }
                        if profile.showsSignOut {
                            SecondaryButton(title: L10n.settingsaccountviewCikisYap, enabled: !shell.busy && !profile.saving) {
                                Task { await shell.leave() }
                            }
                            .accessibilityLabel(L10n.settingsaccountviewCikisYap)
                        }
                    }
                }
                .padding(.horizontal, 20)
                .padding(.vertical, 12)
            }
            .background(YonababyColor.background)
            .navigationTitle(L10n.yonababyappProfil)
            .navigationBarTitleDisplayMode(.inline)
            .yonababyBars()
            .toolbar {
                ToolbarItem(placement: .topBarTrailing) {
                    NavigationLink {
                        SettingsView(profile: profile, shell: shell)
                    } label: {
                        Image(systemName: "gearshape")
                            .foregroundStyle(YonababyColor.muted)
                    }
                    .accessibilityLabel(L10n.settingsviewAyarlar)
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
                Text(profile.isGuest ? L10n.profileviewMisafirOturumu : (profile.account?.displayName ?? ""))
                    .font(YonababyFont.sectionTitle)
                    .foregroundStyle(YonababyColor.ink)
                    .lineLimit(2)
                if profile.isGuest == false, let forumName = activity.nickname?.nilIfEmpty {
                    Text(L10n.profileviewForumAdi(String(describing: forumName)))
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
                if profile.isGuest == false {
                    NavigationLink {
                        ProfileNameEdit(profile: profile, shell: shell)
                    } label: {
                        Text(L10n.settingsviewProfiliDuzenle)
                            .font(YonababyFont.button)
                            .foregroundStyle(YonababyColor.deepFuchsia)
                    }
                    .buttonStyle(.plain)
                }
            }
            Spacer(minLength: 0)
        }
    }

    private var coupleCard: some View {
        Button {
            shell.coupleOpen = true
        } label: {
            HStack(spacing: 14) {
                Image(systemName: "heart.fill")
                    .foregroundStyle(YonababyColor.deepFuchsia)
                    .frame(width: 46, height: 46)
                    .background(YonababyColor.fuchsiaWash)
                    .clipShape(RoundedRectangle(cornerRadius: 14))
                    .accessibilityHidden(true)
                VStack(alignment: .leading, spacing: 2) {
                    Text(L10n.profileviewEsiniDavetEt)
                        .font(YonababyFont.cardTitle)
                        .foregroundStyle(YonababyColor.ink)
                    Text(L10n.profileviewGebelikYolculugunuEsinlePaylas)
                        .font(YonababyFont.bodySmall)
                        .foregroundStyle(YonababyColor.muted)
                }
                .multilineTextAlignment(.leading)
                Spacer(minLength: 0)
                Text(L10n.commonDisclosure)
                    .font(YonababyFont.rowChevron)
                    .foregroundStyle(YonababyColor.deepFuchsia)
                    .accessibilityHidden(true)
            }
            .padding(16)
            .settingsCard()
        }
        .buttonStyle(.plain)
        .accessibilityIdentifier("profile.couple")
    }

    private var accountCard: some View {
        VStack(alignment: .leading, spacing: 0) {
            MenuRow(title: L10n.onboardingviewHesapOlustur) { shell.openAccountEntry(.register) }
                .settingsCard()
            QuietLink(title: L10n.profileviewZatenHesabimVarGirisYap, enabled: !shell.busy) {
                shell.openAccountEntry(.login)
            }
        }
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
    @Environment(\.dismiss) private var dismiss

    var body: some View {
        ScrollView {
            VStack(alignment: .leading, spacing: 12) {
                if profile.saving {
                    Text(L10n.profileviewKaydediliyor)
                        .font(YonababyFont.bodyLarge)
                        .foregroundStyle(YonababyColor.muted)
                }
                Text(L10n.profileviewSeniVeGebelikYolculugunuDogruSekildeKarsilamakIcin)
                    .font(YonababyFont.bodySmall)
                    .foregroundStyle(YonababyColor.muted)
                field(L10n.profileviewAd, text: $given)
                field(L10n.profileviewSoyad, text: $family)
                if profile.isGuest == false {
                    Text(profile.account?.email?.nilIfEmpty ?? L10n.settingscatalogEPostaKayitliDegil)
                        .font(YonababyFont.bodyLarge)
                        .foregroundStyle(YonababyColor.ink)
                    if let line = ProfileCopy.verification(profile.account?.emailVerified) {
                        Text(line)
                            .font(YonababyFont.bodySmall)
                            .foregroundStyle(YonababyColor.muted)
                    }
                }
                if let notice = profile.notice?.nilIfEmpty {
                    Text(notice)
                        .font(YonababyFont.bodySmall)
                        .foregroundStyle(YonababyColor.error)
                }
                PrimaryButton(title: L10n.hospitalbagviewKaydet, enabled: !profile.saving) {
                    Task { await save() }
                }
            }
            .padding(24)
        }
        .background(YonababyColor.background)
        .navigationTitle(L10n.settingsviewProfiliDuzenle)
        .navigationBarTitleDisplayMode(.inline)
        .yonababyBars()
        .onAppear {
            profile.notice = nil
            split()
        }
    }

    private func field(_ title: String, text: Binding<String>) -> some View {
        VStack(alignment: .leading, spacing: 4) {
            Text(title)
                .font(YonababyFont.bodySmall)
                .foregroundStyle(YonababyColor.muted)
                .accessibilityHidden(true)
            TextField(title, text: text)
                .yonababyField()
                .textInputAutocapitalization(.words)
        }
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
            profile.notice = L10n.profileviewAdGecersizKarakterIceriyor
            return
        }
        profile.name = [given, family]
            .map { $0.trimmingCharacters(in: .whitespacesAndNewlines) }
            .filter { $0.isEmpty == false }
            .joined(separator: " ")
        if await profile.saveName() {
            shell.rememberName(profile.account?.displayName)
            dismiss()
        }
    }
}

private func monogram(_ name: String) -> String {
    let trimmed = name.trimmingCharacters(in: .whitespacesAndNewlines)
    guard let letter = trimmed.first(where: { $0.isLetter }) else { return "•" }
    return String(letter).uppercased(with: L10n.locale)
}

private func weekLine(_ week: Int, _ trimester: Int?) -> String {
    if let trimester, (1...3).contains(trimester) {
        return L10n.profileviewHaftaTrimester(String(describing: week), String(describing: trimester))
    }
    return L10n.homeviewHaftad56d40(String(describing: week))
}
