import SwiftUI

struct SettingsView: View {
    @Bindable var profile: ProfileViewModel
    @Bindable var activity: ProfileActivityModel
    @Bindable var shell: AppModel
    @Environment(\.dismiss) private var dismiss
    @State private var keyboard = KeyboardObserver()

   
    var body: some View {
        GeometryReader { geometry in
            ScrollView(.vertical) {
                VStack(alignment: .leading, spacing: 12) {
                    Text(L10n.settingsviewYolculugum)
                        .font(YonababyFont.sectionTitle)
                        .foregroundStyle(YonababyColor.ink)

                    pregnancyCard

                    menuGroup {
                        MenuRow(title: L10n.hospitalbagviewDogumCantam) {
                            shell.openBag()
                        }
                        MenuRow(title: L10n.settingsviewSaglikTakvimim) {
                            shell.openPrenatal()
                        }
                        MenuRow(title: L10n.babyworldviewBebegiminIsmi) {
                            shell.namesOpen = true
                        }
                        MenuRow(title: L10n.settingsviewAniDefterim) {
                            shell.openJournal()
                        }
                        MenuRow(title: L10n.settingsviewFavorilerim) {
                            shell.tab = .spirit
                            Task {
                                await shell.spiritScreen.openFavorites()
                            }
                        }
                    }

                    Text(L10n.settingsviewToplulugum)
                        .font(YonababyFont.sectionTitle)
                        .foregroundStyle(YonababyColor.ink)

                    menuGroup {
                        MenuRow(title: L10n.settingsviewToplulukHareketlerim) {
                            openCommunity(.replies)
                        }
                        MenuRow(title: L10n.profileactivitymodelKonularim) {
                            openCommunity(.topics)
                        }
                        MenuRow(title: L10n.profileactivitymodelYorumlarim) {
                            openCommunity(.comments)
                        }
                        MenuRow(title: L10n.profileactivitymodelTakip) {
                            openCommunity(.following)
                        }
                    }

                    Text(L10n.settingsviewHesapVeAyarlar)
                        .font(YonababyFont.sectionTitle)
                        .foregroundStyle(YonababyColor.ink)

                    menuGroup {
                        SettingsLink(L10n.settingsviewProfiliDuzenle) {
                            ProfileNameEdit(profile: profile, shell: shell)
                        }
                        SettingsLink(L10n.settingscatalogHesapVeGuvenlik) {
                            SettingsAccountView(profile: profile, shell: shell)
                        }
                        SettingsLink(L10n.settingsviewBildirimTercihleri) {
                            SettingsNoticeView(profile: profile, shell: shell)
                        }
                        SettingsLink(L10n.settingscatalogUygulamaTercihleri) {
                            SettingsPreferenceView(profile: profile, shell: shell)
                        }
                        SettingsLink(L10n.settingsviewGizlilikVeGuvenlik) {
                            SettingsPrivacyView(profile: profile, shell: shell)
                        }
                        SettingsLink(L10n.settingsviewSikcaSorulanSorular) {
                            SettingsSupportView(shell: shell)
                        }
                        SettingsLink(L10n.settingscatalogHakkinda) {
                            SettingsAboutView()
                        }

                        if profile.isGuest == false {
                            Button {
                                profile.confirmDeletion = true
                            } label: {
                                menuLabel(L10n.settingsviewHesapSilmeTalebi)
                            }
                            .buttonStyle(.plain)
                            .disabled(profile.saving)
                        }
                    }
                }
                .frame(
                    width: max(0, geometry.size.width - 40),
                    alignment: .leading
                )
                .padding(.horizontal, 20)
                .padding(.vertical, 8)

                // Reklam, menülerin genişliğini etkilemesin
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
        .navigationTitle(L10n.settingsviewAyarlar)
        .navigationBarTitleDisplayMode(.inline)
        .yonababyBars()
        .alert(
            L10n.settingsviewSilmeTalebi,
            isPresented: $profile.confirmDeletion
        ) {
            Button(L10n.yonababyappVazgec, role: .cancel) {}

            Button(
                L10n.settingsviewTalepOlustur,
                role: .destructive
            ) {
                Task {
                    await profile.requestDeletion()
                }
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
                        Text(L10n.settingsviewBenimYolculugum)
                            .font(YonababyFont.bodySmall)
                            .foregroundStyle(YonababyColor.muted)
                            .tracking(1)
                        Text(journeyTitle(pregnancy))
                            .font(YonababyFont.screenTitle)
                            .foregroundStyle(YonababyColor.ink)
                            .multilineTextAlignment(.leading)
                    }
                    Spacer()
                    Text(verbatim: "🤰")
                        .font(.system(size: 25))
                        .frame(width: 48, height: 48)
                        .background(YonababyColor.white)
                        .clipShape(Circle())
                }
                if born {
                    if let birth = pregnancy?.birthDate?.nilIfEmpty {
                        Text(L10n.birthviewsDogumTarihi1ed103(String(describing: turkishDate(birth))))
                            .font(YonababyFont.bodySmall)
                            .foregroundStyle(YonababyColor.muted)
                    }
                    Text(L10n.settingsviewHamilelikHikayesi)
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
                        Text(L10n.homemodelsTahminiDogum(String(describing: turkishDate(due))))
                            .font(YonababyFont.bodySmall)
                            .foregroundStyle(YonababyColor.muted)
                    }
                    Text(L10n.settingsviewGebelikBilgileriniDuzenle)
                        .font(YonababyFont.button)
                        .foregroundStyle(YonababyColor.deepFuchsia)
                } else {
                    Text(pregnancy?.message?.nilIfEmpty ?? L10n.settingsviewGebelikTarihiniEkleyerekHaftaniVeTahminiDogumTarihini)
                        .font(YonababyFont.bodySmall)
                        .foregroundStyle(YonababyColor.muted)
                        .multilineTextAlignment(.leading)
                    Text(L10n.settingsviewGebelikBilgileriniDuzenle)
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
            return pregnancy?.babyName?.nilIfEmpty ?? L10n.settingsviewDogumKaydi
        }
        if let week = pregnancy?.week, let day = pregnancy?.day {
            return L10n.homemodelsHaftaGun(String(describing: week), String(describing: day))
        }
        return L10n.settingsviewGebelikBilgilerin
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
    let names = [L10n.homeviewOcak, L10n.homeviewSubat, L10n.homeviewMart, L10n.homeviewNisan, L10n.homeviewMayis, L10n.homeviewHaziran, L10n.homeviewTemmuz, L10n.homeviewAgustos, L10n.homeviewEylul, L10n.homeviewEkim, L10n.homeviewKasim, L10n.homeviewAralik]
    return L10n.homeviewFormattedValue974b44(String(describing: day), String(describing: names[month - 1]), String(describing: year))
}
