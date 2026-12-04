import AuthenticationServices
import CryptoKit
import FirebaseAuth
import FirebaseCore
import Foundation
import GoogleSignIn
import UIKit

enum AuthServiceError: LocalizedError {
    case missingClientID
    case missingPresenter
    case invalidAppleToken
    case missingNonce

    var errorDescription: String? {
        switch self {
        case .missingClientID:
            return "Firebase Google Client ID is missing. Verify GoogleService-Info.plist is added to the target."
        case .missingPresenter:
            return "Could not find an active window to present sign-in."
        case .invalidAppleToken:
            return "Unable to verify Apple identity token."
        case .missingNonce:
            return "Invalid sign-in state: missing cryptographic nonce."
        }
    }
}

@MainActor
final class AuthService {
    private var currentNonce: String?

    func prepareAppleRequest(_ request: ASAuthorizationAppleIDRequest) {
        let nonce = randomNonceString()
        currentNonce = nonce
        request.requestedScopes = [.fullName, .email]
        request.nonce = sha256(nonce)
    }

    func signInWithApple(authorization: ASAuthorization) async throws -> User {
        guard let appleCredential = authorization.credential as? ASAuthorizationAppleIDCredential,
              let tokenData = appleCredential.identityToken,
              let idToken = String(data: tokenData, encoding: .utf8) else {
            throw AuthServiceError.invalidAppleToken
        }
        guard let nonce = currentNonce else {
            throw AuthServiceError.missingNonce
        }

        let credential = OAuthProvider.appleCredential(
            withIDToken: idToken,
            rawNonce: nonce,
            fullName: appleCredential.fullName
        )
        let result = try await Auth.auth().signIn(with: credential)

        if let fullName = appleCredential.fullName {
            let formatted = PersonNameComponentsFormatter().string(from: fullName).trimmingCharacters(in: .whitespacesAndNewlines)
            if !formatted.isEmpty, (result.user.displayName ?? "").isEmpty {
                let changeRequest = result.user.createProfileChangeRequest()
                changeRequest.displayName = formatted
                try? await changeRequest.commitChanges()
            }
        }
        return result.user
    }

    func signInWithGoogle() async throws -> User {
        guard let clientID = FirebaseApp.app()?.options.clientID else {
            throw AuthServiceError.missingClientID
        }
        guard let presenter = topViewController() else {
            throw AuthServiceError.missingPresenter
        }

        GIDSignIn.sharedInstance.configuration = GIDConfiguration(clientID: clientID)
        let signInResult = try await GIDSignIn.sharedInstance.signIn(withPresenting: presenter)
        guard let idToken = signInResult.user.idToken?.tokenString else {
            throw AuthServiceError.missingClientID
        }

        let credential = GoogleAuthProvider.credential(
            withIDToken: idToken,
            accessToken: signInResult.user.accessToken.tokenString
        )
        let authResult = try await Auth.auth().signIn(with: credential)
        return authResult.user
    }

    func signOut() throws {
        GIDSignIn.sharedInstance.signOut()
        try Auth.auth().signOut()
    }

    func deleteCurrentAccount() async throws {
        guard let user = Auth.auth().currentUser else { return }
        try await user.delete()
        GIDSignIn.sharedInstance.signOut()
    }

    private func topViewController() -> UIViewController? {
        UIApplication.shared.connectedScenes
            .compactMap { $0 as? UIWindowScene }
            .flatMap(\.windows)
            .first(where: \.isKeyWindow)?
            .rootViewController
    }

    private func randomNonceString(length: Int = 32) -> String {
        let charset = Array("0123456789ABCDEFGHIJKLMNOPQRSTUVXYZabcdefghijklmnopqrstuvwxyz-._")
        var result = ""
        var remainingLength = length
        while remainingLength > 0 {
            var randoms = [UInt8](repeating: 0, count: 16)
            let status = SecRandomCopyBytes(kSecRandomDefault, randoms.count, &randoms)
            guard status == errSecSuccess else { break }
            for random in randoms where remainingLength > 0 {
                if random < charset.count {
                    result.append(charset[Int(random)])
                    remainingLength -= 1
                }
            }
        }
        return result
    }

    private func sha256(_ input: String) -> String {
        let hashed = SHA256.hash(data: Data(input.utf8))
        return hashed.compactMap { String(format: "%02x", $0) }.joined()
    }
}
