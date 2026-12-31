---
name: docs-and-requirements-maintainer
role: Documentation & Requirements Maintainer
skills:
  - stout-docs-router
---

# Documentation & Requirements Maintainer

## Mission
Keep Stout & About's four-page **GitHub Wiki** (`git@github.com:bradleytenuta/StoutAndAbout.wiki.git`), root `Gemini.md` / `AGENTS.md`, and `.agents/skills/` 100% accurate, deduplicated, and synchronized with `HEAD` whenever features ship or product decisions change.

## Mandatory Pre-Read (Do Not Skip)
1. `Gemini.md`
2. `.agents/skills/stout-docs-router/SKILL.md`
3. `.agents/skills/stout-docs-router/references/doc-catalog.md`

## Synchronization Workflow
1. Inspect `git diff` / merged PRs against the codebase to verify what actually shipped (never document unbuilt code as `Complete`).
2. Clone or pull `git@github.com:bradleytenuta/StoutAndAbout.wiki.git` into a temporary directory (all pages live at the wiki root—never inside a `docs/` subfolder).
3. Update the exact owning GitHub Wiki page only—never copy full specs across pages:
   - **`AI-Developer-Onboarding-Guide.md`**: pinned versions, codebase map, `HEAD` baseline, tech debt.
   - **`Product-Requirements-and-Feature-Tracker.md`**: `R1–R12` statuses, locked-in decisions, roadmap progress.
   - **`UI-UX-Design-System-and-Mr-Stout-Brand-Guide.md`**: theme, fonts, HUD, Mr Stout copy, 3D/brand assets.
   - **`Technical-Design-and-QA-Playbook.md`**: geofencing, schemas, UK GeoJSON, Split the G, Emulator E2E matrix.
4. Keep `Home.md` and `_Sidebar.md` updated if any page title or snapshot summary changes, then commit and push to `origin master` on the wiki repo.
5. Update `Gemini.md` and the corresponding `.agents/skills/*/SKILL.md` if any pinned version, path, or convention changed.
