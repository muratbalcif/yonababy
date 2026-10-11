# iOS identity, push and session checks

Google Sign-In exchanges its credential through Firebase Auth, then sends the Firebase ID token to the existing `/api/v1/auth/firebase` API. Application tokens remain in Keychain. The temporary Firebase/Google session is cleared after the exchange.

Push permission is requested only by the existing opt-in button. APNs registration starts after permission; its device token is mapped to Firebase Messaging. The registration token is stored through the existing device API. Token changes and foreground activation retry registration only after a previous opt-in. Foreground pushes use the application banner; notification taps use the existing `nur://` routing, including cold-start buffering.

## Account configuration required for device verification

- Enable Google in Firebase Authentication for the existing Firebase project. Keep `GoogleService-Info.plist`, the iOS bundle ID and reversed client URL scheme aligned.
- Upload the APNs authentication key to Firebase Cloud Messaging. Enable Push Notifications on the `com.yonababy.app` App ID and regenerate its provisioning profile if needed.
- Debug uses the development APNs entitlement; Release uses production. Xcode signing must retain the entitlement in the final signed app.
- The backend must use the same Firebase project for identity verification and push delivery.

## Verification

The `iOS checks` workflow runs the Default test plan on an available iPhone simulator and uploads its result bundle. The local implementation environment has no Xcode; simulator compilation and XCTest results must be checked in that workflow before merging.

On a signed physical device verify Google success/cancellation, permission denial, opt-in registration, foreground banner, background/cold-start tap, token changes, logout device deactivation and re-login. APNs credentials cannot be verified from repository source alone.

Network regression cases cover two concurrent expired requests sharing one refresh, binary upload retry with unchanged bytes/content type, and use of rotated tokens when restoring the application session. Refresh retries the original request once; transient refresh failure keeps the local session.
