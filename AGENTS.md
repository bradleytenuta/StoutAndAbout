# AGENTS.md — Stout & About Agent Workspace Index

This repository follows the cross-agent customization layout under `.agents/`. **Read `Gemini.md` first** for the project constitution, pinned tech stack, non-negotiable product rules, and links to all four authoritative GitHub Wiki documentation pages.

## Quick Routing Table (Save Tokens — Load Only What You Need)

| If the user asks about... | Load Skill / File First |
| --- | --- |
| Finding specs, checking requirement status, or updating the GitHub Wiki | `.agents/skills/stout-docs-router/SKILL.md` |
| Mapbox 3D map, camera modes, static 3D pucks, GeoJSON, JTS `STRtree`, geofencing, or UK monthly updates | `.agents/skills/mapbox-3d-and-geofencing/SKILL.md` |
| Compose UI screens, Rubber Hose colors/fonts, 9pm Day/Night theme, Map HUD layout, or Mr Stout copy | `.agents/skills/rubber-hose-ui-and-mr-stout/SKILL.md` |
| Visited Pubs, Visit History, Daily Points Ledger, Room/DataStore, Firebase Auth/Firestore, or Leaderboard | `.agents/skills/firebase-sync-and-points/SKILL.md` |
| In-pub Mini-Game button/menu, CameraX, or "Split the G" Google Cloud AI verification | `.agents/skills/split-the-g-minigame/SKILL.md` |
| Writing or running Android Emulator E2E tests, GPS coordinates (`adb emu geo fix`), or fixing `PubDataStoreTest` | `.agents/skills/emulator-e2e-qa/SKILL.md` |
| Delegating to a focused specialist subagent | `.agents/agents/README.md` |
| Ready-to-use prompts for features, assets, QA, or doc sync | `.agents/prompts/README.md` |

## Fast Verification Commands

```bash
./gradlew assembleDebug
./gradlew testDebugUnitTest
./gradlew connectedDebugAndroidTest
```

## GitHub Issue Workflow Rule

Whenever making a code change or opening a PR to resolve a GitHub Issue, update that issue before finishing: check off completed acceptance criteria and E2E verification boxes, update its `Current Status` and `status:*` label (e.g. `status: in-review` once the PR is ready), and leave a comment linking the PR and verification results.
