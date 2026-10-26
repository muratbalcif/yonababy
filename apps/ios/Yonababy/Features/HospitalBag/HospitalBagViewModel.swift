import Foundation
import Observation

@MainActor
@Observable
final class HospitalBagViewModel {
    private let bags: any HospitalBagRepositoryProtocol
    var bag: HospitalBag?
    var error: String?
    private var generation = 0
    var busy = false
    var confirmReset = false
    var page = "mine"
    var lists: [HospitalBagList] = []
    var guides: [HospitalBagGuide] = []
    var listsError: String?
    var guidesError: String?
    var openList: HospitalBagListDetail?
    var notice: String?

    init(bags: any HospitalBagRepositoryProtocol) {
        self.bags = bags
    }

    func load() async {
        let ticket = generation
        busy = true
        defer { if ticket == generation { busy = false } }
        do {
            let loaded = try await bags.load()
            guard ticket == generation else { return }
            bag = loaded
            error = nil
        } catch {
            guard ticket == generation else { return }
            self.error = HospitalBagViewModel.message(error)
        }
        do {
            let loaded = try await bags.lists()
            guard ticket == generation else { return }
            lists = loaded
            listsError = nil
        } catch {
            guard ticket == generation else { return }
            listsError = HospitalBagViewModel.message(error)
        }
        do {
            let loaded = try await bags.guides()
            guard ticket == generation else { return }
            guides = loaded
            guidesError = nil
        } catch {
            guard ticket == generation else { return }
            guidesError = HospitalBagViewModel.message(error)
        }
    }

    func openList(code: String) async {
        let ticket = generation
        do {
            let loaded = try await bags.list(code: code)
            guard ticket == generation else { return }
            openList = loaded
            listsError = nil
        } catch {
            guard ticket == generation else { return }
            listsError = HospitalBagViewModel.message(error)
        }
    }

    func applyList(code: String, itemIds: [String]?) async {
        let ticket = generation
        let previous = bag
        do {
            let result = try await bags.applyList(code: code, itemIds: itemIds)
            guard ticket == generation else { return }
            bag = result.bag
            openList = nil
            notice = L10n.hospitalbagviewmodelUrunEklendiUrunZatenCantandaydi(String(describing: result.added), String(describing: result.alreadyPresent))
            listsError = nil
        } catch {
            guard ticket == generation else { return }
            bag = previous
            listsError = HospitalBagViewModel.message(error)
        }
    }

    func toggle(_ item: HospitalBagItem) async {
        let ticket = generation
        let next = item.status == "PACKED" ? "NOT_STARTED" : "PACKED"
        await write(item, HospitalBagWrite(templateItemId: item.templateItemId, status: next, quantity: item.quantity, note: item.note))
    }

    func setStatus(_ item: HospitalBagItem, status: String) async {
        let ticket = generation
        await write(item, HospitalBagWrite(templateItemId: item.templateItemId, status: status, quantity: item.quantity, note: item.note))
    }

    func saveDetails(_ item: HospitalBagItem, quantity: Int, note: String) async {
        let ticket = generation
        guard quantity >= 0 else {
            error = L10n.hospitalbagviewmodelMiktarNegatifOlamaz
            return
        }
        await write(item, HospitalBagWrite(templateItemId: item.templateItemId, status: item.status, quantity: quantity, note: note))
    }

    func addCustom(categoryId: String, name: String, quantity: Int) async {
        let ticket = generation
        let previous = bag
        busy = true
        defer { if ticket == generation { busy = false } }
        do {
            let loaded = try await bags.add(HospitalBagWrite(categoryId: categoryId, customName: name.trimmingCharacters(in: .whitespacesAndNewlines), status: "NOT_STARTED", quantity: quantity))
            guard ticket == generation else { return }
            bag = loaded
            error = nil
        } catch {
            guard ticket == generation else { return }
            bag = previous
            self.error = HospitalBagViewModel.message(error)
        }
    }

    func remove(_ item: HospitalBagItem) async {
        let ticket = generation
        if let id = item.recordId {
            let previous = bag
            busy = true
            defer { if ticket == generation { busy = false } }
            do {
                let loaded = try await bags.remove(id: id)
                guard ticket == generation else { return }
                bag = loaded
                error = nil
            } catch {
            guard ticket == generation else { return }
                bag = previous
                self.error = HospitalBagViewModel.message(error)
            }
            return
        }
        await write(item, HospitalBagWrite(templateItemId: item.templateItemId, status: item.status, removed: true))
    }

    func reset() async {
        let ticket = generation
        let previous = bag
        confirmReset = false
        busy = true
        defer { if ticket == generation { busy = false } }
        do {
            let loaded = try await bags.reset()
            guard ticket == generation else { return }
            bag = loaded
            error = nil
        } catch {
            guard ticket == generation else { return }
            bag = previous
            self.error = HospitalBagViewModel.message(error)
        }
    }

    private func write(_ item: HospitalBagItem, _ body: HospitalBagWrite) async {
        let ticket = generation
        let previous = bag
        busy = true
        defer { if ticket == generation { busy = false } }
        do {
            if let id = item.recordId {
                let loaded = try await bags.update(id: id, body: body)
                guard ticket == generation else { return }
                bag = loaded
            } else {
                let loaded = try await bags.add(body)
                guard ticket == generation else { return }
                bag = loaded
            }
            error = nil
        } catch {
            guard ticket == generation else { return }
            bag = previous
            self.error = HospitalBagViewModel.message(error)
        }
    }

    func clearSession() {
        generation += 1
        bag = nil
        error = nil
        busy = false
        confirmReset = false
        page = "mine"
        lists = []
        guides = []
        listsError = nil
        guidesError = nil
        openList = nil
        notice = nil
    }

    private static func message(_ error: Error) -> String {
        if let failure = error as? APIFailure, !failure.message.isEmpty { return failure.message }
        return L10n.apierrorIslemTamamlanamadi
    }
}
