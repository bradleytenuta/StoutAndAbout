---
name: split-the-g-minigame
description: >-
  Implement or maintain the in-pub GPS-gated Mini-Game launcher, selector menu,
  CameraX capture flow, and Google Cloud / Gemini Vision verification for
  "Split the G" in Stout & About (Requirement R10).
---

# In-Pub Mini-Game Engine & "Split the G" Skill

Authoritative spec: *Technical Design & QA Playbook (§4)* and *Product
Requirements & Feature Tracker (R10)*.

## 1. Map HUD Trigger & Modular Mini-Game Selector

1. Expose reactive `activePubs: StateFlow<List<Pub>>` from `LocationVisitEffect` / `SpatialPubIndex`.
2. Show the floating **Mini-Game FAB** in the bottom-right FAB rail of `MapScreen` **only while `activePubs.isNotEmpty()`**. Hide it immediately when the user leaves all pub zones.
3. Tapping the FAB opens a Rubber Hose **Mini-Game Selector Bottom Sheet** backed by a `MiniGameRegistry` interface (`id`, `title`, `description`, `bonusPoints`, `launchComposable`) so post-V1 games (*Pub Trivia Quickfire*, *The Perfect Pour*, *Beer Mat Flip*, *Mr Stout's Tray Dash*, *Dartboard 3-Dart*) plug in cleanly.
4. For V1, register one playable game: **`SplitTheGGame`** (`"Split the G — +1 pt"`).

## 2. "Split the G" CameraX & Google Cloud AI Verification Flow

1. **Permission:** Declare `<uses-permission android:name="android.permission.CAMERA" />` and `<uses-feature android:name="android.hardware.camera" android:required="false" />` in `AndroidManifest.xml`; request camera permission just-in-time when the user selects *Split the G*.
2. **Rubber Hose Viewfinder:** Render a live CameraX preview with a crisp pint-glass alignment reticle overlay and Mr Stout tip: *"Hold your pint level at eye height and snap a clear shot of the G!"* Follow the **Zero Audio & Zero Haptics** rule—add no custom shutter sounds or vibrations.
3. **On-Device Image Prep:** Resize the captured JPEG to ≤ `1024px` max dimension (~150–250 KB) and strip EXIF metadata before upload.
4. **Secure AI Verification (Never Ship Client API Keys):**
   - Route through **Firebase AI Logic (Vertex AI in Firebase)** protected by Firebase App Check, OR a **Firebase Cloud Function** calling **Gemini 2.5 Flash** with structured JSON output (`responseMimeType = "application/json"`).
   - Required JSON verdict schema:
     ```json
     {
       "isLivePintPhoto": true,
       "isGuinnessStout": true,
       "isGLogoVisible": true,
       "splitsTheG": true,
       "confidence": 0.91,
       "coachingTip": "Spot on! Right across the crossbar of the G."
     }
     ```
   - Discard the photo in memory immediately after inference; never persist user photos to Cloud Storage.
5. **Scoring & Edge Cases:**
   - Award `+1` point via `PointTransactionEntity` (`txId = "{pubId}_{localDate}_MINI_GAME"`, `source = MINI_GAME`, `gameType = "SPLIT_THE_G"`) only when all four booleans are `true` and `confidence >= 0.75`.
   - If the user already earned today's `MINI_GAME` point for this pub, show an `"Already Split Today!"` badge and do not award duplicate points.
   - If verification fails, display Mr Stout's Mickey-Mouse encouragement and allow instant retry (rate-limited at e.g. 15 AI checks/device/day).
   - If offline (common in basement pubs), show a friendly Mr Stout offline message without consuming a daily attempt.

## 3. Testability Hook

Inject a `SplitTheGVerifier` interface into the ViewModel/Composable so `SplitTheGMiniGameE2ETest` can swap in a deterministic fake verifier (positive verdict → `+1 pt` once/day; negative verdict → retry with `0 pts`) without hitting live Google Cloud endpoints.
