# Development Plan (end to end)

How we build The Trip Tracker, from an empty app to a release the owner's friends can use on a real trip. Read this together with `CLAUDE.md`. The specification lives in the other docs; this file says **in what order we build it and when each part is done**.

**Status:** plan approved by the owner (Oct 2026). **Coding has not started.** The owner will say when to begin Phase 0.

## Ground rules

### Working style
- No time estimates. We just continue phase by phase.
- Phases run **in order**. A phase is finished only when its "Done when" checks pass on the owner's Android phone (or the emulator, for rules and functions tests).
- **Tests come first for logic that handles money or permissions** (Phases 1 and 4). The UI for those never ships before its tests pass.
- Before starting a phase: re-read the docs it lists, and resolve the **open items** assigned to it (table below). Ask the owner; never guess.
- After finishing a phase: update the docs that changed, append to `decisions-log.md`, and tick the phase in the **Progress** section at the bottom of this file.

### Git workflow (decided)
- **Only the `main` branch.** No feature branches or pull requests.
- Commit small and often, with clear messages.
- **Push to GitHub in a batch after every 10 to 15 commits** (a "mega push"), not after every commit. Also push at the end of a phase if fewer than 10 commits are pending.
- Never commit secrets: `google-services.json`, `GoogleService-Info.plist`, service-account keys, `.env` files, API keys, keystores. Use `.gitignore` and EAS secrets.
- Commit messages follow the harness attribution rules.

### Definition of done (applies to every phase)
1. Feature works on the owner's Android phone in **both light and dark** themes.
2. Tests for the phase pass; no existing tests broke.
3. TypeScript compiles with no errors (strict mode); lint is clean.
4. No visible number waits on a server (totals computed on-device).
5. Docs updated if behaviour or decisions changed.
6. Read cost checked for any new Firestore listener (see `firebase-and-costing.md`).

### Repo layout (planned, created in Phase 0)
```
CLAUDE.md
docs/
app/                 Expo app (TypeScript strict, Expo Router)
functions/           Cloud Functions (TypeScript)
firebase/            firestore.rules, indexes, storage.rules, emulator tests
shared/money/        pure money engine used by app AND functions (no dependencies)
```
`shared/money` is consumed by both `app/` and `functions/` so client and server always compute identical numbers. (Workspace setup is decided in Phase 0.)

## Open items that must be settled before each phase
(See `open-items.md` for the full text and recommendations.)

| Before phase | Open item(s) to resolve first |
|---|---|
| 0 | Production icon set choice; app icon artwork direction (can be placeholder) |
| 1 | Exact rounding algorithm (item 11); tie-break rule for who-pays-whom (item 12) |
| 2 | Trip code display format `xx-xx-xx` vs other, and code design: alphabet, collisions, brute-force limits, expiry (items 9, 10); nickname editing (item 6) |
| 4 | Joining during the closing state (item 1); how a removed member who is owed money confirms receipt (item 2) |
| 6 | Force-settle confirmation prompt (item 4); warn/notify on edits after a confirmed settlement (item 5) |
| 8 | Early deletion when everyone has backed up (item 3); Drive quota behaviour (item 13); receipts in Drive (item 14); OAuth Testing-mode token behaviour (item 15); PDF map decision (item 8) |
| 9 | Privacy policy (item 23); final app icon (item 19) |

---

## Phase 0 — Foundations
**Goal:** a running, themed, empty app and a working local backend environment.

**Docs:** `tech-stack.md`, `brand.md`, `firebase-and-costing.md`.

