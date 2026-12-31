---
name: stout-docs-router
description: >-
  Locate, read, and maintain Stout & About's four authoritative project
  documents on the GitHub Wiki. Use whenever a task needs product requirements,
  design rules, technical specs, or documentation updates after shipping code
  so the agent never guesses or wastes tokens searching.
---

# Stout & About — Documentation & Knowledge Router

Use this skill to jump directly to the exact source of truth on the **GitHub
Wiki** (`git@github.com:bradleytenuta/StoutAndAbout.wiki.git`) for any Stout &
About question and to keep Wiki pages synchronized with the repository.

## 1. Where Every Fact Lives (No Duplication)

Consult [references/doc-catalog.md](./references/doc-catalog.md) for exact
GitHub Wiki page slugs, URLs, and section maps.

| Need | Authoritative GitHub Wiki Page |
| --- | --- |
| Build setup, pinned versions, current codebase map, known tech debt | **AI Developer Onboarding Guide** (`AI-Developer-Onboarding-Guide.md`) |
| Requirement `R1–R12` completion status, locked-in decisions, roadmap | **Product Requirements & Feature Tracker** (`Product-Requirements-and-Feature-Tracker.md`) |
| Rubber Hose colors, forced 9pm Day/Night theme, fonts, Map HUD, Mr Stout copy, 3D avatars | **UI/UX Design System & Mr Stout Brand Guide** (`UI-UX-Design-System-and-Mr-Stout-Brand-Guide.md`) |
| Geofencing/overlap rules, Room & Firebase schemas, UK GeoJSON Action, Split the G AI spec, Emulator E2E QA | **Technical Design & QA Playbook** (`Technical-Design-and-QA-Playbook.md`) |
| Mapbox SDK Compose/3D/GeoJSON APIs | Official [Mapbox Android SDK Guides](https://docs.mapbox.com/android/maps/guides/) |

## 2. How to Read Docs Efficiently

1. **Prefer local skills first** (`.agents/skills/*/SKILL.md`) for day-to-day coding tasks—they already distil the core rules without network calls.
2. **Fetch the GitHub Wiki** when you need the full latest Markdown spec:
   - Clone or pull `git@github.com:bradleytenuta/StoutAndAbout.wiki.git` into a temporary/scratch directory (never inside the Android repo working tree), or read the live page URLs in [references/doc-catalog.md](./references/doc-catalog.md).

## 3. Keeping GitHub Wiki Documentation Synchronized After Shipping

All project documentation lives and is maintained **exclusively in the GitHub Wiki** (all pages at the wiki root, no `docs/` subfolder). Whenever a PR completes a requirement, changes a schema/version, or closes tech debt:

1. Clone or pull `git@github.com:bradleytenuta/StoutAndAbout.wiki.git` into a temporary directory.
2. Update the status and codebase evidence in `Product-Requirements-and-Feature-Tracker.md`.
3. Update any changed baseline code, pinned versions, or closed tech debt in `AI-Developer-Onboarding-Guide.md` and root `Gemini.md`.
4. Update `UI-UX-Design-System-and-Mr-Stout-Brand-Guide.md` or `Technical-Design-and-QA-Playbook.md` only if design or technical specs changed—never duplicate specs across multiple pages; link to the owning page instead.
5. Update the relevant `.agents/skills/*/SKILL.md` file in the same repo PR so future AI sessions stay accurate, then commit and push the Wiki changes to `origin master`.
