# Privacy Policy — Bennu Genesis (GDPR-updated draft)

**Effective:** December 27, 2026  
**Controller:** Nicholas Reyes Natividad (“Bennu Genesis”)  
**Contact:** nicholasnatividad818@gmail.com  

This policy describes how the Bennu Genesis Android app processes personal data. It supplements the existing policy at  
https://bennu-genesis-privacy.vercel.app/privacy-policy.html  
and adds the GDPR elements required when the app is available to users in the EU/EEA.

---

## 1. Controller and contact

- **Controller:** Nicholas Reyes Natividad, operating as Bennu Genesis  
- **Privacy contact:** nicholasnatividad818@gmail.com  
- **Response target:** We aim to respond to data-subject requests within 30 days (extendable by up to two further months where necessary).

If you are in the EU/EEA and we process your data, you may also contact your local supervisory authority.

---

## 2. Data we process

| Data | Source | Purpose | Lawful basis (GDPR Art. 6) |
|------|--------|---------|----------------------------|
| Name, email, Firebase UID | Google Sign-In / Firebase Auth | Account creation, sign-in, linking saved scenarios | Contract (Art. 6(1)(b)) |
| Saved engineering scenarios (name, notes, inputs, outputs) | User action in the app | Store and retrieve designs in Cloud Firestore | Contract (Art. 6(1)(b)) |
| Advisor queries (question text + related telemetry) | User action | Generate engineering responses via Gemini (Firebase AI Logic) | Contract or consent |
| Screen views and automatic analytics events | Firebase Analytics | Understand feature usage, improve the app | Legitimate interests (Art. 6(1)(f)) — you may object |
| Purchase / entitlement status | Google Play Billing | Unlock Pro features | Contract (Art. 6(1)(b)) |
| Station coordinates (user-selected, not device GPS) | User selection | Fetch weather/marine data from Open-Meteo | Contract or legitimate interests |
| Device identifiers, integrity tokens, diagnostics | Firebase / Play services | Security, fraud prevention, crash diagnostics | Legitimate interests / legal obligation |

We do not collect payment card numbers. We do not knowingly process data of children under 18.

---

## 3. Recipients and international transfers

Data is processed by:

- **Google / Firebase** (Auth, Firestore, Analytics, App Check, AI Logic) — United States  
- **Google Play Billing** — United States / global  
- **Open-Meteo** — weather and marine data  

Transfers outside the EEA rely on the providers’ Standard Contractual Clauses (SCCs) and other approved mechanisms. See Google’s data processing terms and transfer documentation for details.

---

## 4. Retention

| Data | Retention |
|------|-----------|
| Firebase Auth account | Until you delete the account; removed from live and backup systems within 180 days |
| Saved scenarios | Until you delete them or delete the account |
| Analytics event data | 2 months |
| Analytics user-level data | 14 months (resets on new activity) |
| Security / transaction logs | As required by the provider or applicable law |
| Local device settings & exported files | Remain on the device or wherever you sent them; not automatically deleted |

---

## 5. Your rights (GDPR)

You have the right to:

- **Access** your personal data  
- **Rectify** inaccurate data  
- **Erase** your data (“right to be forgotten”)  
- **Restrict** processing  
- **Data portability** (receive your data in a structured, machine-readable format)  
- **Object** to processing based on legitimate interests (including analytics)  
- **Withdraw consent** where processing is based on consent  
- **Lodge a complaint** with a supervisory authority  

**How to exercise these rights**

- **Deletion:** Use the in-app path (Vault → Delete account) or the web form at  
  https://bennu-genesis-privacy.vercel.app/account-deletion.html  
- **All other requests:** Email nicholasnatividad818@gmail.com with the subject “Bennu Genesis data request” and enough information to verify your account.

We may need to confirm your identity before fulfilling a request.

---

## 6. Automated decision-making

The app does not make decisions that produce legal or similarly significant effects solely by automated means. The engineering advisor generates informational responses; you remain in control of any design decisions.

---

## 7. Security

Data is transmitted over HTTPS. Access to Firestore is restricted by security rules to the authenticated owner. Firebase App Check (Play Integrity in release builds) is used to help protect backend resources.

---

## 8. Changes

We will update this policy when our practices change. The effective date at the top will be revised.

---

*This draft is intended for review and publication. Replace or merge with the live policy before relying on it for compliance.*
