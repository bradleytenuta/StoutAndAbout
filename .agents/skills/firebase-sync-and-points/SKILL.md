---
name: firebase-sync-and-points
description: >-
  Implement local Room/DataStore persistence, Visited Pubs and Visit History
  screens, daily once-per-pub points ledger, Guest-to-Account migration,
  Firebase Email/Password Auth, Cloud Firestore sync, or the Global Leaderboard
  in Stout & About.
---

# Persistence, Points Ledger & Firebase Sync Skill

Authoritative spec: *Technical Design & QA Playbook (§2)* and *Product
Requirements & Feature Tracker (R7–R9, R11)*.

## 1. Local Offline-First Layer (Room + DataStore)

All users start as **Guests** with full offline local persistence—never force
login before exploring the map.

> **AGP 9.3.1 + Kotlin 2.2.10 Build Nuance:** Use **KSP `2.3.x`** (pinned `2.3.16`, decoupled from the Kotlin version prefix) with Room `2.8.5` (`ksp(libs.androidx.room.compiler)`) and Preferences DataStore `1.3.0`. Legacy `kapt` and `<kotlin>-<ksp>` plugin versions fail under AGP 9's built-in Kotlin support.
>
> **Shipped R7–R8 Baseline:** `StoutAndAboutDatabase` (`stout_and_about.db`), `PubVisitEntity` (`pub_visits`), `VisitedPubSummary`, `PubVisitDao` (including `searchVisitedPubs`, `searchAllVisits`, `observeVisitsForPub`, `observeTotalVisitCount`), `VisitRepository`, `VisitHistoryPubGroup`, `UserPreferencesRepository` (`user_prefs`), `VisitHistoryTab.kt`, and `AppDependencies` (with `applicationScope` so tab switches never cancel in-flight Room writes).
>
> **Room SQLite `LIKE` Search Nuance:** Use `LOWER(col) LIKE '%' || LOWER(:escapedQuery) || '%' ESCAPE '\'` (not `... ESCAPE '\' COLLATE NOCASE`, since SQLite grammar binds `COLLATE` to operands rather than after `ESCAPE`) and escape `\`, `%`, and `_` via `VisitRepository.escapeLikeQuery()`.

### Room Tables
1. **`pub_visits` (`PubVisitEntity`)**:
   - `visitId: String` (UUID PK)
   - `pubId: String` (canonical OSM ID, e.g. `way/31235539`)
   - `pubName: String` (denormalized, fallback `"Unnamed Local Pub"`)
   - `brand: String?`, `postcode: String?`
   - `enteredAtEpochMs: Long`
   - `localDate: String` (`YYYY-MM-DD` from injected device local `Clock`)
   - `synced: Boolean`
   - Supports **Visited Pubs (R7)** via `GROUP BY pubId` (`COUNT(*)`, `MIN/MAX(enteredAtEpochMs)`) and **Visit History (R8)** via chronological query + search filter on `pubName`, `brand`, `postcode`.

2. **`point_transactions` (`PointTransactionEntity`)**:
   - `txId: String` (**Deterministic PK**: `"{pubId}_{localDate}_{source}"`)
   - `pubId: String`, `pubName: String`
   - `source: PointSource` (`PUB_ENTRY` | `MINI_GAME`)
   - `delta: Int` (`+1`)
   - `awardedAtEpochMs: Long`, `localDate: String`
   - `gameType: String?` (e.g., `"SPLIT_THE_G"`)
   - `synced: Boolean`
   - Using `OnConflictStrategy.IGNORE` on `txId` enforces the **once-per-pub-per-local-day** rule atomically for both `PUB_ENTRY` and `MINI_GAME`.

### Preferences DataStore (`user_prefs`)
- `selectedPuckModel: String` (default `PuckModel.BEER_BOTTLE.name`)
- `isWelcomeCompleted: Boolean`
- `backgroundNudgesEnabled: Boolean` (default `false`, opt-in)

## 2. Firebase Architecture (Single Prod Project, Email/Password Only)

- **Single Production Project:** Keep `google-services.json` out of public Git (inject via CI secrets).
- **Auth Provider:** Email & Password only for V1.
- **Map HUD Integration:** Show a `"Sign In"` / Create Account button in the top-right of `MapScreen` for guests. Once authenticated, switch it to an Account Settings / Info button (display name, 3D avatar switcher, sync status, Sign Out, and mandatory Play Store **Delete Account** action).
- **Guest Migration (`GuestDataMigrator`):** On account creation or sign-in, batch-upload all unsynced local `pub_visits` and `point_transactions` to Firestore, pull any existing cloud history from other devices, and merge locally so multi-device sync is seamless.

### Firestore Collections & Security Rules
- `users/{uid}` — `displayName`, `email`, `selectedPuckModel`, `totalPoints`, `uniquePubsCount`, `createdAt`, `updatedAt`. Restrict read/write to `request.auth.uid == uid`.
- `users/{uid}/visits/{visitId}` — Mirrors `pub_visits`.
- `users/{uid}/points/{txId}` — Mirrors `point_transactions`. Enforce `allow create: if request.auth.uid == uid && !exists(...)` and disallow updates/deletes (except full account deletion) so devices cannot double-award a daily point.
- `leaderboard/{uid}` — Public-read projection (`displayName`, `totalPoints`, `uniquePubsCount`, `selectedPuckModel`) ordered by `totalPoints DESC`. Guests see a Mr Stout sign-in prompt instead of participating; signed-in users see Top-50 + pinned `"Your Rank"`.

## 3. Compliance & Testing Checklist

- Implement **Delete Account** inside Account Settings (deletes `users/{uid}`, subcollections, `leaderboard/{uid}`, and Firebase Auth account) for Google Play policy compliance.
- Enable **Firebase App Check (Play Integrity)** before public release.
- Verify with `VisitHistoryE2ETest`, `DailyPointsLedgerE2ETest`, and `FirebaseSyncAndLeaderboardE2ETest` against the Firebase Local Emulator Suite (see `.agents/skills/emulator-e2e-qa/SKILL.md`).
