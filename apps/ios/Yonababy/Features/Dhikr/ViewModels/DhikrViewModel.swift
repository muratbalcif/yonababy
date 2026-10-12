import Foundation
import Observation

@MainActor
@Observable
final class DhikrViewModel {
    private let store: any DhikrRepositoryProtocol

    var saved: DhikrSaved
    var notice: String?
    var onClock: ((DhikrClock) -> Void)?
    private var userId = ""

    init(store: any DhikrRepositoryProtocol, now: Date = Date()) {
        self.store = store
        saved = DhikrPolicy.fresh(DhikrPolicy.millis(now))
    }

    func bind(userId: String, now: Date = Date()) {
        guard !userId.isEmpty, userId != self.userId else { return }
        self.userId = userId
        let stamp = DhikrPolicy.millis(now)
        do {
            saved = DhikrPolicy.decode(try store.read(userId: userId), now: stamp)
            notice = nil
        } catch {
            saved = DhikrPolicy.fresh(stamp)
            notice = DhikrCatalog.storeFailed
        }
    }

    func tap(now: Date = Date()) {
        update { DhikrPolicy.tick($0, day: IstanbulDay.key(for: now), now: DhikrPolicy.millis(now)) }
    }

    func choose(_ name: String, now: Date = Date()) {
        update { DhikrPolicy.choose($0, name: name, now: DhikrPolicy.millis(now)) }
    }

    func useCustom(_ id: String, now: Date = Date()) {
        update { DhikrRules.use($0, id: id, now: DhikrPolicy.millis(now)) }
    }

    func target(_ value: Int) {
        update { DhikrPolicy.retarget($0, target: value) }
    }

    func saveCustom(name: String, target: Int, id: String? = nil, now: Date = Date()) -> String? {
        let stamp = DhikrPolicy.millis(now)
        let (next, error) = if let id {
            DhikrRules.update(saved, id: id, name: name, target: target, now: stamp)
        } else {
            DhikrRules.create(saved, name: name, target: target, now: stamp, id: UUID().uuidString)
        }
        if let error { return error }
        guard next != saved else { return nil }
        return persist(next) ? nil : DhikrCatalog.storeFailed
    }

    func deleteCustom(_ id: String) {
        update { DhikrRules.delete($0, id: id) }
    }

    func reset(now: Date = Date()) {
        update { DhikrPolicy.reset($0, now: DhikrPolicy.millis(now)) }
    }

    func again(now: Date = Date()) {
        update { DhikrPolicy.again($0, now: DhikrPolicy.millis(now)) }
    }

    func haptic(_ enabled: Bool) {
        update { DhikrPolicy.haptic($0, enabled: enabled) }
    }

    func absorb(_ clock: DhikrClock, now: Date = Date()) {
        guard !userId.isEmpty, clock.userId == userId else { return }
        let next = DhikrPolicy.absorb(saved, remote: clock, day: IstanbulDay.key(for: now), now: DhikrPolicy.millis(now))
        guard next != saved else { return }
        _ = persist(next)
    }

    func close() {
        userId = ""
        saved = DhikrPolicy.fresh(DhikrPolicy.millis(Date()))
        notice = nil
    }

    private func update(_ change: (DhikrSaved) -> DhikrSaved) {
        var base = saved
        if !userId.isEmpty, let raw = try? store.read(userId: userId) {
            base = DhikrPolicy.decode(raw, now: DhikrPolicy.millis(Date()))
        }
        let next = change(base)
        guard next != saved else { return }
        _ = persist(next)
    }

    private func persist(_ next: DhikrSaved) -> Bool {
        do {
            if !userId.isEmpty {
                try store.write(userId: userId, raw: DhikrPolicy.encode(next))
            }
            saved = next
            notice = nil
            if !userId.isEmpty {
                onClock?(DhikrPolicy.export(userId, next, now: DhikrPolicy.millis(Date())))
            }
            return true
        } catch {
            notice = DhikrCatalog.storeFailed
            return false
        }
    }
}
