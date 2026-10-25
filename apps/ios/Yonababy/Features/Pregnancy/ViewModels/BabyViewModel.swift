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
                ? "Bağlantı yok. Son kaydedilen not gösteriliyor."
                : "Bağlantı yok. Bu haftanın notu için bağlantı gerekir."
        }
        return cached
            ? "Gelişim notu alınamadı. Son kaydedilen not gösteriliyor."
            : "Gelişim notu alınamadı."
    }

    func reset() {
        ticket += 1
        browsedWeek = nil
        focusWeek = nil
        weekNotice = nil
        weekBusy = false
    }

    func lengthLine(_ length: WeekLength) -> String {
        let kind = measurementShort(length.measurementType).map { "\($0.lowercased()) uzunluğu" }
        let amount = "\(measure(length.value)) \(length.unit)"
        return kind.map { "\(amount), \($0)" } ?? amount
    }

    func weightLine(_ weight: WeekWeight) -> String {
        "\(measure(weight.value)) \(weight.unit)"
    }

    func amount(_ value: Double, _ unit: String) -> String {
        "\(measure(value)) \(unit)"
    }

    func lengthAmount(_ length: WeekLength) -> String {
        "\(plain(length.value)) cm"
    }

    func weightAmount(_ weight: WeekWeight) -> String? {
        guard weight.unit == "g", weight.value > 0 else { return nil }
        return "\(plain(weight.value)) gr"
    }

    func measurementLine(_ type: String) -> String? {
        switch type {
        case "crown_rump":
            return "Ölçüm türü: baş-popo uzunluğu. Baş-topuk uzunluğu değildir."
        case "crown_heel":
            return "Ölçüm türü: baş-topuk uzunluğu. Baş-popo uzunluğu değildir."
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
        case "crown_heel": return "Baş-topuk"
        case "crown_rump": return "Baş-popo"
        default: return nil
        }
    }

    private func measure(_ value: Double) -> String {
        value.rounded() == value ? String(Int(value)) : String(value)
    }
}
