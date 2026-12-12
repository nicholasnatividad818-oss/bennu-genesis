# Firebase backend — Bennu Ocean Genesis

| Item | Value |
|---|---|
| Firebase project | `bennu-genesis` (number 587335110448) |
| Android app | `1:587335110448:android:b2fa9b7b57efed0b1cc2f5`, package `com.aistudio.bennugenesis.rxkmtv` |
| Config file | `app/google-services.json` |
| Auth providers | Email/Password, Google, Phone |
| Firestore | Enterprise edition, database `bennu-ocean`, location `nam5`, real-time updates on |
| Analytics | Google Analytics for Firebase (`firebase-analytics`), screen views for every screen |

## Code map

- `app/src/main/java/com/example/data/AuthRepository.kt` — email/password (sign up, sign in, reset), Google via Credential Manager, phone (SMS) verification, sign out.
- `app/src/main/java/com/example/data/UserRepository.kt` — Firestore access to the `bennu-ocean` database.
- `app/src/main/java/com/example/ui/auth/` — sign-in screen and its ViewModel. The app shows it until a user is signed in.
- `app/src/main/java/com/example/ui/account/` — account screen (top-bar person icon): profile, save/load/delete simulator scenarios, sign out.

## Analytics

`MainActivity.kt` logs a `screen_view` for each screen: `sign_in`, the NavHost routes (`blueprint`, `simulator`, `feasibility`, `impact`, `account`) and `subsystem_detail`. Firebase also logs its automatic events (first_open, session_start and others). The screen list is in `analytics/firebase_analytics_screens_plan.md`.

To watch events live, run `adb shell setprop debug.firebase.analytics.app com.aistudio.bennugenesis.rxkmtv` with a debug build connected, then open Analytics → DebugView:
https://console.firebase.google.com/u/0/project/bennu-genesis/analytics/app/android:com.aistudio.bennugenesis.rxkmtv/debugview

## Data model (enforced by `firestore.rules`)

- `users/{uid}` — private profile (uid, displayName, email, phoneNumber, photoUrl, providers, createdAt, lastSignInAt). Only the owner can read or write it.
- `users/{uid}/scenarios/{id}` — saved Simulator inputs (uid, name, inputs map, createdAt). Owner can create, read, delete.

## Required: add your signing-key fingerprints

Google Sign-In and Phone Auth on Android need the SHA-1 and SHA-256 of every key that signs the app (debug and release/upload). Get them from your keystore (`keytool -list -v -keystore <file>`) or Play Console → App integrity, then run:

```bash
npx -y firebase-tools@latest apps:android:sha:create 1:587335110448:android:b2fa9b7b57efed0b1cc2f5 <SHA1> --project bennu-genesis
npx -y firebase-tools@latest apps:android:sha:create 1:587335110448:android:b2fa9b7b57efed0b1cc2f5 <SHA256> --project bennu-genesis
npx -y firebase-tools@latest apps:sdkconfig ANDROID 1:587335110448:android:b2fa9b7b57efed0b1cc2f5 --project bennu-genesis --out app/google-services.json
```

Without them, Google Sign-In fails with a "developer console is not set up correctly" error, and phone verification falls back to a reCAPTCHA page.

## Deploying changes

```bash
npx -y firebase-tools@latest deploy --only firestore --project bennu-genesis   # rules + indexes
npx -y firebase-tools@latest deploy --only auth --project bennu-genesis        # email + Google providers
```

Phone sign-in is enabled in the project, but `firebase.json` can't manage it. Change it in the Firebase console under Authentication → Sign-in method.
