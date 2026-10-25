import Foundation
import Observation

@MainActor
@Observable
final class HomeViewModel {
    private let home: any HomeRepositoryProtocol
    private var generation = 0

    var board: HomeBoard?
    var busy = false
    var notice: String?

    init(home: any HomeRepositoryProtocol) {
        self.home = home
    }

    func headline(displayName: String?) -> String {
        let greeting = HomeCopy.greeting()
        guard let name = displayName?.trimmingCharacters(in: .whitespacesAndNewlines),
              !name.isEmpty, name != "Misafir" else {
            return greeting
        }
        return L10n.homeviewmodelFormattedValue(String(describing: greeting), String(describing: name))
    }

    func loadIfNeeded(userId: String) async {
        guard board == nil, !busy else { return }
        await load(userId: userId)
    }

    func refresh(userId: String) async {
        await load(userId: userId)
    }

    func reload(userId: String) async {
        guard !busy else { return }
        board = nil
        await load(userId: userId)
    }

    func reset() {
        generation += 1
        board = nil
        notice = nil
        busy = false
    }

    private func load(userId: String) async {
        generation += 1
        let ticket = generation
        busy = true
        notice = nil
        defer {
            if ticket == generation {
                busy = false
            }
        }
        do {
            let next = try await home.load(userId: userId)
            guard ticket == generation else { return }
            board = next
        } catch is CancellationError {
            return
        } catch let failure as APIFailure {
            guard ticket == generation else { return }
            notice = failure.message
        } catch {
            guard ticket == generation else { return }
            notice = L10n.homeviewmodelAnaSayfaYuklenemedi
        }
    }
}
