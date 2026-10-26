import Foundation
import Observation

@MainActor
@Observable
final class PrenatalViewModel {
    private let tests: any PrenatalRepositoryProtocol
    var board: PrenatalBoard?
    var error: String?
    private var generation = 0
    var busy = false

    init(tests: any PrenatalRepositoryProtocol) {
        self.tests = tests
    }

    func load() async {
        let ticket = generation
        busy = true
        defer { if ticket == generation { busy = false } }
        do {
            let loaded = try await tests.load()
            guard ticket == generation else { return }
            board = loaded
            error = nil
        } catch {
            guard ticket == generation else { return }
            self.error = PrenatalViewModel.message(error)
        }
    }

    func save(_ item: PrenatalItem, _ body: PrenatalWrite) async {
        let ticket = generation
        let previous = board
        busy = true
        defer { if ticket == generation { busy = false } }
        do {
            if let id = item.recordId {
                let loaded = try await tests.update(id: id, body: body)
                guard ticket == generation else { return }
                board = loaded
            } else {
                var next = body
                next.definitionId = item.definitionId
                let loaded = try await tests.add(next)
                guard ticket == generation else { return }
                board = loaded
            }
            error = nil
        } catch {
            guard ticket == generation else { return }
            board = previous
            self.error = PrenatalViewModel.message(error)
        }
    }

    func addCustom(_ title: String) async {
        let ticket = generation
        let name = title.trimmingCharacters(in: .whitespacesAndNewlines)
        guard !name.isEmpty else {
            error = L10n.prenatalviewmodelKontrolAdiGerekir
            return
        }
        let previous = board
        busy = true
        defer { if ticket == generation { busy = false } }
        do {
            let loaded = try await tests.add(PrenatalWrite(customTitle: name, status: "DOCTOR_RECOMMENDED"))
            guard ticket == generation else { return }
            board = loaded
            error = nil
        } catch {
            guard ticket == generation else { return }
            board = previous
            self.error = PrenatalViewModel.message(error)
        }
    }

    func attach(_ item: PrenatalItem, bytes: Data, contentType: String) async {
        let ticket = generation
        guard let id = item.recordId else { return }
        let previous = board
        busy = true
        defer { if ticket == generation { busy = false } }
        do {
            let loaded = try await tests.attach(id: id, bytes: bytes, contentType: contentType)
            guard ticket == generation else { return }
            board = loaded
            error = nil
        } catch {
            guard ticket == generation else { return }
            board = previous
            self.error = PrenatalViewModel.message(error)
        }
    }

    func clearSession() {
        generation += 1
        board = nil
        error = nil
        busy = false
    }

    private static func message(_ error: Error) -> String {
        if let failure = error as? APIFailure, !failure.message.isEmpty { return failure.message }
        return L10n.apierrorIslemTamamlanamadi
    }
}
