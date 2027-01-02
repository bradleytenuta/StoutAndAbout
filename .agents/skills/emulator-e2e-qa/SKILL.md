---
name: emulator-e2e-qa
description: >-
  Write, run, or debug automated Android Emulator E2E instrumentation tests,
  inject verified London pub GPS coordinates, mock local clocks or Firebase
  Emulators, and validate requirements R1–R12 in Stout & About.
---

# Android Emulator E2E QA Skill

Authoritative spec: *Technical Design & QA Playbook (§5)*. Every requirement in
Stout & About must be verified by automated instrumentation tests running on a
real Android Emulator (API 36)—not unit tests alone.

## 1. Verified Test Coordinates (from `app/src/main/assets/london-pubs.geojson`)

Use these real coordinates with `adb emu geo fix <lng> <lat>` (note: `adb` takes **longitude first, latitude second**):

| Scenario | Pub Name & OSM ID | Type / Brand | Command |
| --- | --- | --- | --- |
| Branded Polygon | The Railway Tavern (`way/31235539`, EC2M 7NX) | Polygon • Greene King | `adb emu geo fix -0.083403 51.517498` |
| Second Branded Polygon | The Gilpin's Bell (`relation/2981008`) | Polygon • Wetherspoon | `adb emu geo fix -0.065438 51.610057` |
| Default Brand Polygon *(Overlapping OSM Pair)* | Punch Tavern (`relation/7037852`, EC4Y 8DT) & The Punch Tavern (`way/220287079`, EC4Y 1DE) | Overlapping Polygons • Default | `adb emu geo fix -0.104902 51.513985` |
| Point-Only Pub | King of Prussia (`node/451152`, N3 1DH) | Point • Default | `adb emu geo fix -0.194608 51.600840` |
| Outside Any Pub | Hyde Park Center (control point) | Open Space | `adb emu geo fix -0.165730 51.507268` |

> **Dataset Overlap Nuance (`Punch Tavern`):** In `assets/london-pubs.geojson`, `Punch Tavern` (`relation/7037852`) and `The Punch Tavern` (`way/220287079`) share overlapping building polygons at `-0.104902 51.513985`. Under the R5 overlap dual-credit rule, visiting that coordinate legitimately logs **2** unique `pubId`s. For non-overlapping single-pub count tests, pair `The Railway Tavern` (`way/31235539`), `The Gilpin's Bell` (`relation/2981008`), or `King of Prussia` (`node/451152`); use `Punch Tavern` specifically to verify real-dataset overlapping persistence.

## 2. E2E Architecture & Determinism Rules

1. **Test Harness:** Use `createAndroidComposeRule<MainActivity>()` + `UiAutomator` (for OS permission dialogs) + `androidx.test.ext.junit.runners.AndroidJUnit4`.
2. **Injectable Clock:** Never hardcode `Calendar.getInstance()` or `LocalDate.now()` directly inside untestable lambdas—inject a `Clock` so `ThemeAndMascotE2ETest` can assert 14:00 Day Mode vs. 22:00 Night Mode (ignoring OS dark mode) and `DailyPointsLedgerE2ETest` can advance midnight.
3. **Firebase Local Emulator:** Point `FirebaseAuth` and `FirebaseFirestore` to `10.0.2.2` emulators during `androidTest` runs so `FirebaseSyncAndLeaderboardE2ETest` never mutates production data.
4. **Fake AI Verifier:** Inject a fake `SplitTheGVerifier` during `SplitTheGMiniGameE2ETest` to test pass/fail/offline states deterministically at zero cloud cost.
5. **Cold-Restart Disk Persistence Pattern:** Never kill the app process directly from inside an in-process instrumentation test (it kills the JUnit runner). Instead, use `createEmptyComposeRule()` + `ActivityScenario.launch(MainActivity::class.java)`, close the scenario (`scenario.close()`), call `AppDependencies.resetForColdRestartTesting()` (closes Room so SQLite reopens cold from disk) + `PubDataStore.visitTracker.reset()`, park GPS at Hyde Park, and launch a fresh `ActivityScenario`.
6. **Compose Card & Clickable Semantics:** Put `Modifier.semantics(mergeDescendants = true) {}` on non-clickable list cards with `testTag`s so `onNodeWithTag(...).assertTextContains(...)` asserts child text cleanly and improves TalkBack accessibility. Note that `Modifier.clickable(...)` automatically merges descendants into the clickable container—any child `testTag` inside a clickable row/card must be queried with `useUnmergedTree = true` (e.g., `onNodeWithTag(visitHistoryCountTestTag(pubId), useUnmergedTree = true)`).
7. **Repeat-Visit Timestamp Assertions:** Format Visit History timestamps with seconds (`HH:mm:ss`) and ensure at least `1.1s` elapses between repeat pub entries in fast emulator tests (`composeRule.waitUntil { System.currentTimeMillis() - firstVisitEpochMs >= 1_100L }`) so two visits within the same minute render visibly distinct timestamps.

## 3. Required Test Classes (2–3 Assertions per Requirement)

- `WelcomeFlowE2ETest` (`R1`): Permission flow, green checkmark, disabled-until-selected character button, persisted `PuckModel`.
- `MapCameraAndFreeRoamE2ETest` (`R2–R3`): Follow Mode gesture lock, Free Roam toggle + Mr Stout snackbar, re-center transition.
- `PubDataAndMapLayersE2ETest` (`R4, R6`): Fix existing `PubDataStoreTest.kt` (`PubDataStore.pubs.value` instead of treating `StateFlow` as a `List`), verify null-name safety and brand bitmap loading.
- `VisitDetectionE2ETest` (`R5`): Polygon entry, Point entry, synthetic overlapping-pub dual credit, and exit reset at Hyde Park.
- `VisitHistoryE2ETest` (`R7–R8`): Unique visited count persisted across relaunch, repeat-visit counter increment, search filter.
- `DailyPointsLedgerE2ETest` (`R9`): Instant `+1 pt`, same-day duplicate blocked (`0 pts`), next-day clock advance awards `+1 pt`.
- `SplitTheGMiniGameE2ETest` (`R10`): FAB hidden outside pub, visible inside pub, Camera launch, positive/negative mocked AI verdict & daily cap.
- `FirebaseSyncAndLeaderboardE2ETest` (`R11`): Guest lock card + Sign In button, Email/Password signup migrating local guest records to Firestore, Account Settings toggle, Leaderboard rank display.
- `ThemeAndMascotE2ETest` (`R12`): Forced Day (`14:00`) vs. Night (`22:00`) theme overriding OS dark mode, Mr Stout drawable assertion.

## 4. Local & CI Commands

GitHub Actions CI (`.github/workflows/android-ci.yml`) runs `assembleDebug`, `testDebugUnitTest`, and `connectedDebugAndroidTest` on `ubuntu-latest` with KVM enabled and `reactivecircus/android-emulator-runner@v2` (`api-level: 36`, `target: google_apis`, `arch: x86_64`, `disable-animations: true`). Ensure `MAPBOX_DOWNLOADS_TOKEN` is set in GitHub Actions Secrets or Variables, and keep `gradlew` executable (`100755`) in Git.

```bash
# Build & unit tests
./gradlew assembleDebug
./gradlew testDebugUnitTest

# Full Android Emulator E2E suite (start Firebase emulators first for R11 tests)
firebase emulators:start --only auth,firestore
./gradlew connectedDebugAndroidTest
```
