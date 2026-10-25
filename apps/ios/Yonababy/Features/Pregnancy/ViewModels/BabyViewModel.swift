import Foundation
import Observation

@MainActor
@Observable
final class BabyViewModel {
    private let home: any HomeRepositoryProtocol
    private let screen: HomeViewModel
    private var ticket = 0

    var accountId = ""
    var browsedWeek: WeekPayload?
    var focusWeek: Int?
    var weekBusy = false
    var weekNotice: String?

    init(home: any HomeRepositoryProtocol, screen: HomeViewModel) {
        self.home = home
        self.screen = screen
    }

    func openWeek(_ week: Int) async {
        focusWeek = week
        let forced = weekNotice != nil
        if !forced, let page = screen.board?.weekPage, page.week == week {
            browsedWeek = page
            return
        }
        if !forced, browsedWeek?.week == week {
            return
        }
        if !forced, let cached = home.cachedWeek(userId: accountId, week: week) {
            browsedWeek = cached
            return
        }
        browsedWeek = nil
        ticket += 1
        let current = ticket
        weekBusy = true
        weekNotice = nil
        defer {
            if current == ticket {
                weekBusy = false
            }
        }
        do {
            let page = try await home.week(week)
            guard current == ticket else { return }
            home.storeWeek(page, userId: accountId)
            browsedWeek = page
            if screen.board?.week == week {
                screen.board?.weekPage = page
                screen.board?.development = page.content?.babyDevelopment?.nilIfEmpty
                    ?? page.content?.summary?.nilIfEmpty
                    ?? ""
                screen.board?.developmentFailed = false
            }
        } catch is CancellationError {
            return
        } catch let failure as APIFailure {
            guard current == ticket else { return }
            applyFailure(week: week, offline: failure.status == nil)
        } catch {
            guard current == ticket else { return }
            applyFailure(week: week, offline: false)
        }
    }

    private func applyFailure(week: Int, offline: Bool) {
        if let cached = home.cachedWeek(userId: accountId, week: week) {
            browsedWeek = cached
            weekNotice = Self.failureNote(offline: offline, cached: true)
        } else {
            browsedWeek = nil
            weekNotice = Self.failureNote(offline: offline, cached: false)
        }
    }

    static func failureNote(offline: Bool, cached: Bool) -> String {
        if offline {
            return cached
                ? L10n.babyviewmodelBaglantiYokSonKaydedilenNotGosteriliyor
                : L10n.babyviewmodelBaglantiYokBuHaftaninNotuIcinBaglantiGerekir
        }
        return cached
            ? L10n.babyviewmodelGelisimNotuAlinamadiSonKaydedilenNotGosteriliyor
            : L10n.babyviewmodelGelisimNotuAlinamadi
    }

    func reset() {
        ticket += 1
        browsedWeek = nil
        focusWeek = nil
        weekNotice = nil
        weekBusy = false
    }

    func lengthLine(_ length: WeekLength) -> String {
        let kind = measurementShort(length.measurementType).map { L10n.babyviewmodelUzunlugu(String(describing: $0.lowercased())) }
        let amount = L10n.homeviewFormattedValue8d677d(String(describing: measure(length.value)), String(describing: length.unit))
        return kind.map { L10n.homeviewmodelFormattedValue(String(describing: amount), String(describing: $0)) } ?? amount
    }

    func weightLine(_ weight: WeekWeight) -> String {
        L10n.homeviewFormattedValue8d677d(String(describing: measure(weight.value)), String(describing: weight.unit))
    }

    func amount(_ value: Double, _ unit: String) -> String {
        L10n.homeviewFormattedValue8d677d(String(describing: measure(value)), String(describing: unit))
    }

    func lengthAmount(_ length: WeekLength) -> String {
        L10n.babyviewmodelCm(String(describing: plain(length.value)))
    }

    func weightAmount(_ weight: WeekWeight) -> String? {
        guard weight.unit == "g", weight.value > 0 else { return nil }
        return L10n.babyviewmodelGr(String(describing: plain(weight.value)))
    }

    func measurementLine(_ type: String) -> String? {
        switch type {
        case "crown_rump":
            return L10n.babyviewmodelOlcumTuruBasPopoUzunluguBasTopukUzunlugu
        case "crown_heel":
            return L10n.babyviewmodelOlcumTuruBasTopukUzunluguBasPopoUzunlugu
        default:
            return nil
        }
    }

    private func plain(_ value: Double) -> String {
        let formatter = NumberFormatter()
        formatter.locale = Locale(identifier: "en_US_POSIX")
        formatter.numberStyle = .decimal
        formatter.usesGroupingSeparator = false
        formatter.minimumFractionDigits = 0
        formatter.maximumFractionDigits = 8
        let text = formatter.string(from: NSNumber(value: value)) ?? String(value)
        return text.replacingOccurrences(of: ".", with: ",")
    }

    func measurementShort(_ type: String) -> String? {
        switch type {
        case "crown_heel": return L10n.babyviewmodelBasTopuk
        case "crown_rump": return L10n.babyviewmodelBasPopo
        default: return nil
        }
    }

    private func measure(_ value: Double) -> String {
        value.rounded() == value ? String(Int(value)) : String(value)
    }
}
