import Foundation
import Observation

@MainActor
@Observable
final class PrenatalViewModel {
    private let tests: any PrenatalRepositoryProtocol
    var board: PrenatalBoard?
    var error: String?
    var busy = false

    init(tests: any PrenatalRepositoryProtocol) {
        self.tests = tests
    }

    func load() async {
        busy = true
        defer { busy = false }
        do {
            board = try await tests.load()
            error = nil
        } catch {
            self.error = PrenatalViewModel.message(error)
        }
    }

    func save(_ item: PrenatalItem, _ body: PrenatalWrite) async {
        let previous = board
        busy = true
        defer { busy = false }
        do {
            if let id = item.recordId {
                board = try await tests.update(id: id, body: body)
            } else {
                var next = body
                next.definitionId = item.definitionId
                board = try await tests.add(next)
            }
            error = nil
        } catch {
            board = previous
            self.error = PrenatalViewModel.message(error)
        }
    }

    func addCustom(_ title: String) async {
        let name = title.trimmingCharacters(in: .whitespacesAndNewlines)
        guard !name.isEmpty else {
            error = L10n.prenatalviewmodelKontrolAdiGerekir
            return
        }
        let previous = board
        busy = true
        defer { busy = false }
        do {
            board = try await tests.add(PrenatalWrite(customTitle: name, status: "DOCTOR_RECOMMENDED"))
            error = nil
        } catch {
            board = previous
            self.error = PrenatalViewModel.message(error)
        }
    }

    func attach(_ item: PrenatalItem, bytes: Data, contentType: String) async {
        guard let id = item.recordId else { return }
        let previous = board
        busy = true
        defer { busy = false }
        do {
            board = try await tests.attach(id: id, bytes: bytes, contentType: contentType)
            error = nil
        } catch {
            board = previous
            self.error = PrenatalViewModel.message(error)
        }
    }

    private static func message(_ error: Error) -> String {
        if let failure = error as? APIFailure, !failure.message.isEmpty { return failure.message }
        return L10n.apierrorIslemTamamlanamadi
    }
}
