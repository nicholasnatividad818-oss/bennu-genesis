# Firebase backend — Bennu Ocean Genesis

| Item | Value |
|---|---|
| Firebase project | `bennu-genesis` (number 587335110448) |
| Android app | `1:587335110448:android:b2fa9b7b57efed0b1cc2f5`, package `com.aistudio.bennugenesis.rxkmtv` |
| Config file | `app/google-services.json` |
| Auth providers | Email/Password, Google, Phone |
| Firestore | Enterprise edition, database `bennu-ocean`, location `nam5`, real-time updates on |
| App Check | Play Integrity (release builds), debug provider (debug builds); enforcement **off** |
| Analytics | Google Analytics for Firebase (`firebase-analytics`), screen views for every screen |

## What the shipped app uses today

- Sign-in: Google only, from the Vault tab (`ui/screens/VaultScreen.kt`, `firebase/GoogleAuthHelper.kt`).
- Saved scenarios: `data/ScenarioRepository.kt`, in the database named by `firestore_database_id` (`ai-studio-android-bennugen-6ff6...`). This is the database `firebase.json` deploys `firestore.rules` to.
- `ui/auth/`, `ui/account/`, `data/AuthRepository.kt` and `data/UserRepository.kt` (email/phone sign-in and the `bennu-ocean` database) are not shown anywhere in the app yet. If you wire them in, point `UserRepository` at the same database and match its scenario fields to `firestore.rules`, or saves will be rejected.
- Account deletion: Vault → Delete account (`firebase/AccountDeletion.kt`). It re-confirms with Google, deletes `users/{uid}/scenarios`, then deletes the Firebase Auth user. Google Play also needs a web page where people can ask for deletion; add its URL in Play Console → App content.

## Code map

- `app/src/main/java/com/example/data/AuthRepository.kt` — email/password (sign up, sign in, reset), Google via Credential Manager, phone (SMS) verification, sign out.
- `app/src/main/java/com/example/data/UserRepository.kt` — Firestore access to the `bennu-ocean` database.
- `app/src/main/java/com/example/ui/auth/` — sign-in screen and its ViewModel. The app shows it until a user is signed in.
- `app/src/main/java/com/example/ui/account/` — account screen (top-bar person icon): profile, save/load/delete simulator scenarios, sign out.

## Analytics

`MainActivity.kt` logs a `screen_view` for each screen: `sign_in`, the NavHost routes (`blueprint`, `simulator`, `feasibility`, `impact`, `account`) and `subsystem_detail`. Firebase also logs its automatic events (first_open, session_start and others). The screen list is in `analytics/firebase_analytics_screens_plan.md`.

To watch events live, run `adb shell setprop debug.firebase.analytics.app com.aistudio.bennugenesis.rxkmtv` with a debug build connected, then open Analytics → DebugView:
https://console.firebase.google.com/u/0/project/bennu-genesis/analytics/app/android:com.aistudio.bennugenesis.rxkmtv/debugview

## App Check

`BennuGenesisApplication` installs App Check at startup: Play Integrity in release builds (`app/src/release/.../AppCheckSetup.kt`) and the debug provider in debug builds (`app/src/debug/.../AppCheckSetup.kt`).

To turn it on safely:
1. Add the release/app-signing **SHA-256** to the Android app (see "signing-key fingerprints" below), link the app in Play Console → App integrity, then register **Play Integrity** for the app in Firebase console → App Check → Apps.
2. Run a debug build, copy the debug token App Check prints to Logcat, and add it under App Check → Apps → Manage debug tokens. Never commit that token.
3. Watch App Check → APIs → Cloud Firestore / Authentication metrics until almost all requests are verified, **then** click Enforce. Enforcing earlier will block users of older or debug builds.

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