**Tasks**
1. **Setup guided step by step by Claude, done by the owner** (the owner asked for step-by-step instructions):
   - Create the Firebase **dev** project, then a separate **production** project later (before Phase 9).
   - Enable the **Blaze** plan and set a **budget alert ($1–$5)**.
   - Create the Firestore database, Storage bucket (choose a free-quota region: `us-central1`, `us-west1`, or `us-east1`), enable Authentication with Google, enable Cloud Functions and Cloud Messaging.
   - Google Cloud: OAuth consent screen in **Testing** mode with the owner and friends added as test users; enable the Drive API; configure the Android OAuth client (needs the app's package name and the SHA-1 of the signing key); Google Maps API key for Android (verify pricing/free tier at that time).
   - Install tooling on the Windows machine: Node LTS, Git, Android Studio (emulator and `adb`), Firebase CLI, EAS CLI; create an Expo account.
2. Initialise the repo layout above; TypeScript strict; ESLint and Prettier; test runner (Jest) for `shared/money` and the app; Firebase emulator suite configured (Auth, Firestore, Functions, Storage).
3. Create the Expo app with **development builds** and EAS Build; install `@react-native-firebase`, Google Sign-In, maps, location and the other libraries from `tech-stack.md`.
4. **Theme system:** light and dark token sets exactly as in `brand.md` (colours, category chips, money colours, radii, spacing), Plus Jakarta Sans and Inter fonts, tabular figures for money, System/Light/Dark switching, shared UI primitives (card, pill, orange CTA with navy label, input, bottom sheet, banner).
5. Navigation shell with the bottom bar and the raised orange Add button (screens can be placeholders).
6. `.gitignore` for all secret files; document how config files are supplied.

**Done when:** a development build installs on the owner's phone, shows the themed shell in light and dark, and the emulators start locally. Nothing is built in Firebase beyond the empty projects.

---

## Phase 1 — Money engine
**Goal:** the single source of truth for every amount, fully tested before any screen uses it.

**Docs:** `money-math.md`, `expenses-and-splits.md`, `settlements.md`, `budget-and-alerts.md`, `trip-lifecycle.md` (removal rules).

**Scope (`shared/money`, pure functions, no dependencies):**
- Integer minor-unit helpers and per-currency decimals; formatting for display only.
- Equal split with the deterministic remainder rule (final algorithm from the open item).
- Fair share, paid, net balance (confirmed settlements only), selective splits, late-joiner exclusion.
- Greedy who-pays-whom with deterministic tie-breaks.
- Removal redistribution (per-expense participant groups; owed-money case).
- Budget share, per-person percentage, alert threshold evaluation (80%/100%, once per threshold, re-arm on change, reset-to-current-spend).
- Soft-delete handling and edit recomputation.

**Tests first** (all listed in `money-math.md` §10), plus property-style tests: shares always sum to the amount; net balances always sum to zero; same inputs give the same output regardless of input order; settlement lines zero all balances with at most (members − 1) lines.

**Done when:** all tests pass and the module has no runtime dependencies.

---

## Phase 2 — Auth, trips, members
**Goal:** two phones can create and join the same trip.

**Docs:** `trip-lifecycle.md`, `drive-backup-and-restore.md` (permission part), `data-model.md`, `ui-screens.md`.

**Scope**
- Google sign-in with the mandatory Drive (`drive.file`) permission; block screen if denied or later revoked; per-trip nickname.
- Firestore structure for users, trips, members, trip codes; trip code generation and lookup with the decided design and rate limiting.
- Screens: trip list (Active / Closing / Closed-restored sections), create trip (name + budget; region currency read-only), join by code, members screen (roles, join date, placeholders for backup/location flags).
- Late-join metadata (`joinedAt`) and blocked-rejoin for removed members (the enforcement itself arrives in Phase 4).
- Minimal temporary rules good enough for development.

**Done when:** phone A creates a trip, phone B joins with the code, and both see the same member list in light and dark.

---

## Phase 3 — Expenses and the live dashboard
**Goal:** log expenses and see the same live numbers on every phone.

**Docs:** `expenses-and-splits.md`, `location.md`, `money-math.md`, `ui-screens.md`.

**Scope**
- Add-expense dialog: amount, category chips (defaults + custom with unused colours/icons), note, paid-by fixed to self, split-among chips with live per-person amount, automatic timestamp, **automatic location** (last known under 2 minutes, otherwise save with a "location not captured" note, never block, same for denied permission).
- Edit and soft-delete own expenses; every action written to the audit log with old and new values.
- Live dashboard: total, budget bar, by-category, per-person paid vs share percentages (neutral colour above 100%), latest expenses, all **computed on the device** from `shared/money`.
- Activity screen (reads the audit log only when open).
- Late joiners excluded from older expenses in the UI.

**Done when:** phone A adds an expense and phone B's dashboard updates instantly with identical totals; edits and deletes show in the activity log with old/new values.

---

## Phase 4 — Security rules and Cloud Functions core
**Goal:** the server enforces every rule, not just the UI.

**Docs:** `data-model.md`, `trip-lifecycle.md`, `settlements.md`.

**Scope**
- Firestore and Storage **security rules**: own-expense writes only; expense writes allowed only while the trip is **active** and the writer is a current member; late joiners not in older expenses; settlement transitions limited by role; closed trips read-only; removed members lose live access; append-only audit log.
- **Rules tests in the emulator for every rule.**
- Cloud Functions: join validation (blocked rejoin until re-approved), remove member (with the two options and redistribution recording), transfer admin, end trip, close trip, force-settle, budget edit/reset, summary document maintenance, closed-section notes.
- Rejected-late-entry behaviour when the trip has ended or the member was removed.

**Done when:** all rules and functions tests pass; trying to bypass the UI (e.g., writing to another member's expense, or adding after closing) fails on the server.

---

## Phase 5 — Offline and sync
**Goal:** the app is fully usable without signal and tells the user what is happening.

**Docs:** `offline-and-sync.md`.

**Scope**
- Firestore offline persistence; offline banner; pending counts and "Waiting to sync" / "Synced" markers.
- Queued offline actions: own expense add/edit/delete and settlement taps. Online-only actions show a clear message offline.
- Device time and server time on every expense; server time orders the log.
- Rejected entries (trip ended or removed) show a message and stay visible as rejected.
- **End-trip sync gate** dialog: per-member sync status, wait / end anyway (manual, admin).
- Receipt photo capture with compression and background upload with retries and a "receipt uploading" label (full receipt features finish in Phase 7).

**Done when:** an airplane-mode test passes: add and edit offline, reconnect, everything syncs with correct ordering; ending a trip with an unsynced member shows the gate.

---

## Phase 6 — Settlements and budget
**Goal:** a trip can be fully settled and closed.

**Docs:** `settlements.md`, `budget-and-alerts.md`, `trip-lifecycle.md`.

**Scope**
- Balances screen: net balance card, who-pays-whom lines, pending claims visible to all.
- **I've paid → Received / Not received** flow with Rejected + Retry; confirmed-only effect on balances; offline queueing for the taps.
- **Force-settle** (admin) with the confirmation prompt and the note in the closed section.
- Removal prompt (two options) and admin-transfer dialog with the 3-second faded OK.
- Closing state behaviour: only settlements allowed; admin closes manually when all lines are confirmed (every net balance zero).
- Budget: live per-person share, percentages, edit budget and reset-to-current-spend (admin), alert evaluation hooks.

**Done when:** a test trip with selective splits, a removed member, a rejected claim, and a force-settle reaches zero balances and the admin closes it.

---

## Phase 7 — Map, receipts, notifications
**Goal:** the remaining live features.

**Docs:** `location.md`, `notifications.md`, `expenses-and-splits.md`.

**Scope**
- Map view with category-coloured pins, selected-pin card, dark map style; location-off banner naming the member and the reminder to that member.
- Receipts: attach in the dialog, view from an expense, compression, storage rules.
- **FCM notifications** (Cloud Functions): new expense (only people in the split), edits/deletes affecting you, settlement requests and results, force-settle, joins, removals, admin transfer, trip ended, trip closed; budget alerts (group to all, personal to that person, once per threshold, re-arm on change); device tokens per user; deduplication.

**Done when:** every notification in `notifications.md` arrives on a real phone to the right people only, and map pins and receipts work.

---

## Phase 8 — Drive backup, restore, PDF, lock and deletion
**Goal:** the permanent record outlives Firebase.

**Docs:** `drive-backup-and-restore.md`, `trip-lifecycle.md`, `ui-screens.md`.

**Scope**
- Continuous debounced backup of `trip.json` (with schema version) and `receipts/` into each member's Drive folder; "last backed up" status per trip; stale warnings; per-member backup completion recorded.
- Backup reminders at closing start, closed, day 3, day 6.
- **7-day lock** from closed; scheduled Cloud Function deletes the trip room (Firestore + Storage); open-item decision on early deletion applied.
- Restore: old trips open read-only in the same dashboard from the JSON; reconnect to the live trip if it still exists; removed-member snapshot stored locally and restorable.
- Closed-trip view with the notes section and **PDF export** (page 1 summary + expense list; always light).
- Drive access revoked later → block screen until re-granted.

**Done when:** a closed trip is backed up, the cloud copy is deleted after the lock, and the trip restores read-only with the same dashboard; the PDF exports and shares.

---

## Phase 9 — Hardening and release
**Goal:** a real trip on a real app.

**Scope**
- Dark/light pass over every screen; empty and error states copy from `ui-screens.md`; accessibility check (contrast, touch targets, font scaling).
- Performance and **read-cost audit** (listeners, cache usage); Firebase usage review against the free quotas.
- Production Firebase project and config, production rules and functions deployment (only after all rules tests pass).
- Privacy policy (location, Drive access, receipts); final app icon and splash.
- Android **APK via EAS Build** for friends; add friends as OAuth test users.
- Dry run with the owner's friends on a real trip; collect and fix issues.
- iOS build only if an iPhone tester becomes available (Apple Developer account $99/year).

**Done when:** the owner and friends complete a real trip end to end: create, join, log, settle, close, back up, restore, export PDF.

---

## Progress
Update this list as phases complete.

- [ ] Phase 0 — Foundations (in progress). **Done so far:** repo layout, npm workspaces, `.gitignore` for secrets, Prettier, `shared/money` shell with Vitest, Expo SDK 58 app with theme tokens (light/dark), shared UI primitives, custom bottom bar with raised Add button, placeholder screens; typecheck, lint, `expo-doctor` and an Android bundle export all pass. **Still to do:** owner's Firebase/Google Cloud/EAS setup (step by step), Firebase CLI, emulator config, first development build installed on the owner's phone.
- [ ] Phase 1 — Money engine
- [ ] Phase 2 — Auth, trips, members
- [ ] Phase 3 — Expenses and live dashboard
- [ ] Phase 4 — Security rules and Cloud Functions core
- [ ] Phase 5 — Offline and sync
- [ ] Phase 6 — Settlements and budget
- [ ] Phase 7 — Map, receipts, notifications
- [ ] Phase 8 — Drive backup, restore, PDF, lock and deletion
- [ ] Phase 9 — Hardening and release

Commits since last push: track informally; push after 10 to 15.
