import Foundation
import Observation

@MainActor
@Observable
final class BabyViewModel {
    private let home: any HomeRepositoryProtocol
    private let screen: HomeViewModel
    private var ticket = 0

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
        if weekNotice == nil, let page = screen.board?.weekPage, page.week == week {
            browsedWeek = page
            return
        }
        if weekNotice == nil, browsedWeek?.week == week {
            return
        }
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
            weekNotice = failure.message
        } catch {
            guard current == ticket else { return }
            weekNotice = "Gelişim notu alınamadı."
        }
    }

    func reset() {
        ticket += 1
        browsedWeek = nil
        focusWeek = nil
        weekNotice = nil
        weekBusy = false
    }

    func lengthLine(_ length: WeekLength) -> String {
        let kind = length.measurementType == "crown_heel" ? "baş-topuk uzunluğu" : "baş-popo uzunluğu"
        return "\(measure(length.value)) \(length.unit), \(kind)"
    }

    func weightLine(_ weight: WeekWeight) -> String {
        "\(measure(weight.value)) \(weight.unit)"
    }

    func amount(_ value: Double, _ unit: String) -> String {
        "\(measure(value)) \(unit)"
    }

    func measurementShort(_ type: String) -> String {
        type == "crown_heel" ? "Baş-topuk" : "Baş-popo"
    }

    private func measure(_ value: Double) -> String {
        value.rounded() == value ? String(Int(value)) : String(value)
    }
}
