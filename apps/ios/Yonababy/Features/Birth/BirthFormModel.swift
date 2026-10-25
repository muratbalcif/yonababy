import Foundation
import Observation

@MainActor
@Observable
final class BirthFormModel {
    private let home: any HomeRepositoryProtocol

    var birthDate = ""
    var babyName = ""
    var startDate: String?
    var dueDate: String?
    var weekLine: String?
    var correcting = false
    var notice: String?
    var busy = false
    var saved: PregnancyProfile?
    var today: () -> String = { BirthRules.todayIso() }

    init(home: any HomeRepositoryProtocol) {
        self.home = home
    }

    func prepare(board: HomeBoard?, correcting: Bool) {
        self.correcting = correcting
        startDate = board?.startDate
        dueDate = board?.dueDate
        weekLine = board?.status == "born" ? nil : HomeCopy.weekLine(week: board?.week, day: board?.day)
        if correcting {
            let recorded = board?.birthDate?.trimmingCharacters(in: .whitespacesAndNewlines) ?? ""
            birthDate = recorded.isEmpty ? today() : recorded
        } else if birthDate.trimmingCharacters(in: .whitespacesAndNewlines).isEmpty {
            birthDate = today()
        }
        if babyName.isEmpty {
            babyName = board?.babyName ?? ""
        }
        notice = nil
        saved = nil
    }

    func submit() async {
        let date = birthDate
        let name = babyName
        if let issue = BirthRules.issue(birthDate: date, startDate: startDate, today: today()) {
            notice = issue
            birthDate = date
            babyName = name
            return
        }
        busy = true
        notice = nil
        defer { busy = false }
        let sent = name.trimmingCharacters(in: .whitespacesAndNewlines)
        let baby = sent.isEmpty ? nil : sent
        do {
            saved = if correcting {
                try await home.correctBirth(birthDate: date, babyName: baby)
            } else {
                try await home.recordBirth(birthDate: date, babyName: baby)
            }
        } catch let failure as APIFailure {
            notice = failure.message
            birthDate = date
            babyName = name
        } catch {
            notice = L10n.birthformmodelDogumKaydiTamamlanamadi
            birthDate = date
            babyName = name
        }
    }
}
