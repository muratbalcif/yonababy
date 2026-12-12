import SwiftUI

struct SettingsNoticeView: View {
    @Bindable var profile: ProfileViewModel
    @Bindable var shell: AppModel
    @State private var preference = NoticePreference()
    @State private var categories: [String: Bool] = [:]
    @State private var time = NoticeClock.date("09:00")
    @State private var unread = 0
    @State private var loaded = false
    @State private var error: String?
    @State private var keyboard = KeyboardObserver()

    var body: some View {
        GeometryReader { geometry in
            ScrollView(.vertical) {
                VStack(alignment: .leading, spacing: 12) {

                    Text(SettingsCatalog.noticeIntro)
                        .font(YonababyFont.bodyLarge)
                        .foregroundStyle(YonababyColor.muted)
                        .lineSpacing(4)
                        .fixedSize(horizontal: false, vertical: true)

                    SecondaryButton(
                        title: SettingsCatalog.inboxTitle(unread: unread)
                    ) {
                        shell.inboxOpen = true
                    }

                    heading(SettingsCatalog.dailyReadings)
                    VStack(spacing: 0) {
                        SettingsToggle(
                            title: L10n.settingsnoticeviewGunlukBildirim,
                            value: preference.enabled,
                            enabled: loaded && !shell.busy
                        ) { checked in
                            Task { await saveDaily(checked, preference.time) }
                        }
                        DatePicker(L10n.settingsnoticeviewBildirimSaati, selection: $time, displayedComponents: .hourAndMinute)
                            .font(YonababyFont.body)
                            .foregroundStyle(YonababyColor.ink)
                            .tint(YonababyColor.accent)
                            .environment(\.locale, L10n.locale)
                            .disabled(!loaded || !preference.enabled || shell.busy)
                            .padding(.horizontal, 16)
                            .padding(.vertical, 10)
                        if loaded, preference.enabled, NoticeClock.text(time) != preference.time {
                            SecondaryButton(title: SettingsCatalog.saveNoticeTime, enabled: !shell.busy) {
                                Task { await saveDaily(true, NoticeClock.text(time)) }
                            }
                            .padding(.horizontal, 16)
                            .padding(.bottom, 12)
                        }
                        Rectangle().fill(YonababyColor.divider).frame(height: 1)
                        ForEach(SettingsCatalog.dailyCategories, id: \.0) { item in
                            SettingsToggle(
                                title: item.1,
                                value: categories[item.0] != false,
                                enabled: loaded && !shell.busy
                            ) { checked in
                                Task { await saveCategory(item.0, checked) }
                            }
                        }
                    }
                    .settingsCard()

                    Text(SettingsCatalog.categoryNote)
                        .font(YonababyFont.bodySmall)
                        .foregroundStyle(YonababyColor.muted)
                        .lineSpacing(4)
                        .fixedSize(horizontal: false, vertical: true)

                    heading(L10n.settingsnoticeviewBildirimTurleri)
                    Text(SettingsCatalog.noticeSafety)
                        .font(YonababyFont.bodySmall)
                        .foregroundStyle(YonababyColor.muted)
                        .lineSpacing(4)
                        .fixedSize(horizontal: false, vertical: true)

                    VStack(spacing: 0) {
                        ForEach(SettingsCatalog.noticeTypes, id: \.0) { item in
                            SettingsToggle(
                                title: item.1,
                                value: noticeOn(item.0),
                                enabled: loaded && !shell.busy
                            ) { checked in
                                Task { await saveType(item.0, checked) }
                            }
                        }
                    }
                    .settingsCard()

                    Button(
                        L10n.settingsnoticeviewSistemBildirimIzni
                    ) {
                        shell.explainNotices = true
                    }
                    .font(YonababyFont.cardTitle)
                    .foregroundStyle(YonababyColor.accent)
                    .accessibilityHint(
                        L10n.settingsnoticeviewSistemIzniBuDugmedenSonraSorulur
                    )

                    if let error {
                        Text(error)
                            .font(YonababyFont.bodyLarge)
                            .foregroundStyle(YonababyColor.error)
                            .fixedSize(horizontal: false, vertical: true)
                    }
                }
                .frame(
                    width: max(0, geometry.size.width - 48),
                    alignment: .leading
                )
                .padding(.horizontal, 24)
                .padding(.vertical, 12)

                // Reklam içerikten bağımsız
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
        .navigationTitle(L10n.yonababyappBildirimler)
        .navigationBarTitleDisplayMode(.inline)
        .task {
            await reload()
        }
    }

    private func heading(_ title: String) -> some View {
        Text(title)
            .font(YonababyFont.sectionTitle)
            .foregroundStyle(YonababyColor.ink)
            .padding(.top, 8)
            .accessibilityAddTraits(.isHeader)
    }

    private func noticeOn(_ type: String) -> Bool {
        if type == "push" { return preference.pushEnabled }
        return preference.types[type] != false
    }

    private func reload() async {
        do {
            let loadedPreference = try await shell.settings.preferences()
            let loadedCategories = try await shell.settings.categories()
            preference = loadedPreference
            time = NoticeClock.date(loadedPreference.time)
            categories = loadedCategories.categories
            unread = (try? await shell.settings.unreadCount()) ?? unread
            loaded = true
            error = nil
        } catch {
            self.error = ProfileCopy.message(error)
        }
    }

    private func saveDaily(_ enabled: Bool, _ clock: String) async {
        do {
            preference = try await shell.settings.saveDaily(enabled: enabled, time: clock)
            time = NoticeClock.date(preference.time)
            error = nil
        } catch {
            self.error = ProfileCopy.message(error)
        }
    }

    private func saveCategory(_ category: String, _ enabled: Bool) async {
        do {
            categories = try await shell.settings.saveCategory(category, enabled: enabled).categories
            error = nil
        } catch {
            self.error = ProfileCopy.message(error)
        }
    }

    private func saveType(_ type: String, _ enabled: Bool) async {
        if type == "push", enabled {
            await shell.enableNotices()
            if shell.notice != nil {
                error = shell.notice
                return
            }
        }
        do {
            preference = try await shell.settings.saveType(type, enabled: enabled)
            error = nil
        } catch {
            self.error = ProfileCopy.message(error)
        }
    }
}

/// Sunucudaki "SS:dd" metni ile saat seçicinin `Date` değeri arasında çevirir.
enum NoticeClock {
    static func date(_ text: String) -> Date {
        let parts = text.split(separator: ":").compactMap { Int($0) }
        let hour = parts.first ?? 9, minute = parts.count > 1 ? parts[1] : 0
        return Calendar.current.date(bySettingHour: hour, minute: minute, second: 0, of: .now) ?? .now
    }

    static func text(_ date: Date) -> String {
        let parts = Calendar.current.dateComponents([.hour, .minute], from: date)
        return String(format: "%02d:%02d", parts.hour ?? 9, parts.minute ?? 0)
    }
}
