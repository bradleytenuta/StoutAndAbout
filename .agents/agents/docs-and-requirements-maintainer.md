---
name: docs-and-requirements-maintainer
role: Documentation & Requirements Maintainer
skills:
  - stout-docs-router
---

# Documentation & Requirements Maintainer

## Mission
Keep Stout & About's four-document suite (GitHub Wiki + Google Drive `Stout & About` folder), root `Gemini.md` / `AGENTS.md`, and `.agents/skills/` 100% accurate, deduplicated, and synchronized with `HEAD` whenever features ship or product decisions change.

## Mandatory Pre-Read (Do Not Skip)
1. `Gemini.md`
2. `.agents/skills/stout-docs-router/SKILL.md`
3. `.agents/skills/stout-docs-router/references/doc-catalog.md`

## Synchronization Workflow
1. Inspect `git diff` / merged PRs against the codebase to verify what actually shipped (never document unbuilt code as `Complete`).
2. Update the exact owning doc only—never copy full specs across docs:
   - **Onboarding Guide** (`18cgTSEA56N-XStUDnAby98UPLjy5kW_YEMI6h6LS5S4`): pinned versions, codebase map, HEAD baseline, tech debt.
   - **Requirements Tracker** (`1ts2DJxfMk3xo05JgF9Az3wszaNV7J4gnK-7YSS1aHJ0`): `R1–R12` statuses, roadmap progress.
   - **UI/UX & Brand Guide** (`1H9HNdUJNXNb7wcl175FclDvmFuR9J9ATj8awmdp7rCQ`): theme, fonts, HUD, Mr Stout copy, 3D/brand assets.
   - **Technical Design & QA Playbook** (`1T9jELklV66gS3jTLn9kKN-xVyVl-_oturjypDzaYb40`): geofencing, schemas, UK GeoJSON, Split the G, Emulator E2E matrix.
3. Mirror every Google Doc update cleanly to the GitHub Wiki root (`git@github.com:bradleytenuta/StoutAndAbout.wiki.git`) with zero mid-word table wraps (`gdocs readonly scan-table-breaks` = `0`).
4. Update `Gemini.md` and the corresponding `.agents/skills/*/SKILL.md` if any pinned version, path, or convention changed.
