---
name: rubber-hose-ui-and-mr-stout
description: >-
  Build or style Jetpack Compose screens, Map HUD overlays, themes, typography,
  pub brand icons, and Mr Stout notifications/copy in Stout & About. Use
  whenever touching UI components, colors, themes, icons, or user-facing text.
---

# Rubber Hose UI/UX & Mr Stout Brand Skill

Follow these exact visual, behavioral, and copy constraints for every screen
and component in Stout & About (source of truth: *UI/UX Design System & Mr
Stout Brand Guide*).

## 1. Strict 3-Color Palette & Forced Local-Clock Day/Night Theme

Only use tokens from `app/src/main/java/com/bradleytenuta/stoutandabout/ui/theme/Color.kt`:

- `RubberHoseBlack` (`#FF000000`)
- `RubberHoseWhite` (`#FFFFFFFF`)
- `RubberHoseParchment` (`#FFD1AA73`)

**Mandatory Theme Rules:**
1. Keep `dynamicColor = false` permanently in `StoutAboutTheme`.
2. **Ignore `isSystemInDarkTheme()`!** The entire app—including `WelcomeScreen`, `MapScreen` HUD, sheets, lists, modals, and `StatusBarProtection`—must follow the **device's local clock** via an injectable `Clock` (for testability):
   - **Day Mode (`06:00–20:59`):** Parchment surfaces/background, Black ink/outlines/primary, White elevated cards & FABs, dark status bar icons.
   - **Night Mode (`21:00–05:59`):** Black surfaces/background, White ink/outlines/primary, Parchment accents/badges/active states, light status bar icons.

## 2. Typography & Rubber Hose Component Styling

- **Recommended Fonts** (bundle in `res/font/`): `Luckiest Guy` (or `Limelight`) for Display/Titles/Points, `Fraunces Bold` for Headings/Pub Cards, `Lora` for Body/Timestamps. Zero-asset fallback: `FontFamily.Serif` (`ExtraBold` / `Bold` / `Normal`).
- **Ink Outlines:** `2.dp` rounded borders (`RubberHoseBlack` in Day Mode; `RubberHoseWhite` or `RubberHoseParchment` in Night Mode).
- **Cel Shadows:** Crisp, unblurred `3.dp` bottom-right offset shadows on floating pills, cards, and FABs.
- **Shapes & Touch Targets:** `CircleShape` (`48.dp–56.dp`) for floating map FABs, `RoundedCornerShape(16.dp)` for cards/buttons, `RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)` for modal sheets, minimum `48.dp` tap targets.

## 3. Google Maps / Uber-Style Map HUD Layout

Keep the center 3D map canvas unobstructed and never cover Mapbox Logo or Attribution:

- **Top-Left:** Points Pill (`★ 42 pts`) → opens Points Breakdown screen.
- **Top-Right:** Account Button → `"Sign In"` pill/icon when guest; User Avatar/Settings button when signed in.
- **Bottom-Right FAB Rail:**
  1. Conditional **Mini-Game FAB** (visible *only* when `activePubs.isNotEmpty()`) → opens Mini-Game Selector sheet.
  2. **`FreeRoamButton`** (already implemented) → toggles Follow Mode / Free Roam.
- **Bottom-Center:** **Mr Stout Speech-Bubble `SnackbarHost`** above the bottom bar.
- **Bottom Navigation Bar:** `Map` • `Pubs & History` (2 tabs: Visited Pubs + searchable Visit History) • `Leaderboard`.

## 4. Sensory Rules (Zero Audio & Zero UI Haptics)

- **ZERO audio:** Never play sound effects, chimes, or music anywhere in the app (including mini-games).
- **ZERO UI haptics:** Never trigger vibration/haptic feedback for taps, pub entries, points, or mini-games. Haptics are allowed *only* if directly required to assist accurate location tracking.
- Rely on crisp visual motion instead (bouncy spring scales, checkmarks, Mr Stout speech bubbles).

## 5. Mr Stout Persona & Copy Guide

- **Non-Playable 2D Guide:** Mr Stout is a 2D Guinness/stout glass mascot (`ic_launcher.webp`, `mr_stout_talking.png`). Never make him a 3D playable `PuckModel`.
- **Voice (Classic Mickey Mouse):** Upbeat, plucky, polite, warm, encouraging—never sarcastic, flat, or pushy about drinking.
  - Pub Entry (`+1 pt`): *"Oh boy! You made it to The Crown — +1 point in the glass!"*
  - Same-Day Repeat Visit: *"Back at The Crown! Good to see you again — visit logged!"*
  - Split the G Win: *"Hot dog! Right through the G! That's a +1 bonus point, pal!"*
  - Split the G Retry: *"Aw shucks, just a whisker off the G! Take another sip and snap again!"*
  - Guest Leaderboard Prompt: *"Gosh, you're racking up points! Sign in to put your name on the board!"*

## 6. Pub Brand Logo Icons (`Branding.kt`)

Export as `128×128` transparent PNGs with bold circular Rubber Hose outlines in `app/src/main/assets/branding/`. Shipped: Greene King (173 London pubs), Wetherspoon (99), Default. Top next chains by `london-pubs.geojson` frequency: Fuller's (146), Young's (47), Nicholson's (46), Ember Inns (24), Shepherd Neame (15), Samuel Smith (12).
