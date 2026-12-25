# Publishing Bennu Genesis on Google Play

Do these in order. The code side is done; these steps need your own accounts.

## 1. Merge and turn on the web pages
1. Merge this branch into `main`.
2. GitHub → Settings → Pages → Deploy from a branch → `main`, folder `/docs`.
3. Check that both pages open:
   - https://nicholasnatividad818-oss.github.io/bennu-genesis/privacy.html
   - https://nicholasnatividad818-oss.github.io/bennu-genesis/delete-account.html

Read both pages first: they are published in your name, with your Gmail address as the contact.

## 2. Deploy the database rules
Reports about AI answers fail until this is done.

```bash
npx -y firebase-tools@latest deploy --only firestore --project bennu-genesis
```

## 3. Build the signed app
1. Create your upload key once. Keep the file and passwords somewhere safe, never in this repo:
   ```bash
   keytool -genkeypair -v -keystore my-upload-key.jks -alias upload -keyalg RSA -keysize 2048 -validity 10000
   ```
2. Build:
   ```bash
   KEYSTORE_PATH=/path/to/my-upload-key.jks STORE_PASSWORD=... KEY_PASSWORD=... ./gradlew :app:bundleRelease
   ```
   The file to upload is `app/build/outputs/bundle/release/app-release.aab`.

Raise `versionCode` in `app/build.gradle.kts` before each later upload.

## 4. Create the app in Play Console and upload to a test track
Accept Play App Signing. Then add these SHA-1 and SHA-256 fingerprints to Firebase, or Google sign-in fails:
- the **app signing key** (Play Console → App integrity), used by everyone who installs from Play
- your **upload key**

The commands are in `FIREBASE.md`. Commit the new `google-services.json`.

In Firebase → App Check, register Play Integrity. Leave enforcement off until nearly all requests show as verified.

## 5. Create the products
Use these exact IDs, set the prices and activate them. A plan shows as unavailable in the app until then.

| ID | Type |
|---|---|
| `bennu_pro_monthly` | Subscription, monthly auto-renewing base plan |
| `bennu_pro_annual` | Subscription, yearly auto-renewing base plan |
| `bennu_enterprise_lifetime` | One-time product |

The app was designed around $29, $249 and $499. Selling needs a payments profile.

## 6. Fill in the store listing and App content
- Text: `store/LISTING.md`. Images: `store/`.
- Privacy policy and account deletion: the two links in step 1.
- Ads: none. Advertising ID: not used. Target audience: 18 and over.
- AI-generated content: yes, with in-app reporting (Advisor → Report this answer).
- App access: the Vault needs Google sign-in, so give reviewers a test Google account.

**Data safety answers**

| Data | Collected | Why | Linked to the user |
|---|---|---|---|
| Name, email, user ID, profile photo | Yes, optional | Account | Yes |
| Saved scenarios (other user content) | Yes, optional | App features | Yes |
| Advisor questions (other user content) | Yes, optional | App features | No |
| Purchase history | Yes | Unlocking Pro | Yes |
| App activity, device or other IDs | Yes | Analytics, security | No |

Encrypted in transit: yes. Users can ask for deletion: yes.

If you publish in the EEA, UK or Switzerland, get advice on asking for analytics consent first; the app doesn't ask yet.

## 7. Test, then go live
Install from the test track and check: Google sign-in, saving a scenario, an Advisor question and report, buying each plan with a license tester, Restore, and Delete account.

Personal developer accounts created after November 13, 2023 need a closed test with at least 12 testers for 14 days in a row before they can apply for production.

## Live weather (optional)
Release builds hide the live weather feed, because Open-Meteo's free service doesn't allow commercial use. To turn it on, buy a plan at https://open-meteo.com/en/pricing, copy `.env.example` to `.env`, set `OPEN_METEO_API_KEY`, and rebuild. A key inside an app can be extracted, so watch its usage.
