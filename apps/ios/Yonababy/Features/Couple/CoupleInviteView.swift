import SwiftUI

enum CoupleSurface: Equatable {
    case loading
    case account
    case pending
    case linked
    case invite
    case failed
}

func coupleSurface(accountRequired: Bool, ownedStatus: String?, joined: Bool) -> CoupleSurface {
    if accountRequired { return .account }
    if ownedStatus == "pending" { return .pending }
    if ownedStatus == "active" || joined { return .linked }
    return .invite
}

struct CoupleStatusPayload: Decodable {
    var accountRequired: Bool
    var owned: Owned?
    var joined: Joined?

    struct Owned: Decodable {
        var status: String
        var invitation: Invitation?
    }

    struct Invitation: Decodable {
        var invitedEmail: String
    }

    struct Joined: Decodable {
        var ownerName: String
    }
}

private struct CoupleInviteBody: Encodable {
    var email: String
    var message: String?
}

@MainActor
@Observable
final class CoupleInviteModel {
    var surface: CoupleSurface = .loading
    var notice: String?
    var invitedEmail = ""
    var busy = false
    private let api: APIClient
    private var ownerId = ""

    init(api: APIClient) {
        self.api = api
    }

    func reset() {
        surface = .loading
        notice = nil
        invitedEmail = ""
        busy = false
        ownerId = ""
    }

    func load(userId: String) async {
        if ownerId != userId {
            reset()
            ownerId = userId
        }
        guard !userId.isEmpty else {
            surface = .account
            return
        }
        busy = true
        defer { busy = false }
        do {
            let status: CoupleStatusPayload = try await api.get(Endpoint.couple)
            guard ownerId == userId else { return }
            invitedEmail = status.owned?.invitation?.invitedEmail ?? ""
            surface = coupleSurface(
                accountRequired: status.accountRequired,
                ownedStatus: status.owned?.status,
                joined: status.joined != nil
            )
            notice = nil
        } catch let failure as APIFailure {
            notice = failure.message
            surface = .failed
        } catch {
            notice = L10n.coupleinviteviewEsPaylasimiAlinamadi
            surface = .failed
        }
    }

    func invite(email: String, userId: String) async {
        let address = email.trimmingCharacters(in: .whitespacesAndNewlines)
        guard !address.isEmpty, !busy else { return }
        busy = true
        notice = nil
        defer { busy = false }
        do {
            let _: CoupleInviteAck = try await api.post(Endpoint.coupleInvitations, body: CoupleInviteBody(email: address, message: nil))
            guard ownerId == userId else { return }
            await load(userId: userId)
            if surface == .pending {
                notice = L10n.coupleinviteviewDavetGonderildi
            }
        } catch let failure as APIFailure {
            notice = failure.message
        } catch {
            notice = L10n.coupleinviteviewDavetGonderilemedi
        }
    }
}

private struct CoupleInviteAck: Decodable {
    var invitationId: String?
}

struct CoupleInviteView: View {
    @Bindable var model: CoupleInviteModel
    var userId: String
    var onAccount: () -> Void
    @State private var email = ""

    var body: some View {
        ScrollView {
            VStack(alignment: .leading, spacing: 16) {
                Text(L10n.coupleinviteviewEsPaylasimi)
                    .font(YonababyFont.heroTitle)
                    .foregroundStyle(YonababyColor.ink)
                Text(L10n.coupleinviteviewDavetKabulEdilmedenGebelikVerilerinPaylasilmaz)
                    .font(YonababyFont.bodySmall)
                    .foregroundStyle(YonababyColor.muted)
                    .fixedSize(horizontal: false, vertical: true)
                content
                if let notice = model.notice?.nilIfEmpty {
                    Text(notice)
                        .font(YonababyFont.bodySmall)
                        .foregroundStyle(YonababyColor.ink)
                }
            }
            .padding(24)
        }
        .background(YonababyColor.background)
        .task(id: userId) { await model.load(userId: userId) }
    }

    @ViewBuilder
    private var content: some View {
        switch model.surface {
        case .loading:
            ProgressView(L10n.homeviewYukleniyor)
        case .account:
            Text(L10n.coupleinviteviewEsDavetiIcinHesapGerekirIstersenSimdiHesap)
                .font(YonababyFont.bodyLarge)
                .foregroundStyle(YonababyColor.ink)
                .fixedSize(horizontal: false, vertical: true)
            PrimaryButton(title: L10n.onboardingviewHesapOlustur, enabled: !model.busy, action: onAccount)
        case .pending:
            Text(model.invitedEmail.isEmpty ? L10n.coupleinviteviewDavetBekliyor : L10n.coupleinviteviewDavetBekliyor828ef6(String(describing: model.invitedEmail)))
                .font(YonababyFont.bodyLarge)
                .foregroundStyle(YonababyColor.ink)
        case .linked:
            Text(L10n.coupleinviteviewEsBaglantinAcikYeniBirDavetAcilmaz)
                .font(YonababyFont.bodyLarge)
                .foregroundStyle(YonababyColor.ink)
        case .invite:
            TextField(L10n.coupleinviteviewEsininEPostaAdresi, text: $email)
                .textInputAutocapitalization(.never)
                .keyboardType(.emailAddress)
                .yonababyField()
            PrimaryButton(title: L10n.coupleinviteviewEsimiDavetEt, enabled: !model.busy) {
                Task { await model.invite(email: email, userId: userId) }
            }
        case .failed:
            SecondaryButton(title: L10n.homeviewTekrarDene, enabled: !model.busy) {
                Task { await model.load(userId: userId) }
            }
        }
    }
}
