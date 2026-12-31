# Feature Implementation Example Prompts (Phases 1–4)

Use these copy-paste prompts to kick off each major deliverable cleanly.

---

## Phase 1A — Shared JTS `STRtree`, Point/LineString Coverage & Overlapping-Pub Credit (`R5`)

```text
Act as `.agents/agents/mapbox-geospatial-engineer.md` and load `.agents/skills/mapbox-3d-and-geofencing/SKILL.md` and `.agents/skills/emulator-e2e-qa/SKILL.md`.

Refactor `PubDataStore.kt`, `PubPolygonsEffect.kt`, and `LocationVisitEffect.kt` so that:
1. Buffered JTS geometries (0.00001° for Polygon/MultiPolygon, 0.00010° for Point/LineString) are precomputed once on `Dispatchers.Default` and indexed in a shared JTS `STRtree` (`SpatialPubIndex`).
2. `LocationVisitEffect` detects ALL geometry types instantly on entry (fixing the 1,277 Point and 5 LineString gap), tracks `activePubIds: Set<String>`, and credits ALL overlapping pubs simultaneously when zones overlap.
3. Null/blank pub names safely default to `"Unnamed Local Pub"`, and unused `circleMarkers` / `CircleAnnotationGroup` dead code in `PubPolygonsEffect.kt` is removed.
4. Expose `activePubs: StateFlow<List<Pub>>` for the future Mini-Game FAB.
5. Add `VisitDetectionE2ETest` using the verified London pub coordinates in `emulator-e2e-qa/SKILL.md` and verify `./gradlew assembleDebug`.
```

---

## Phase 1B — Forced Local-Clock Day/Night Theme, Rubber Hose Font & Mr Stout Copy (`R12`)

```text
Act as `.agents/agents/rubber-hose-ui-designer.md` and load `.agents/skills/rubber-hose-ui-and-mr-stout/SKILL.md`.

Update `ui/theme/Theme.kt`, `ui/theme/Type.kt`, `StatusBarProtection.kt`, `WelcomeScreen.kt`, and `effects/SnackbarHost.kt`:
1. Replace `isSystemInDarkTheme()` with an injectable local-clock provider so the entire app (including `WelcomeScreen` and `StatusBarProtection`) renders Day Theme from 06:00–20:59 and Night Theme from 21:00–05:59 local time, ignoring OS dark-mode preference while keeping `dynamicColor = false`.
2. Apply Rubber Hose `2.dp` ink outlines and crisp cel shadows using strictly `RubberHoseBlack`, `RubberHoseWhite`, and `RubberHoseParchment`.
3. Upgrade pub-entry notifications from raw Android `Toast` to Mr Stout's Mickey-Mouse copy via `SnackbarHost` (strictly silent, zero UI haptics).
4. Add `ThemeAndMascotE2ETest` asserting 14:00 Day Mode and 22:00 Night Mode even when OS dark mode is toggled.
```

---

## Phase 1C — Local Room Persistence, Visited Pubs & Searchable Visit History (`R7`, `R8`)

```text
Act as `.agents/agents/firebase-backend-architect.md` with `.agents/skills/firebase-sync-and-points/SKILL.md` and `.agents/skills/rubber-hose-ui-and-mr-stout/SKILL.md`.

Implement local offline-first visit tracking and UI:
1. Add Room (`pub_visits` table matching `PubVisitEntity`) and Preferences DataStore (`user_prefs` persisting `selectedPuckModel` and `isWelcomeCompleted`).
2. Wire `LocationVisitEffect` to log every confirmed pub entry to `VisitRepository`.
3. Add the Google Maps-style Bottom Navigation Bar (`Map`, `Pubs & History`, `Leaderboard`) while keeping Mapbox Logo/Attribution unobstructed.
4. Build the two-tab `Pubs & History` screen: (a) "Visited Pubs" passport showing unique pubs and completion count, and (b) "Visit History" styled like Google Maps Recents with search by name/brand/postcode, visit counts, and expandable timestamps.
5. Add `VisitHistoryE2ETest` verifying persistence across app kill/relaunch and search filtering.
```

---

## Phase 2A — Daily Points System & Points Breakdown Ledger (`R9`)

