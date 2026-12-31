# Stout & About — AI Developer Constitution & Knowledge Router

**Stout & About** (`com.bradleytenuta.stoutandabout`) is a Kotlin + Jetpack Compose Android app built on the Mapbox Maps SDK for Android. Inspired by Pokémon GO, it provides a 3D map interface that tracks the user's real-time GPS location, renders pub zones and brand logos from GeoJSON, automatically logs pub visits, awards daily points, and offers in-pub challenges hosted by **Mr Stout**.

> **Token-Efficiency Rule:** Do NOT guess requirements, visual styles, schemas, or test coordinates—and do NOT scan the entire codebase blindly. Use the **Documentation Router** and **Workspace Skills** below to load only the exact spec you need for the current task.

---

## 1. Authoritative Documentation Sources (Always Check Before Building)

All detailed product, design, architecture, and QA knowledge lives in **four single-source-of-truth documents**, synced across both the **GitHub Wiki** and **Google Drive (`Stout & About` folder `1tbAvZ9EMJ4PrIAZx-6iArZ3O-2omyCSN`)**:

| Document | GitHub Wiki Page | Google Doc ID | When to Read |
| --- | --- | --- | --- |
| **AI Developer Onboarding Guide** | [AI-Developer-Onboarding-Guide](https://github.com/bradleytenuta/StoutAndAbout/wiki/AI-Developer-Onboarding-Guide) | `18cgTSEA56N-XStUDnAby98UPLjy5kW_YEMI6h6LS5S4` | Repo setup, pinned versions, codebase map, current Mapbox/visit baseline, tech debt. |
| **Product Requirements & Feature Tracker** | [Product-Requirements-and-Feature-Tracker](https://github.com/bradleytenuta/StoutAndAbout/wiki/Product-Requirements-and-Feature-Tracker) | `1ts2DJxfMk3xo05JgF9Az3wszaNV7J4gnK-7YSS1aHJ0` | Requirements `R1–R12` completion status, locked-in decisions, Post-V1 backlog, 4-phase roadmap. |
| **UI/UX Design System & Mr Stout Brand Guide** | [UI-UX-Design-System-and-Mr-Stout-Brand-Guide](https://github.com/bradleytenuta/StoutAndAbout/wiki/UI-UX-Design-System-and-Mr-Stout-Brand-Guide) | `1H9HNdUJNXNb7wcl175FclDvmFuR9J9ATj8awmdp7rCQ` | Rubber Hose colors, forced 9pm Day/Night theme, fonts, Map HUD wireframe, silent/no-haptics rule, Mr Stout persona, static 3D avatars. |
| **Technical Design & QA Playbook** | [Technical-Design-and-QA-Playbook](https://github.com/bradleytenuta/StoutAndAbout/wiki/Technical-Design-and-QA-Playbook) | `1T9jELklV66gS3jTLn9kKN-xVyVl-_oturjypDzaYb40` | Geofencing & overlap rules, Room/Firebase schemas, UK monthly GeoJSON Action, Split the G Camera+AI spec, Emulator E2E QA matrix. |

- **Official Mapbox Docs (Primary SDK Source of Truth):** https://docs.mapbox.com/android/maps/guides/

---

## 2. Workspace AI Customizations (`.agents/`)

Activate the relevant progressive-disclosure skill instead of re-deriving rules:

- **`.agents/skills/stout-docs-router/SKILL.md`** — Fetch/sync GitHub Wiki & Google Docs (`gdocs`/`gdrive`) and update requirement status after shipping.
- **`.agents/skills/mapbox-3d-and-geofencing/SKILL.md`** — Mapbox Compose effects, `LocationPuck3D`, Follow vs. Free Roam, JTS `STRtree`, instant/overlap visits, UK GeoJSON pipeline, optional background nudges.
- **`.agents/skills/rubber-hose-ui-and-mr-stout/SKILL.md`** — 3-color palette, forced `21:00–05:59` local-clock Night Mode, Rubber Hose typography/borders, Google Maps/Uber Map HUD, silent/no-haptics mandate, Mr Stout Mickey-Mouse copy.
- **`.agents/skills/firebase-sync-and-points/SKILL.md`** — Guest-first Room + DataStore schemas, daily-per-pub point ledger, single-prod Email/Password Firebase Auth + Firestore sync, Leaderboard, and Delete Account compliance.
- **`.agents/skills/split-the-g-minigame/SKILL.md`** — In-pub Mini-Game FAB + selector sheet, CameraX capture, and secure Gemini Vision verification for **Split the G**.
- **`.agents/skills/emulator-e2e-qa/SKILL.md`** — Real verified `adb emu geo fix` test coordinates from `london-pubs.geojson`, Firebase Emulator + injected `Clock` patterns, and R1–R12 Emulator E2E tests.
- **`.agents/agents/`** — Specialist agent briefs (Mapbox/Geospatial, Rubber Hose UI, Firebase Backend, Android QA, Docs Maintainer).
- **`.agents/prompts/`** — Copy-paste example prompts for every roadmap phase, asset addition, and maintenance task.

---

## 3. Current Technical Stack (Pinned in `HEAD`)

- **Language & JVM:** Kotlin `2.2.10` (`kotlin-compose` `2.2.10`) • Java `11`
- **Build System:** Gradle Wrapper `9.5.0` • AGP `9.3.1`
- **Android SDK:** `compileSdk = 36` (minor API level 1) • `minSdk = 36` • `targetSdk = 36`
- **UI Framework:** Jetpack Compose BOM `2026.02.01` • Material 3 • Material Icons Extended • `androidx-activity-compose` `1.8.0` • `androidx-core-ktx` `1.10.1` • `androidx-lifecycle-runtime-ktx` `2.6.1`
- **Map Engine:** Mapbox Maps SDK `11.29.0` (`com.mapbox.maps:android-ndk27:11.29.0` & `com.mapbox.extension:maps-compose-ndk27:11.29.0`)
- **Geospatial Engine:** JTS Topology Suite `1.20.0` (`org.locationtech.jts:jts-core`)
- **Secrets:** `MAPBOX_DOWNLOADS_TOKEN` in local untracked `gradle.properties` (used in `settings.gradle.kts` & injected as `R.string.mapbox_access_token`). Never commit tokens, `google-services.json`, or Gemini API keys.

---

## 4. Non-Negotiable Product & Engineering Rules

1. **Mapbox Official Guides First:** Always verify Mapbox Compose, 3D puck, viewport, and GeoJSON APIs against [Mapbox Android SDK Guides](https://docs.mapbox.com/android/maps/guides/).
2. **Strict 3-Color Rubber Hose Palette:** Use ONLY `RubberHoseBlack` (`#FF000000`), `RubberHoseWhite` (`#FFFFFFFF`), and `RubberHoseParchment` (`#FFD1AA73`) from `app/src/main/java/com/bradleytenuta/stoutandabout/ui/theme/Color.kt`. Keep `dynamicColor = false`.
3. **Forced Local-Clock Day/Night Theme:** The entire app switches to Night Mode from `21:00–05:59` local device time (matching Mapbox `NIGHT`) and Day Mode from `06:00–20:59`, **ignoring** the user's phone OS dark-mode setting.
4. **Zero Audio & Zero UI Haptics:** The app must be completely silent (no sound effects/music) and use no haptic feedback unless directly required to improve location tracking accuracy.
5. **Mr Stout Persona & 3D Avatar Rules:** **Mr Stout** (`ic_launcher.webp`, `mr_stout_talking.png`) is a non-playable 2D mascot with classic upbeat **Mickey Mouse** energy—never create a 3D map avatar for him. Playable 3D avatars (`domain/PuckModel.kt`) must be static upright objects (like `beer_bottle.glb`) because Mapbox `LocationPuck3D` does not support animations yet.
6. **Follow Mode & Free Roam Constraints:** Default to 3rd-person Follow Mode with all 7 manual map gestures disabled (`FreeRoamEffect.kt`); gestures unlock only when the user explicitly toggles `FreeRoamButton`.
7. **Instant Visits & Overlap Rule:** Visit acknowledgement and daily points (`+1`/pub/local day) trigger **instantly** on GPS zone entry (foreground primary; optional opt-in background push nudge when closed). Overlapping pub zones award credit for **all** overlapping pubs.
8. **Guest-First Auth & Single-Prod Firebase:** Guests persist visits/points locally in Room/DataStore. Email & Password is the sole Firebase Auth provider for V1 (single prod project); signing in migrates guest data and unlocks the Leaderboard.
9. **V1 Mini-Game ("Split the G"):** In-pub Map HUD button → Mini-Game menu → CameraX pint photo verified securely via Google Cloud AI (Gemini Vision, never client-side API key) for `+1` bonus point/pub/day.
10. **Emulator E2E Verification Required:** Every implemented requirement must include automated Android Emulator E2E tests (`androidTest`) verifying real UI and injected GPS/clock behavior before merging.

---

## 5. Fast Codebase Map

- `StoutAndAboutApplication.kt` / `PubDataStore.kt` — Async startup GeoJSON load (`assets/london-pubs.geojson`, 3,182 features) into `StateFlow<List<Pub>>`.
- `MainActivity.kt` / `StatusBarProtection.kt` — Edge-to-edge host, Mapbox `PermissionsManager`, onboarding vs. map routing.
- `pages/welcome/` — `WelcomeScreen.kt`, `LocationPermissionPage.kt`, `CharacterSelectionPage.kt`.
- `pages/map/` — `MapScreen.kt`, `StoutAndAboutMap.kt`, `FreeRoamButton.kt`.
- `effects/` — `StandardStyleEffect.kt`, `PubPolygonsEffect.kt`, `LocationVisitEffect.kt`, `FreeRoamEffect.kt`, `SnackbarHost.kt`.
- `domain/` — `Pub.kt`, `PuckModel.kt`, `Branding.kt`.
- `util/` — `GeometryUtils.kt` (Mapbox GeoJSON ↔ JTS helpers).
- `ui/theme/` — `Color.kt`, `Theme.kt`, `Type.kt`.
