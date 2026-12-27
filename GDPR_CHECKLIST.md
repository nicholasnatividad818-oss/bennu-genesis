# GDPR Checklist — Bennu Genesis

Short practical checklist for EU/EEA readiness.  
Last reviewed: December 27, 2026.

## Must-have (do before or immediately after EU availability)

- [ ] Publish an updated privacy policy that includes:
  - Lawful basis for each processing activity
  - Full list of data-subject rights
  - 30-day response commitment
  - International transfer safeguards (SCCs / Google mechanisms)
  - Right to lodge a complaint with a supervisory authority
- [ ] Keep the existing in-app + web account-deletion paths working
- [ ] Confirm the 18+ statement remains accurate and visible
- [ ] Document a simple process for handling access / rectification / portability / objection requests (email template is enough to start)

## Should-have

- [ ] Maintain a basic Record of Processing Activities (RoPA) — the table in `PRIVACY_POLICY_GDPR.md` can serve as the starting point
- [ ] Review Firebase Analytics retention settings and consider whether an in-app opt-out or consent banner is needed for EU users
- [ ] Confirm Google / Firebase data processing terms are accepted in the Firebase and Play Console accounts
- [ ] Add a full physical or business address for the controller if you expect regular EU traffic
- [ ] Decide whether an EU representative (Art. 27) is required based on actual EU user volume

## Nice-to-have / ongoing

- [ ] Periodic review of third-party SDKs for new data collection
- [ ] Internal note on breach response (who to notify, within what timeframe)
- [ ] Keep `DATA_SAFETY.md` and this checklist in sync with any new features

## Current status summary

| Area | Status |
|------|--------|
| Deletion (in-app + web) | Done |
| Basic privacy policy | Live, but missing GDPR specifics |
| Lawful basis | Not stated |
| Full rights list | Incomplete |
| Transfer safeguards | Not stated |
| Response timeline | Not stated |
| Children statement | Present (18+) |

**Next recommended action:** Merge the content of `PRIVACY_POLICY_GDPR.md` into the live policy at  
https://bennu-genesis-privacy.vercel.app/privacy-policy.html  
then mark the “Must-have” items complete.
