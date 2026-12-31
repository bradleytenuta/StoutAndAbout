# Stout & About — Specialist AI Agent Definitions

This folder contains focused specialist agent briefs for delegating work cleanly
without bloating context or mixing concerns. An orchestrator agent (e.g., via
`define_subagent` / `invoke_subagent`) or a developer starting a targeted chat
can load one of these briefs alongside its listed skills.

| Agent File | Role | Primary Skills | Owned Requirements |
| --- | --- | --- | --- |
| [mapbox-geospatial-engineer.md](./mapbox-geospatial-engineer.md) | Mapbox 3D, Camera, GeoJSON & Geofencing | `mapbox-3d-and-geofencing`, `stout-docs-router` | `R2`, `R3`, `R4`, `R5`, `R6` |
| [rubber-hose-ui-designer.md](./rubber-hose-ui-designer.md) | Jetpack Compose UI, Forced Day/Night Theme & Mr Stout Copy | `rubber-hose-ui-and-mr-stout`, `stout-docs-router` | `R1`, `R12`, Map HUD & all screens |
| [firebase-backend-architect.md](./firebase-backend-architect.md) | Room, DataStore, Points Ledger, Firebase Sync & Split the G AI | `firebase-sync-and-points`, `split-the-g-minigame`, `stout-docs-router` | `R7`, `R8`, `R9`, `R10`, `R11` |
| [android-qa-automation-engineer.md](./android-qa-automation-engineer.md) | Android Emulator E2E Automation & Regression QA | `emulator-e2e-qa`, `stout-docs-router` | `R1–R12` verification |
| [docs-and-requirements-maintainer.md](./docs-and-requirements-maintainer.md) | Syncing `Gemini.md`, Skills, GitHub Wiki & Google Docs | `stout-docs-router` | Cross-cutting documentation parity |

## Usage Pattern

1. Pick the specialist matching the task domain.
2. Read the agent brief + only its listed `.agents/skills/*/SKILL.md` files.
3. Never duplicate work across domains—hand off UI copy/theming to `rubber-hose-ui-designer`, E2E emulator assertions to `android-qa-automation-engineer`, and final status updates to `docs-and-requirements-maintainer`.
