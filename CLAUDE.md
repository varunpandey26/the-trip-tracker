# CLAUDE.md — The Trip Tracker

Mobile app (iOS + Android) for groups on a trip to share expenses live. One person creates a trip and gets a 6-character code, the others join with it, everyone sees the same live dashboard, anyone logs expenses, and the app works out who owes whom.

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

- Phase: **Phase 0 (Foundations) in progress.** Specification, screen designs, and the development plan are done and approved. The owner asked development to start.
- Repo state: docs, npm workspaces, `shared/money` shell, and a themed Expo app shell exist. No Firebase / Google Cloud project exists yet. **Guide the owner step by step, one step at a time**, through the Firebase, Google Cloud, and EAS setup; the owner performs the steps.
- Do not start a later phase before the current one's "Done when" checks pass.
- The build order, scope, tests, and "done when" checks for every phase are in `docs/development-plan.md`. Follow it phase by phase and tick the Progress list there.

## Working agreements with the owner

- Ask questions in groups, with your recommendation first, so the owner can answer "agree" or correct. Do not ask for things already in the docs.
- Never guess on items listed in `docs/open-items.md`. Ask.
- When a decision changes, update the relevant doc **and** append to `docs/decisions-log.md` (mark what it supersedes).
- **Git workflow (decided):** only the `main` branch, no feature branches or PRs. Commit small and often once development has started. **Push to GitHub in a batch after every 10 to 15 commits** (a "mega push"), and at the end of a phase if fewer are pending. Until the owner asks for development to start, commit/push only when asked. Commit messages follow the attribution rules supplied by the harness.
- No time estimates; just continue phase by phase.
- Keep explanations plain and short. The owner is comfortable with React Native / JavaScript, not Dart.
- Only an Android device is available for testing. iOS is built to be supported but is unverified until an iPhone is available.

## Development rules (coding has started: Phase 0 in progress)

**Expo changes every SDK.** This project is on **Expo SDK 58** (see `app/package.json`). Before writing code that touches an Expo, EAS, or React Native API, read the matching versioned docs (`https://docs.expo.dev/versions/v58.0.0/`, index at `https://docs.expo.dev/llms.txt`) as `app/AGENTS.md` instructs. Install Expo-compatible packages with `npx expo install`, never plain `npm install`, unless the package is not Expo-managed. Verify with `npx tsc --noEmit`, `npx expo lint`, and `npx expo-doctor` from `app/`.

**Stack (fixed):** React Native with Expo (development builds, not Expo Go), TypeScript in strict mode, Firebase on the Blaze plan (Auth, Firestore, Storage, Cloud Functions, FCM). Details in `docs/tech-stack.md`.

**Money (non-negotiable):**
- All amounts are stored and computed as **integers in minor units** (paise/cents). Never use floating point for money.
- Rounding of uneven splits must be deterministic so every phone computes identical results (`docs/money-math.md`).
- The money math lives in one pure, dependency-free module with unit tests written **before** the UI that uses it.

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
- Android first: distribute as an APK / internal testing build via EAS Build. No Play Store review needed (personal/friends use).
- Google OAuth stays in Testing mode (up to 100 test users added by email). Drive scope is `drive.file` only.
- Cloud Functions deploy only after rules tests pass.
- Never commit secrets, `google-services.json`, service-account keys, or API keys. Use environment config / EAS secrets.
- iOS build (Apple Developer account, $99/year) is deferred until an iPhone tester exists.

## Repo layout (planned)

```
CLAUDE.md          this file
docs/              specification (source of truth)
app/               Expo app (created, Phase 0)
shared/money/      pure money engine (shell created, built in Phase 1)
functions/         Cloud Functions     (not created yet, Phase 4)
firebase/          rules, indexes, emulator tests (not created yet, Phase 4)
```
