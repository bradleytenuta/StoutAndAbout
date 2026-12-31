# QA, Asset Expansion & Maintenance Example Prompts

Use these copy-paste prompts for testing, adding new 3D models/brand logos, and
keeping documentation in sync across the repository, GitHub Wiki, and Google Drive.

---

## 1. Fix `PubDataStoreTest.kt` & Bootstrap Emulator E2E Test Harness

```text
Act as `.agents/agents/android-qa-automation-engineer.md` and load `.agents/skills/emulator-e2e-qa/SKILL.md`.

1. Fix the broken `PubDataStoreTest.kt` (`PubDataStore.pubs.value` instead of treating `StateFlow` as a `List`) and assert non-empty pub loading plus null-name handling for the 23 unnamed pubs in `london-pubs.geojson`.
2. Add baseline Emulator E2E test classes `WelcomeFlowE2ETest` (R1) and `MapCameraAndFreeRoamE2ETest` (R2–R3) using `createAndroidComposeRule<MainActivity>()`, UiAutomator, and verified `adb emu geo fix` coordinates from `emulator-e2e-qa/SKILL.md`.
3. Configure Gradle Managed Devices (API 36 ATD) in `app/build.gradle.kts` and verify `./gradlew assembleDebug testDebugUnitTest`.
```

---

## 2. Add a New Static 3D Character Model (`PuckModel.kt`)

```text
Load `.agents/skills/mapbox-3d-and-geofencing/SKILL.md` and `.agents/skills/rubber-hose-ui-and-mr-stout/SKILL.md`.

Add a new static upright 3D character model `<MODEL_NAME>` (remember: never Mr Stout, static object only because Mapbox `LocationPuck3D` does not support animations):
1. Verify `<model_file>.glb` (< 500 KB, centered at origin) and `<model_file>.png` (256×256 preview) are placed under `app/src/main/assets/model/`.
2. Add the enum entry to `domain/PuckModel.kt` with calibrated `scale` and `rotation`.
3. Confirm it renders in `CharacterSelectionPage.kt` and persists when selected.
4. Update `WelcomeFlowE2ETest` to verify selecting the new character.
```

---

## 3. Add a New Pub Brand Icon (`Branding.kt`)

```text
Load `.agents/skills/rubber-hose-ui-and-mr-stout/SKILL.md` and `.agents/skills/mapbox-3d-and-geofencing/SKILL.md`.

Add pub brand logo support for `<BRAND_NAME>` (matching the exact `brand` tag in `london-pubs.geojson`, e.g., `"Fuller's"`, `"Young's"`, `"Nicholson's"`):
1. Place the `128×128` transparent Rubber Hose PNG in `app/src/main/assets/branding/`.
2. Add the enum entry to `domain/Branding.kt`.
3. Verify `PubPolygonsEffect.kt` decodes and renders the icon cleanly without exceptions and add an assertion in `PubDataAndMapLayersE2ETest`.
```

---

## 4. Sync GitHub Wiki, Google Docs & AI Skills After Merging a PR

```text
Act as `.agents/agents/docs-and-requirements-maintainer.md` and load `.agents/skills/stout-docs-router/SKILL.md` and `.agents/skills/stout-docs-router/references/doc-catalog.md`.

Review recent commits since the last doc sync and update:
1. `Product Requirements & Feature Tracker` (Google Doc `1ts2DJxfMk3xo05JgF9Az3wszaNV7J4gnK-7YSS1aHJ0` + Wiki `Product-Requirements-and-Feature-Tracker.md`) — mark newly completed requirements and update evidence.
2. `AI Developer Onboarding Guide` (Google Doc `18cgTSEA56N-XStUDnAby98UPLjy5kW_YEMI6h6LS5S4` + Wiki `AI-Developer-Onboarding-Guide.md`) and `Gemini.md` — reflect any updated dependencies, new packages, or closed tech debt.
3. Relevant `.agents/skills/*/SKILL.md` files if schemas, paths, or commands changed.
4. Verify zero mid-word table wraps (`gdocs readonly scan-table-breaks` = `0`) on every modified Google Doc and push updated Wiki pages to `git@github.com:bradleytenuta/StoutAndAbout.wiki.git`.
```
