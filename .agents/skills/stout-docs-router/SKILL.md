---
name: stout-docs-router
description: >-
  Locate, read, and synchronize Stout & About's four authoritative project
  documents across the GitHub Wiki and Google Drive. Use whenever a task needs
  product requirements, design rules, technical specs, or documentation updates
  after shipping code so the agent never guesses or wastes tokens searching.
---

# Stout & About — Documentation & Knowledge Router

Use this skill to jump directly to the exact source of truth for any Stout &
About question and to keep documentation synchronized across the repository,
GitHub Wiki, and Google Drive.

## 1. Where Every Fact Lives (No Duplication)

Consult [references/doc-catalog.md](./references/doc-catalog.md) for exact
Google Doc IDs, Drive folder ID, GitHub Wiki slugs, and section maps.

| Need | Authoritative Document |
| --- | --- |
| Build setup, pinned versions, current codebase map, known tech debt | **AI Developer Onboarding Guide** |
| Requirement `R1–R12` completion status, locked-in decisions, roadmap | **Product Requirements & Feature Tracker** |
| Rubber Hose colors, forced 9pm Day/Night theme, fonts, Map HUD, Mr Stout copy, 3D avatars | **UI/UX Design System & Mr Stout Brand Guide** |
| Geofencing/overlap rules, Room & Firebase schemas, UK GeoJSON Action, Split the G AI spec, Emulator E2E QA | **Technical Design & QA Playbook** |
| Mapbox SDK Compose/3D/GeoJSON APIs | Official [Mapbox Android SDK Guides](https://docs.mapbox.com/android/maps/guides/) |

## 2. How to Read Docs Efficiently

1. **Prefer local skills first** (`.agents/skills/*/SKILL.md`) for day-to-day coding tasks—they already distil the core rules without network calls.
2. **Fetch the GitHub Wiki** when you need the full latest Markdown spec:
   - Clone or pull `git@github.com:bradleytenuta/StoutAndAbout.wiki.git` into a scratch directory (never inside the Android repo working tree), or read the live page URLs in [references/doc-catalog.md](./references/doc-catalog.md).
3. **Read Google Docs directly by ID** (never search Drive blindly) if the `gdocs` CLI is connected:
   ```bash
   gdocs readonly read <DOC_ID>
   ```

## 3. Keeping Documentation Synchronized After Shipping a Feature

Whenever a PR completes a requirement, changes a schema/version, or closes tech debt:

1. Update the status and codebase evidence in **Product Requirements & Feature Tracker** (Google Doc `1ts2DJxfMk3xo05JgF9Az3wszaNV7J4gnK-7YSS1aHJ0` + Wiki `Product-Requirements-and-Feature-Tracker.md`).
2. Update any changed baseline code/versions/tech debt in **AI Developer Onboarding Guide** (`18cgTSEA56N-XStUDnAby98UPLjy5kW_YEMI6h6LS5S4` + Wiki `AI-Developer-Onboarding-Guide.md`) and root `Gemini.md`.
3. Update the relevant `.agents/skills/*/SKILL.md` file in the same PR so future AI sessions stay accurate.
4. Keep Google Docs and GitHub Wiki pages aligned—never duplicate specs across multiple docs; link to the owning doc instead.