```text
Load `.agents/skills/firebase-sync-and-points/SKILL.md` and `.agents/skills/rubber-hose-ui-and-mr-stout/SKILL.md`.

Implement Requirement R9:
1. Add `point_transactions` Room table with deterministic primary key `txId = "{pubId}_{localDate}_{source}"` (`OnConflictStrategy.IGNORE`) using an injectable local `Clock`.
2. Award `+1` point (`PUB_ENTRY`) instantly on pub entry once per pub per local calendar day (still logging repeat same-day visits in history with 0 extra points, and crediting both pubs on overlapping zones).
3. Add the top-left Rubber Hose Points Pill (`★ X pts`) to `MapScreen` HUD tapping through to a `Points Breakdown` screen with `All / Pub Visits / Mini-Games` filters and chronological attribution.
4. Add `DailyPointsLedgerE2ETest` verifying instant `+1`, same-day duplicate block, and next-day reset via injected `Clock`.
```

---

## Phase 2B — UK-Wide Gzipped GeoJSON & Monthly GitHub Action (`R4` Expansion)

```text
Load `.agents/skills/mapbox-3d-and-geofencing/SKILL.md` and review *Technical Design & QA Playbook (§3)*.

Implement the UK-wide pub dataset pipeline:
1. Update `PubDataStore.kt` to stream-parse gzipped GeoJSON (`assets/uk-pubs.geojson.gz`, falling back to `london-pubs.geojson` if needed) on `Dispatchers.IO`.
2. Create `.github/workflows/update-uk-pubs.yml` scheduled on `cron: '0 3 1 * *'` (+ `workflow_dispatch`) that fetches UK pubs from Overpass by region, strips unused tags, rounds coordinates to 5 decimal places, validates ≥ 40,000 features with canonical OSM IDs, compresses to `uk-pubs.geojson.gz`, bumps `versionCode`/`versionName`, and opens a monthly release PR.
```

---

## Phase 3 — Single-Prod Firebase Auth, Cloud Sync, Leaderboard & Opt-In Background Nudge (`R11`, `R5`)

```text
Act as `.agents/agents/firebase-backend-architect.md` and load `.agents/skills/firebase-sync-and-points/SKILL.md`.

Implement Requirement R11 (single prod Firebase project, Email & Password only):
1. Add Firebase BoM (`firebase-auth`, `firebase-firestore`) without committing `google-services.json`.
2. Add the top-right Map HUD button showing "Sign In" for guests and switching to Account Settings (display name, 3D avatar switcher, sync status, opt-in closed-app pub push nudge toggle, Sign Out, and Play Store Delete Account) when signed in.
3. Implement `GuestDataMigrator` to upload local Room `pub_visits` and `point_transactions` on signup/login and sync across devices, plus Firestore Security Rules enforcing deterministic daily `txId` uniqueness.
4. Build the `Leaderboard` tab (Mr Stout guest sign-in prompt when logged out; Top-50 + pinned "Your Rank" when signed in).
5. Add `FirebaseSyncAndLeaderboardE2ETest` running against the Firebase Local Emulator Suite.
```

---

## Phase 4 — In-Pub Mini-Game Engine & "Split the G" Camera + Gemini Vision (`R10`)

```text
Act as `.agents/agents/firebase-backend-architect.md` and load `.agents/skills/split-the-g-minigame/SKILL.md` and `.agents/skills/rubber-hose-ui-and-mr-stout/SKILL.md`.

Implement Requirement R10:
1. Show the conditional Mini-Game FAB above `FreeRoamButton` whenever `activePubs.isNotEmpty()`, opening a Rubber Hose Mini-Game Selector Bottom Sheet backed by a modular `MiniGameRegistry`.
2. Register V1 game `SplitTheGGame`: request `CAMERA` permission just-in-time, render a silent CameraX preview with a Rubber Hose pint alignment reticle, downscale JPEG ≤ 1024px and strip EXIF.
3. Implement `SplitTheGVerifier` backed by Firebase AI Logic / Cloud Function (Gemini 2.5 Flash structured JSON verdict; zero client-side API keys, immediate photo disposal, friendly offline state).
4. Award `+1` `MINI_GAME` point once per pub per local day on pass (`confidence >= 0.75`), or show Mr Stout Mickey-Mouse encouragement with instant retry on miss.
5. Add `SplitTheGMiniGameE2ETest` using a fake `SplitTheGVerifier`.
```
