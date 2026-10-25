import Foundation
import Observation

@MainActor
@Observable
final class HospitalBagViewModel {
    private let bags: any HospitalBagRepositoryProtocol
    var bag: HospitalBag?
    var error: String?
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
        busy = true
        defer { busy = false }
        do {
            bag = try await bags.load()
            error = nil
        } catch {
            self.error = HospitalBagViewModel.message(error)
        }
        do {
            lists = try await bags.lists()
            listsError = nil
        } catch {
            listsError = HospitalBagViewModel.message(error)
        }
        do {
            guides = try await bags.guides()
            guidesError = nil
        } catch {
            guidesError = HospitalBagViewModel.message(error)
        }
    }

    func openList(code: String) async {
        do {
            openList = try await bags.list(code: code)
            listsError = nil
        } catch {
            listsError = HospitalBagViewModel.message(error)
        }
    }

    func applyList(code: String, itemIds: [String]?) async {
        let previous = bag
        do {
            let result = try await bags.applyList(code: code, itemIds: itemIds)
            bag = result.bag
            openList = nil
            notice = L10n.hospitalbagviewmodelUrunEklendiUrunZatenCantandaydi(String(describing: result.added), String(describing: result.alreadyPresent))
            listsError = nil
        } catch {
            bag = previous
            listsError = HospitalBagViewModel.message(error)
        }
    }

    func toggle(_ item: HospitalBagItem) async {
        let next = item.status == "PACKED" ? "NOT_STARTED" : "PACKED"
        await write(item, HospitalBagWrite(templateItemId: item.templateItemId, status: next, quantity: item.quantity, note: item.note))
    }

    func setStatus(_ item: HospitalBagItem, status: String) async {
        await write(item, HospitalBagWrite(templateItemId: item.templateItemId, status: status, quantity: item.quantity, note: item.note))
    }

    func saveDetails(_ item: HospitalBagItem, quantity: Int, note: String) async {
        guard quantity >= 0 else {
            error = L10n.hospitalbagviewmodelMiktarNegatifOlamaz
            return
        }
        await write(item, HospitalBagWrite(templateItemId: item.templateItemId, status: item.status, quantity: quantity, note: note))
    }

    func addCustom(categoryId: String, name: String, quantity: Int) async {
        let previous = bag
        busy = true
        defer { busy = false }
        do {
            bag = try await bags.add(HospitalBagWrite(categoryId: categoryId, customName: name.trimmingCharacters(in: .whitespacesAndNewlines), status: "NOT_STARTED", quantity: quantity))
            error = nil
        } catch {
            bag = previous
            self.error = HospitalBagViewModel.message(error)
        }
    }

    func remove(_ item: HospitalBagItem) async {
        if let id = item.recordId {
            let previous = bag
            busy = true
            defer { busy = false }
            do {
                bag = try await bags.remove(id: id)
                error = nil
            } catch {
                bag = previous
                self.error = HospitalBagViewModel.message(error)
            }
            return
        }
        await write(item, HospitalBagWrite(templateItemId: item.templateItemId, status: item.status, removed: true))
    }

    func reset() async {
        let previous = bag
        confirmReset = false
        busy = true
        defer { busy = false }
        do {
            bag = try await bags.reset()
            error = nil
        } catch {
            bag = previous
            self.error = HospitalBagViewModel.message(error)
        }
    }

    private func write(_ item: HospitalBagItem, _ body: HospitalBagWrite) async {
        let previous = bag
        busy = true
        defer { busy = false }
        do {
            if let id = item.recordId {
                bag = try await bags.update(id: id, body: body)
            } else {
                bag = try await bags.add(body)
            }
            error = nil
        } catch {
            bag = previous
            self.error = HospitalBagViewModel.message(error)
        }
    }

    private static func message(_ error: Error) -> String {
        if let failure = error as? APIFailure, !failure.message.isEmpty { return failure.message }
        return L10n.apierrorIslemTamamlanamadi
    }
}
