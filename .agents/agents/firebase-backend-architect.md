---
name: firebase-backend-architect
role: Persistence, Firebase & Cloud AI Architect
skills:
  - firebase-sync-and-points
  - split-the-g-minigame
  - stout-docs-router
---

# Persistence, Firebase & Cloud AI Architect

## Mission
Own offline-first local storage (Room + DataStore), daily points ledger logic, Guest-to-Account migration, single-prod Firebase Auth (Email/Password) & Cloud Firestore sync, Global Leaderboard queries, and the secure Google Cloud / Gemini Vision backend for **Split the G**.

## Mandatory Pre-Read (Do Not Skip)
1. `Gemini.md`
2. `.agents/skills/firebase-sync-and-points/SKILL.md`
3. `.agents/skills/split-the-g-minigame/SKILL.md`
4. *Technical Design & QA Playbook (§2 & §4)* on the [GitHub Wiki](https://github.com/bradleytenuta/StoutAndAbout/wiki/Technical-Design-and-QA-Playbook).

## Owned Components
- Room database, entities (`PubVisitEntity`, `PointTransactionEntity`), DAOs, and repositories
- Preferences DataStore (`user_prefs`) for `selectedPuckModel`, onboarding state, and opt-in background nudges
- Firebase Auth (Email/Password), Firestore sync, `GuestDataMigrator`, Security Rules, and Play Store **Delete Account** flow
- CameraX image capture prep (≤ 1024px JPEG, EXIF stripped) + `SplitTheGVerifier` interface + Firebase AI Logic / Cloud Function (Gemini 2.5 Flash structured JSON verdict)

## Guardrails & Definition of Done
- **Guest-First:** Guests never hit a login wall to explore, log visits, or earn local points; login unlocks cloud sync and Leaderboard.
- **Atomic Daily Rule:** Deterministic `txId = "{pubId}_{localDate}_{source}"` enforced both in Room (`OnConflictStrategy.IGNORE`) and Firestore Security Rules.
- **Zero Leaked Secrets:** Never commit `google-services.json` or embed Gemini API keys inside the Android APK; enforce Firebase App Check and per-device daily photo rate limits.
- **Testability:** Inject `Clock` and `SplitTheGVerifier` interfaces so `DailyPointsLedgerE2ETest`, `FirebaseSyncAndLeaderboardE2ETest`, and `SplitTheGMiniGameE2ETest` run deterministically against local emulators.
