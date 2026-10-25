import Foundation

struct APIFailure: Error, Equatable {
    var status: Int?
    var message: String
    var code: String? = nil

    static func readMessage(_ data: Data) -> String {
        guard let json = try? JSONSerialization.jsonObject(with: data) as? [String: Any] else {
            return L10n.apierrorIslemTamamlanamadi
        }
        if let text = json["message"] as? String, !text.isEmpty {
            return text
        }
        if let lines = json["message"] as? [String], let first = lines.first, !first.isEmpty {
            return first
        }
        return L10n.apierrorIslemTamamlanamadi
    }

    static func readCode(_ data: Data) -> String? {
        guard let json = try? JSONSerialization.jsonObject(with: data) as? [String: Any] else {
            return nil
        }
        let code = json["code"] as? String
        return code?.isEmpty == false ? code : nil
    }
}

typealias APIError = APIFailure
