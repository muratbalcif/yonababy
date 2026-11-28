# App Store Review: Apple sign-in and completeness checklist

The native iOS app exposes Sign in with Apple on both login and registration screens, alongside Google. Apple authentication uses AuthenticationServices with a cryptographically generated nonce, Firebase Auth, and the existing API `POST /api/v1/auth/firebase`. No independent Apple backend secrets are stored in the app.

## Account setup (required outside the repository)

1. Apple Developer: enable **Sign in with Apple** for the exact iOS app identifier and refresh the distribution provisioning profile.
2. Firebase Console > Authentication > Sign-in method: enable Apple provider for the same Firebase project used in iOS and the API. Configure the Apple Team ID, Key ID, and Sign in with Apple private key securely in Firebase Console where required; do not commit keys to Git.
3. Verify that the Xcode Release build is signed with the `com.apple.developer.applesignin` entitlement from `Yonababy.entitlements`.
4. Confirm the `GoogleService-Info.plist` belongs to the correct iOS app and that backend Firebase Admin credentials verify tokens from that project.
5. If users choose Hide My Email, ensure Apple's private email relay and email delivery are configured where needed. The app must accept relay addresses.
6. Test Google, Apple, email-password, guest, password reset, cancellation, account deletion, and navigation on an actual signed iOS build.

## Apple sign-in acceptance checks

- On fresh install, open **Giriş Yap**: Apple and Google choices should both be visible, including at larger Dynamic Type sizes.
- Open **Kayıt Ol**: Apple should also be offered before an account exists.
- Tap Apple, cancel, then retry: the user must remain on the authentication screen with no stale login.
- On first consent: Apple can disclose name only once. Verify display name and the Firebase/API account flow end-to-end.
- On repeat consent: log in even when Apple returns no full name.
- Choose Hide My Email: verify the server accepts the verified Firebase identity and does not expose Apple’s private identifier.
- Test guest upgrade using an Apple account and report any API conflict/registration prompt.
- Review CI and test reports; this change cannot validate Apple Developer, Firebase Console, or App Store Connect settings.

## Guideline 2.1 App Completeness

The rejection code by itself is not enough to identify the failing screen. Inspect the detailed **App Review** message and attachments. Check API reachability, crash logs, guest onboarding, date entry, profile, broken links, review account access, and available production features. Do not claim this issue resolved until the exact rejection path is reproduced and fixed.

### Proposed App Review note (after real device verification)

We added native Sign in with Apple alongside Google on both login and registration. The app uses the Apple authorization flow, Firebase verification, and our existing API session exchange. The app also supports email/password and guest access. We validated Apple sign-in on a signed iOS build. For the 2.1 issue, please see the specific fix and reproducible steps provided separately.
