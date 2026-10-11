import XCTest
@testable import Yonababy

@MainActor
final class HospitalBagTests: XCTestCase {
    func testFailedPackKeepsThePreviousBag() async {
        let item = HospitalBagItem(
            recordId: nil,
            templateItemId: "gown",
            categoryId: "mother",
            custom: false,
            nameTr: "Gecelik",
            nameEn: "Gown",
            descriptionTr: nil,
            descriptionEn: nil,
            quantity: 2,
            quantityLabelTr: "2",
            quantityLabelEn: "2",
            priority: "ESSENTIAL",
            status: "NOT_STARTED",
            note: nil
        )
        let bag = HospitalBag(
            pregnancyId: nil,
            disclaimerTr: "öneri",
            disclaimerEn: "suggestion",
            packedCount: 0,
            totalCount: 1,
            categories: [HospitalBagCategory(id: "mother", code: "MOTHER", nameTr: "Anne için", nameEn: "For Mother", descriptionTr: nil, descriptionEn: nil, items: [item])]
        )
        let repo = FakeHospitalBag(bag: bag)
        repo.fail = true
        let model = HospitalBagViewModel(bags: repo)
        await model.load()
        await model.toggle(item)
        XCTAssertEqual(model.bag?.packedCount, 0)
        XCTAssertEqual(model.bag?.categories.first?.items.first?.status, "NOT_STARTED")
        XCTAssertEqual(model.error, "olmadı")
    }

    func testPriorityIsNotShownAsMandatory() {
        XCTAssertEqual(HospitalBagText.priority("ESSENTIAL", english: false), "Öncelikli")
        XCTAssertFalse(HospitalBagText.priority("ESSENTIAL", english: false).contains("Zorunlu"))
    }
}

private final class FakeHospitalBag: HospitalBagRepositoryProtocol, @unchecked Sendable {
    var bag: HospitalBag
    var fail = false
    init(bag: HospitalBag) { self.bag = bag }
    func load() async throws -> HospitalBag { bag }
    func add(_ body: HospitalBagWrite) async throws -> HospitalBag { try reply() }
    func update(id: String, body: HospitalBagWrite) async throws -> HospitalBag { try reply() }
    func remove(id: String) async throws -> HospitalBag { try reply() }
    func reset() async throws -> HospitalBag { try reply() }
    func lists() async throws -> [HospitalBagList] { [] }
    func list(code: String) async throws -> HospitalBagListDetail {
        HospitalBagListDetail(code: code, titleTr: code, titleEn: code, descriptionTr: nil, descriptionEn: nil, itemCount: 0, items: [])
    }
    func applyList(code: String, itemIds: [String]?) async throws -> HospitalBagApply {
        HospitalBagApply(added: 0, alreadyPresent: 0, bag: try reply())
    }
    func guides() async throws -> [HospitalBagGuide] { [] }
    private func reply() throws -> HospitalBag {
        if fail { throw APIFailure(status: 400, message: "olmadı") }
        return bag
    }
}
