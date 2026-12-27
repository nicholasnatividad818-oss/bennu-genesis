# Google Play Data Safety — Bennu Genesis

Draft answers for Play Console → App content → Data safety.  
Based on the current app behavior and the published privacy policy  
(https://bennu-genesis-privacy.vercel.app/privacy-policy.html).

**Effective:** December 2026  
**Package:** com.aistudio.bennugenesis.rxkmtv

---

## Summary for the form

| Question | Answer |
|----------|--------|
| Does your app collect or share any of the required user data types? | **Yes** |
| Is all of the user data collected by your app encrypted in transit? | **Yes** (HTTPS / TLS via Firebase, Google Play, Open-Meteo) |
| Do you provide a way for users to request that their data is deleted? | **Yes** (in-app + web page) |

---

## Data types to declare

### 1. Personal info → Name
- **Collected:** Yes  
- **Shared:** No (only used by Firebase Auth for the account)  
- **Required / Optional:** Required for sign-in  
- **Purpose:** Account management  
- **Ephemeral:** No  

### 2. Personal info → Email address
- **Collected:** Yes  
- **Shared:** No  
- **Required / Optional:** Required for Google Sign-In  
- **Purpose:** Account management  
- **Ephemeral:** No  

### 3. Personal info → User IDs
- **Collected:** Yes (Firebase Auth UID)  
- **Shared:** No  
- **Required / Optional:** Required  
- **Purpose:** Account management, fraud prevention / security  
- **Ephemeral:** No  

### 4. Financial info → Purchase history
- **Collected:** Yes (via Google Play Billing — entitlements / Pro status)  
- **Shared:** No (handled by Google Play)  
- **Required / Optional:** Required only if the user purchases  
- **Purpose:** App functionality (unlock Pro features)  
- **Ephemeral:** No  
- **Note:** No payment card numbers are collected by the app.

### 5. App activity → App interactions
- **Collected:** Yes (Firebase Analytics screen views and automatic events)  
- **Shared:** No (processed by Google Analytics for Firebase)  
- **Required / Optional:** Required for analytics  
- **Purpose:** Analytics  
- **Ephemeral:** No  

### 6. App info and performance → Crash logs
- **Collected:** Yes (Firebase / Play services diagnostics)  
- **Shared:** No  
- **Required / Optional:** Required  
- **Purpose:** Analytics, app functionality  
- **Ephemeral:** No  

### 7. App info and performance → Diagnostics
- **Collected:** Yes  
- **Shared:** No  
- **Required / Optional:** Required  
- **Purpose:** Analytics, fraud prevention / security  
- **Ephemeral:** No  

### 8. Device or other IDs → Device or other IDs
- **Collected:** Yes (app instance / device identifiers used by Firebase Analytics and App Check)  
- **Shared:** No  
- **Required / Optional:** Required  
- **Purpose:** Analytics, fraud prevention / security  
- **Ephemeral:** No  

### 9. User-generated content → Other user-generated content
- **Collected:** Yes (saved engineering scenarios: name, notes, simulation inputs/outputs stored in Cloud Firestore)  
- **Shared:** No  
- **Required / Optional:** Optional (only when user saves a scenario)  
- **Purpose:** App functionality  
- **Ephemeral:** No  

### 10. Location → Approximate location
- **Collected:** Yes, but only **station coordinates** the user selects for weather/marine data (not device GPS)  
- **Shared:** Yes — sent to Open-Meteo to retrieve weather/marine conditions  
- **Required / Optional:** Optional  
- **Purpose:** App functionality  
- **Ephemeral:** Yes (request-time only)  
- **Note:** Declare this only if the form treats selected station coordinates as approximate location. If the form does not fit, place the Open-Meteo calls under “Other data” or omit and document in the privacy policy.

### 11. Other → Other data (optional)
- **Engineering advisor queries** (question text + selected project/site telemetry sent to Gemini via Firebase AI Logic)  
- **Purpose:** App functionality  
- **Shared:** Yes (with Google Gemini)  
- **Optional:** Yes  

---

## Data that does **not** need to be declared

- Local device preferences (DataStore) that never leave the device  
- Exported PDF/CSV files the user chooses to share  
- Purely on-device physics calculations  

---

## Third-party SDKs (must be reflected in the answers above)

| SDK | Data involved |
|-----|----------------|
| Firebase Authentication | Name, email, UID |
| Cloud Firestore | Saved scenarios, user profile fields |
| Firebase Analytics | Screen views, automatic events, device identifiers |
| Firebase App Check (Play Integrity) | Integrity tokens |
| Google Play Billing | Purchase / entitlement status |
| Firebase AI Logic (Gemini) | Advisor query text and related telemetry |
| Open-Meteo | Selected station coordinates |

---

## Deletion

- In-app: Vault → Delete account (re-confirms with Google, deletes Firestore scenarios, then deletes the Firebase Auth user).  
- Web: https://bennu-genesis-privacy.vercel.app/account-deletion.html  
- Privacy policy: https://bennu-genesis-privacy.vercel.app/privacy-policy.html  

---

## Recommended store-listing privacy policy URL

https://bennu-genesis-privacy.vercel.app/privacy-policy.html

---

## Notes for the reviewer / future updates

- Answers assume Google Sign-In is the primary auth method currently exposed in the shipped Vault flow.  
- If email/password or phone auth is later wired into the UI, update the form and privacy policy.  
- Analytics retention (as stated in the privacy policy): event data 2 months, user-level data 14 months.  
- Keep this document in sync with any new SDKs or data collection.
