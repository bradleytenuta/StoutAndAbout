# Stout & About — Example Prompts Library

Copy and paste these pre-structured prompts when working with Antigravity or any
coding agent on **Stout & About**. Each prompt points the AI directly to the
exact skill, agent brief, and spec section so it does not guess, hallucinate, or
waste tokens searching.

## Prompt Collections

- **[feature-implementation-prompts.md](./feature-implementation-prompts.md)** — Ready-to-run prompts covering Phases 1–4 of the Roadmap (`R5` STRtree & overlap credit, `R12` forced 9pm Day/Night theme & Rubber Hose font, `R7–R8` Visited Pubs & Visit History, `R9` Daily Points Ledger, `R4` UK-wide monthly GeoJSON GitHub Action, `R11` Firebase Auth/Sync & Leaderboard, and `R10` "Split the G" Camera + AI Vision).
- **[qa-and-maintenance-prompts.md](./qa-and-maintenance-prompts.md)** — Ready-to-run prompts for Android Emulator E2E QA suites, fixing `PubDataStoreTest.kt`, adding a new static 3D `PuckModel`, adding a new pub chain `Branding` icon, and syncing the GitHub Wiki + Google Docs after merging a PR.

## Prompting Tip

When giving a custom request, follow this 3-line pattern to keep token usage minimal:
```text
Using skill `.agents/skills/<skill-name>/SKILL.md` and the <Owner Doc> spec:
Implement <specific feature / fix> on a new branch.
Verify with `./gradlew assembleDebug` and add Emulator E2E assertions in `<TestClass>`.
```
