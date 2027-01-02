---
name: mapbox-3d-and-geofencing
description: >-
  Implement or modify Mapbox Maps SDK Compose integration, 3D LocationPuck3D
  models, Follow Mode vs. Free Roam camera/gestures, GeoJSON pub layers,
  brand icons, JTS STRtree geofencing, UK-wide monthly GeoJSON pipelines, or
  optional closed-app geofence push nudges in Stout & About.
---

# Mapbox 3D, GeoJSON & Geofencing Skill

Always verify Mapbox SDK v11.29.0 (`android-ndk27` / `maps-compose-ndk27`) APIs
against the official [Mapbox Android SDK Guides](https://docs.mapbox.com/android/maps/guides/).

## 1. Existing Files to Inspect First

- `pages/map/StoutAndAboutMap.kt` — `MapboxMap` host, Logo/Attribution padding, `LocationPuck3D`.
- `effects/StandardStyleEffect.kt` — `MapboxStandardStyle` with `show3dObjects = true` and local-hour lighting (`DAWN` 6–8, `DAY` 9–17, `DUSK` 18–20, `NIGHT` 21–5).
- `effects/FreeRoamEffect.kt` — Follow Mode (`zoom = 17.0`, `pitch = 45.0`, `SyncWithLocationPuck`, all 7 gestures disabled) vs. Free Roam (gestures enabled within UK bounds `[-10.85, 49.82]` to `[2.02, 59.48]`, `minZoom = 5.0`).
- `effects/PubPolygonsEffect.kt` — Renders shared `SpatialPubIndex` buffered zones into `FillExtrusionLayer` (`"pubs-extrusion-layer"`, `#D8BFD8`, height `100.0`, opacity `0.9`) and centroid `PointAnnotationGroup` brand icons (`Branding.fromBrandName`, `iconSize = 0.5`, `maxZoom = 20.0`). **Always instantiate `GeoJsonSourceState` with `remember { GeoJsonSourceState(sourceId = "pubs-geojson-source") }`—never `rememberGeoJsonSourceState()`** (see Guardrail #5 below).
- `effects/LocationVisitEffect.kt` — Current baseline `OnIndicatorPositionChangedListener`.
- `util/GeometryUtils.kt` — Bidirectional Mapbox GeoJSON ↔ JTS helpers.
- `domain/PuckModel.kt`, `domain/Branding.kt`, `domain/Pub.kt`, `PubDataStore.kt`.

## 2. Locked-In Mapbox & Avatar Constraints

1. **Attribution Compliance:** Keep `Logo` and `Attribution` unobstructed above the bottom nav bar (never hide them; Telemetry opt-out relies on `Attribution`).
2. **Follow Mode Guardrail:** Never enable manual pan/zoom/rotate/pitch in Follow Mode—only unlock gestures when `isFreeRoam == true`.
3. **Static 3D Avatars Only (`PuckModel.kt`):** Mapbox `LocationPuck3D` does not support animations yet. Only add static upright `.glb` objects (< 500 KB, centered at origin, upright on Y-axis) with a matching `256×256` PNG preview in `assets/model/`. **Never create a 3D model for Mr Stout.**
4. **Effect Decomposition:** Keep every new map concern isolated as its own `@Composable` effect invoked inside `StoutAndAboutMap`'s `MapboxMap { ... }` lambda.
5. **Avoid `rememberGeoJsonSourceState()` for Large Datasets (`TransactionTooLargeException`):** Mapbox Compose's `rememberGeoJsonSourceState()` uses `rememberSaveable` under the hood and parcels the entire inlined `GeoJSONData` into Android's `SavedInstanceState` `Bundle` on Activity stop. With 3,182 buffered pub polygons (~9.87 MB), this exceeds Android's 1 MB Binder limit and crashes the app whenever backgrounded or recreated. Always use `remember { GeoJsonSourceState(sourceId = "pubs-geojson-source") }` instead and let `PubDataStore` retain the dataset in memory.

## 3. Target Geofencing & Visit Detection Spec (R5)

1. **Shared Spatial Index (`SpatialPubIndex`):** Precompute buffered JTS geometries once on `Dispatchers.Default` during `PubDataStore.initialize()` and index them in a JTS `STRtree`. Share the exact buffered zones between `PubPolygonsEffect` and `LocationVisitEffect` so **all** `Polygon`, `MultiPolygon`, `Point`, and `LineString` pubs trigger entry detection cleanly.
2. **Instant Entry & Overlapping Zones:** No dwell delay. Query `strTree.query(userPoint.envelopeInternal).filter { it.bufferedJts.contains(userPoint) }`. Track `activePubIds: Set<String>` (NOT a single `currentPubId`). If the user overlaps 2+ pub zones simultaneously, **acknowledge, log, and award daily points for ALL matching pubs**.
3. **Null-Name Safety:** 23 features in `london-pubs.geojson` lack `name`; always fallback `pub.name?.takeIf { it.isNotBlank() } ?: "Unnamed Local Pub"`.
4. **Optional Closed-App Push Nudge:** Foreground tracking is primary. If implementing background entry nudges, use Play Services `GeofencingClient` (up to 100 active hardware geofences refreshed around the user via `WorkManager`) posting a **silent** notification deep-linking to `MapScreen`. Keep `POST_NOTIFICATIONS` + `ACCESS_BACKGROUND_LOCATION` strictly opt-in in Account Settings with prominent disclosure.

## 4. UK-Wide GeoJSON & Monthly GitHub Action (R4 Expansion)

- Minimize OSM properties (`id`, `name`, `brand`, `addr:postcode`/`postal_code`, `addr:city`, `addr:street`, `brewery`, `real_ale`), round coordinates to 5 decimal places (~1.1 m), and compress to `assets/uk-pubs.geojson.gz`.
- Preserve canonical OSM IDs (`way/...`, `node/...`, `relation/...`) as stable `pubId`.
- Schedule `.github/workflows/update-uk-pubs.yml` (`cron: '0 3 1 * *'` + `workflow_dispatch`) to query Overpass by UK region, validate feature count (≥ 40,000), bump `versionCode`/`versionName`, open a release PR, and produce a release AAB.

## 5. Verification Checklist

- Confirm `MAPBOX_DOWNLOADS_TOKEN` stays strictly in untracked `gradle.properties`.
- Run `./gradlew assembleDebug` and `VisitDetectionE2ETest` / `MapCameraAndFreeRoamE2ETest` using verified coordinates from `.agents/skills/emulator-e2e-qa/SKILL.md`.
