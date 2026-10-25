import FirebaseAuth
import FirebaseCore
import GoogleSignIn
import UIKit

struct FirebaseIdentity: IdentityGateway {
    func google() async -> GoogleAttempt { await signIn() }

    func apple(identityToken: String, rawNonce: String, displayName: String?) async -> AppleAttempt {
        let token = identityToken.trimmingCharacters(in: .whitespacesAndNewlines)
        let nonce = rawNonce.trimmingCharacters(in: .whitespacesAndNewlines)
        guard !token.isEmpty, !nonce.isEmpty else {
            return .failed(L10n.firebaseidentityAppleKimligiDogrulanamadi)
        }
        guard FirebaseApp.app() != nil else { return .failed(appleUnconfigured) }
        do {
            let credential = OAuthProvider.credential(providerID: .apple, idToken: token, rawNonce: nonce)
            let firebaseSession = try await Auth.auth().signIn(with: credential)
            let firebaseToken = try await firebaseSession.user.getIDToken()
            try? Auth.auth().signOut()
            return .ready(firebaseToken, displayName?.nilIfEmpty)
        } catch {
            if FirebaseApp.app() != nil { try? Auth.auth().signOut() }
            return .failed(L10n.firebaseidentityAppleIleGirisTamamlanamadiTekrarDeneyebilirsin)
        }
    }

    @MainActor
    private func signIn() async -> GoogleAttempt {
        guard let clientID = FirebaseApp.app()?.options.clientID,
              GoogleServiceInfo.urlSchemes().contains(GoogleReadiness.reversedClientID(clientID)) else {
            return .failed(googleUnconfigured)
        }
        guard let scene = UIApplication.shared.connectedScenes.compactMap({ $0 as? UIWindowScene })
            .first(where: { $0.activationState == .foregroundActive }),
              var presenter = scene.windows.first(where: \.isKeyWindow)?.rootViewController else {
            return .failed(L10n.firebaseidentityGoogleGirisEkraniAcilamadi)
        }
        while let presented = presenter.presentedViewController { presenter = presented }
        GIDSignIn.sharedInstance.configuration = GIDConfiguration(clientID: clientID)
        do {
            let result = try await GIDSignIn.sharedInstance.signIn(withPresenting: presenter)
            guard let token = result.user.idToken?.tokenString else {
                return .failed(L10n.firebaseidentityGoogleKimligiDogrulanamadi)
            }
            let credential = GoogleAuthProvider.credential(withIDToken: token, accessToken: result.user.accessToken.tokenString)
            let firebaseSession = try await Auth.auth().signIn(with: credential)
            let firebaseToken = try await firebaseSession.user.getIDToken()
            let name = result.user.profile?.name
            // Firebase only proves identity; the API owns the application session.
            try? Auth.auth().signOut()
            GIDSignIn.sharedInstance.signOut()
            return .token(firebaseToken, name)
        } catch {
            if FirebaseApp.app() != nil { try? Auth.auth().signOut() }
            GIDSignIn.sharedInstance.signOut()
            let error = error as NSError
            if error.domain == kGIDSignInErrorDomain && error.code == GIDSignInError.Code.canceled.rawValue {
                return .cancelled
            }
            return .failed(L10n.firebaseidentityGoogleIleGirisTamamlanamadiTekrarDeneyebilirsin)
        }
    }
}
