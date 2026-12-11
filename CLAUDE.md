# CLAUDE.md — The Trip Tracker

Native Android app (Kotlin) for groups on a trip to share expenses live. One person creates a trip and gets a 6-character code, the others join with it, everyone sees the same live dashboard, anyone logs expenses, and the app works out who owes whom.

## Read the docs first (mandatory)

**Before doing any work, read `docs/README.md` and then every file it lists that is relevant to the task.** The `docs/` folder is the single source of truth for what we are building. It was written from a long product discussion with the owner so that nothing depends on chat history. If the code and the docs disagree, the docs win until the owner says otherwise.

Reading order for a new session:
1. `docs/README.md` (index and glossary)
2. `docs/product-overview.md`
3. `docs/decisions-log.md` (what was decided, and what was superseded)
4. `docs/open-items.md` (what is NOT decided yet; never invent answers for these, ask the owner)
4b. `docs/development-plan.md` (phases, git workflow, which open items block which phase)
5. The topic files for the task at hand (lifecycle, expenses, money math, settlements, budget, offline, notifications, drive backup, location, data model, tech stack, brand, UI screens)

## Current project status

- Phase: **Phases 0–3 are done (Dec 2026). Next: Phase 4 (security rules and Cloud Functions core)**, which needs open items **1** (joining during closing) and **2** (how a removed member who is owed money confirms receipt) answered first. Phones are reached over wireless adb (the owner's USB adb driver fails with code 10). Specification, screen designs, and the development plan are approved.
- Repo state: docs are updated for Kotlin, and the old Expo shell has been removed (it remains in git history). The Kotlin scaffold exists (Gradle project, theme, JSON file store, navigation shell with placeholder screens); see the Progress list in `docs/development-plan.md`. The Firebase dev project `the-trip-tracker-dev` and its Google Cloud setup exist (see `docs/firebase-and-costing.md`, "What exists"). For any further console setup (production project, test users), **guide the owner step by step, one step at a time**; the owner performs the steps.
- Do not start a later phase before the current one's "Done when" checks pass.
- The build order, scope, tests, and "done when" checks for every phase are in `docs/development-plan.md`. Follow it phase by phase and tick the Progress list there.

## Working agreements with the owner

- Ask questions in groups, with your recommendation first, so the owner can answer "agree" or correct. Do not ask for things already in the docs.
- Never guess on items listed in `docs/open-items.md`. Ask.
- When a decision changes, update the relevant doc **and** append to `docs/decisions-log.md` (mark what it supersedes).
- **Git workflow (decided):** only the `main` branch, no feature branches or PRs. Commit small and often once development has started. **Push to GitHub in a batch after every 10 to 15 commits** (a "mega push"), and at the end of a phase if fewer are pending. Until the owner asks for development to start, commit/push only when asked. Commit messages follow the attribution rules supplied by the harness.
- No time estimates; just continue phase by phase.
- Keep explanations plain and short. The owner has built a native Kotlin app before and also knows React Native / JavaScript; not Dart.
- **Android only.** Test on the owner's Android phone. iOS is out of scope.

## Development rules (coding has started)

**Stack (fixed):** native Android, **Kotlin + Jetpack Compose + Material 3**, Hilt, Coroutines/Flow, WorkManager, kotlinx.serialization, Gradle Kotlin DSL with a version catalog. **Firebase** on the Blaze plan (Auth, Firestore, Storage, Cloud Functions in **TypeScript**, FCM). Live trips in Firestore; everything else on the phone in **JSON files** via `JsonFileStore` (no Room/SQLite); Google Drive (`drive.file`) is the permanent copy. Full details, libraries and app structure in `docs/tech-stack.md`; follow its layer rules (`domain` has no Android imports; UI goes through repositories; inject `Clock` and ID generator).

**Verify** with `gradlew test` and `gradlew lint` (and `tsc` for `functions/` and `firebase/` tests when touched). Test on the owner's phone over `adb` when a feature is done. Check current Android, Compose and Firebase docs before using an API you are unsure of.

**Money (non-negotiable):**
- All amounts are stored and computed as **integers in minor units** (`Long` paise/cents). Never use floating point for money.
- Rounding of uneven splits must be deterministic so every phone computes identical results (`docs/money-math.md`).
- The money math lives in one pure, dependency-free Kotlin module (`domain/money`) with unit tests written **before** the UI that uses it. The server's TypeScript copy must pass the same shared cases in `testdata/money/`.

**Rules enforced on the server, not only in the UI:**
- A member may write only their own expenses.
- Trip state (active → closing → closed) controls what is writable. Closing and closed trips must reject expense writes at the Firestore rules / Cloud Functions level.
- Admin-only actions (remove member, end trip, close trip, transfer admin, force-settle, edit budget) go through Cloud Functions or rules that check the admin role.
- Write Firestore security rule tests (emulator) alongside the rules.

**Live behaviour:** totals and balances are computed **on the device** from the synced data so the screen updates instantly (also offline). Server-side summary documents exist only for cheap loading and for sending alerts. Never make a visible number wait on a Cloud Function.

**Cost discipline:** stay inside Firebase free quotas where possible. Do not listen to the audit log or old settlements unless that screen is open. Compress receipts (~300 KB). See `docs/firebase-and-costing.md`.

**Product guardrails:**
- Google sign-in with Drive permission is mandatory. No other login.
- Location is captured automatically and cannot be edited or skipped by the user, but a missing location never blocks saving an expense.
- The budget is only an estimate. It never blocks, limits, or filters anything.
- English only. Light **and** dark themes are both required.
- Follow `docs/brand.md` for colours, type, voice, and `docs/ui-screens.md` for screens.

## Deployment rules (apply when we get there)

- Firebase project is on **Blaze with a budget alert ($1–$5)**. Use separate dev and production Firebase projects.
- Distribute a signed release APK (built with `gradlew assembleRelease`, R8 on) as a **GitHub release**; the app updates itself from GitHub releases. No Play Store, no EAS.
- Google OAuth stays in Testing mode (up to 100 test users added by email). Drive scope is `drive.file` only.
- Cloud Functions deploy only after rules tests pass.
- Never commit secrets: `google-services.json`, `local.properties`, keystores, service-account keys, or API keys. The release key lives outside the repo and must be backed up.

## Repo layout (planned)

```
CLAUDE.md          this file
docs/              specification (source of truth)
settings.gradle.kts, build.gradle.kts, gradle/   Android project root (Phase 0)
app/               Android app module, Kotlin (Phase 0)
functions/         Cloud Functions, TypeScript (Phase 4)
firebase/          rules, indexes, emulator tests (Phase 0 config, Phase 4 rules)
testdata/money/    shared money test cases for Kotlin and TypeScript (Phase 1)
```
