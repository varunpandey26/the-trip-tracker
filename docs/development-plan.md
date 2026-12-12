# Development Plan (end to end)

How we build The Trip Tracker, from an empty app to a release the owner's friends can use on a real trip. Read this together with `CLAUDE.md`. The specification lives in the other docs; this file says **in what order we build it and when each part is done**.

**Status:** plan approved by the owner (Oct 2026). Development started in Oct 2026 on React Native / Expo; in **Dec 2026 the stack changed to native Kotlin** (see `tech-stack.md` and `decisions-log.md`, Phase 15), so **Phase 0 restarts** as a Kotlin scaffold. Phases 1–9 keep their order and scope; only the tools changed.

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
- Never commit secrets: `google-services.json`, `GoogleService-Info.plist`, service-account keys, `.env` files, API keys, `local.properties`, keystores (`*.jks`, `*.keystore`). Keep secrets in `local.properties` (not committed) and the release key outside the repo, backed up.
- Commit messages follow the harness attribution rules.

### Definition of done (applies to every phase)
1. Feature works on the owner's Android phone in **both light and dark** themes.
2. Tests for the phase pass; no existing tests broke.
3. The app builds with no errors, `gradlew test` and `gradlew lint` pass; Functions and rules code compiles with `tsc` (strict) when touched.
4. No visible number waits on a server (totals computed on-device).
5. Docs updated if behaviour or decisions changed.
6. Read cost checked for any new Firestore listener (see `firebase-and-costing.md`).

### Repo layout (planned, created in Phase 0)
```
CLAUDE.md
docs/
settings.gradle.kts, build.gradle.kts, gradle/, gradlew   Android project root
app/                 Android app module (Kotlin, Jetpack Compose)
functions/           Cloud Functions (TypeScript, own package.json)
firebase/            firestore.rules, indexes, storage.rules, emulator tests
testdata/money/      shared money test cases (JSON) used by Kotlin AND TypeScript tests
```
The money engine lives in Kotlin (`app/.../domain/money`) and is ported to TypeScript inside `functions/` for the server checks. Both must pass the same cases in `testdata/money/`, so client and server always compute identical numbers.

## Open items that must be settled before each phase
(See `open-items.md` for the full text and recommendations.)

| Before phase | Open item(s) to resolve first |
|---|---|
| 0 | App icon artwork direction (can be placeholder). Icon set is decided (Tabler as vector drawables) |
| 1 | Exact rounding algorithm (item 11); tie-break rule for who-pays-whom (item 12) |
| 2 | ~~Trip code format and design (items 9, 10); nickname editing (item 6)~~ all decided |
| 4 | ~~Joining during the closing state (item 1); how a removed member who is owed money confirms receipt (item 2)~~ resolved Dec 2026 |
| 6 | Force-settle confirmation prompt (item 4); warn/notify on edits after a confirmed settlement (item 5) |
| 8 | Early deletion when everyone has backed up (item 3); Drive quota behaviour (item 13); receipts in Drive (item 14); OAuth Testing-mode token behaviour (item 15); PDF map decision (item 8) |
| 7 | Widget contents (item 27) |
| 9 | Privacy policy (item 23); final app icon (item 19); public repo for release APKs (item 26) |

---

## Phase 0 — Foundations
**Goal:** a running, themed, empty app and a working local backend environment.

**Docs:** `tech-stack.md`, `brand.md`, `firebase-and-costing.md`.

**Tasks**
1. **Setup guided step by step by Claude, done by the owner** (the owner asked for step-by-step instructions):
   - Create the Firebase **dev** project, then a separate **production** project later (before Phase 9).
   - Enable the **Blaze** plan and set a **budget alert ($1–$5)**.
   - Create the Firestore database, Storage bucket (choose a free-quota region: `us-central1`, `us-west1`, or `us-east1`), enable Authentication with Google, enable Cloud Functions and Cloud Messaging.
   - Add the Android app (`com.thetriptracker.app`, debug key SHA-1) to the Firebase dev project and download `google-services.json` (kept out of git).
   - Google Cloud: OAuth consent screen in **Testing** mode with the owner and friends added as test users; enable the Drive API; Android OAuth client (package name + SHA-1) and the **Web** OAuth client whose ID Credential Manager needs (stored in `local.properties`); Google Maps API key for Android (verify pricing/free tier at that time).
   - Install tooling on the Windows machine: Android Studio (JDK, emulator, `adb`), Git, Node LTS, Firebase CLI.
2. ~~Remove the old Expo code~~ (`app/` Expo project, `shared/money` TypeScript shell, npm workspace files). Done Dec 2026.
3. Scaffold the Android project as in `tech-stack.md`: Gradle Kotlin DSL, version catalog, `:app` module, Hilt Application, `MainActivity`, `.gitignore` for all secret files, `local.properties` keys read into `BuildConfig`, document how config files are supplied.
4. `JsonFileStore` + `FileFormats.kt` with round-trip and schema tests; `device.json` for the theme choice.
5. **Theme system:** light and dark colour tokens exactly as in `brand.md` (colours, category chips, money colours, radii, spacing) in `Color.kt`/`Theme.kt`, Plus Jakarta Sans and Inter in `res/font` with tabular figures for money, System/Light/Dark switching, shared composables (card, pill, orange CTA with navy label, input, bottom sheet, banner), Tabler-style icons as Compose `ImageVector`s.
6. Navigation shell with the bottom bar and the raised orange Add button (screens can be placeholders).
7. Firebase emulator suite configured (Auth, Firestore, Functions, Storage) in `firebase/`.

**Done when:** a debug build installs on the owner's phone over `adb`, shows the themed shell in light and dark, `gradlew test` passes, and the emulators start locally. Nothing is built in Firebase beyond the empty projects.

---

## Phase 1 — Money engine
**Goal:** the single source of truth for every amount, fully tested before any screen uses it.

**Docs:** `money-math.md`, `expenses-and-splits.md`, `settlements.md`, `budget-and-alerts.md`, `trip-lifecycle.md` (removal rules).

**Scope (`app/.../domain/money`, pure Kotlin, no Android imports, no dependencies):**
- Integer minor-unit helpers and per-currency decimals; formatting for display only.
- Equal split with the deterministic remainder rule (final algorithm from the open item).
- Fair share, paid, net balance (confirmed settlements only), selective splits, late-joiner exclusion.
- Greedy who-pays-whom with deterministic tie-breaks.
- Removal redistribution (per-expense participant groups; owed-money case).
- Budget share, per-person percentage, alert threshold evaluation (80%/100%, once per threshold, re-arm on change, reset-to-current-spend).
- Soft-delete handling and edit recomputation.

**Tests first** (all listed in `money-math.md` §10), plus property-style tests: shares always sum to the amount; net balances always sum to zero; same inputs give the same output regardless of input order; settlement lines zero all balances with at most (members − 1) lines. The fixed-example cases are written as JSON in `testdata/money/` so the TypeScript port in Phase 4 can run the same cases. Tests are JUnit 4 on the JVM.

**Done when:** all tests pass (`gradlew test`) and the module has no Android imports or runtime dependencies.

---

## Phase 2 — Auth, trips, members
**Goal:** two phones can create and join the same trip.

**Docs:** `trip-lifecycle.md`, `drive-backup-and-restore.md` (permission part), `data-model.md`, `ui-screens.md`.

**Scope**
- Google sign-in (Credential Manager → Firebase Auth) with the mandatory Drive (`drive.file`) permission through Google's authorization API; block screen if denied or later revoked; nickname (one for all trips, Settings → Profile).
- Firestore structure for users, trips, members, trip codes; trip code generation and lookup with the decided design and rate limiting; Settings → Profile with the nickname.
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
- Live dashboard: total, budget bar, by-category, per-person paid vs share percentages (neutral colour above 100%), latest expenses, all **computed on the device** from `domain/money`; charts drawn with Compose `Canvas`.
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
- TypeScript port of the money checks the server needs (close check, budget alerts) inside `functions/`, passing every case in `testdata/money/`.
- Cloud Functions (TypeScript): ~~join validation~~ (done early in Phase 2 with createTrip, setNickname and setJoining), re-approve a removed member, remove member (with the two options and redistribution recording), transfer admin, end trip, close trip, force-settle, budget edit/reset, summary document maintenance, closed-section notes.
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

## Phase 7 — Map, receipts, notifications, widget
**Goal:** the remaining live features.

**Docs:** `location.md`, `notifications.md`, `expenses-and-splits.md`, `ui-screens.md` (widget).

**Scope**
- Map view with category-coloured pins, selected-pin card, dark map style; location-off banner naming the member and the reminder to that member.
- Receipts: attach in the dialog, view from an expense, compression, storage rules.
- **FCM notifications** (Cloud Functions): new expense (only people in the split), edits/deletes affecting you, settlement requests and results, force-settle, joins, removals, admin transfer, trip ended, trip closed; budget alerts (group to all, personal to that person, once per threshold, re-arm on change); device tokens per user; deduplication.
- **Home-screen widget** (Jetpack Glance) for the active trip, fed from `widget.json`; its Add button opens the add-expense dialog.

**Done when:** every notification in `notifications.md` arrives on a real phone to the right people only, map pins and receipts work, and the widget shows the same numbers as the dashboard in light and dark.

---

## Phase 8 — Drive backup, restore, PDF, lock and deletion
**Goal:** the permanent record outlives Firebase.

**Docs:** `drive-backup-and-restore.md`, `trip-lifecycle.md`, `ui-screens.md`.

**Scope**
- Continuous debounced backup (WorkManager) of `trip.json` (with schema version) and `receipts/` into each member's Drive folder; "last backed up" status per trip; stale warnings; per-member backup completion recorded.
- Backup reminders at closing start, closed, day 3, day 6.
- **7-day lock** from closed; scheduled Cloud Function deletes the trip room (Firestore + Storage); open-item decision on early deletion applied.
- Restore: old trips open read-only in the same dashboard from the JSON; reconnect to the live trip if it still exists; removed-member snapshot stored locally and restorable. Closed, restored and snapshot trips are kept on the phone as `trips/<tripId>.json` (same format as Drive `trip.json`).
- Closed-trip view with the notes section and **PDF export** with `PdfDocument` (page 1 summary + expense list; always light).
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
- Release signing key (outside the repo, backed up) and its SHA-1 added to the OAuth and Firebase setup; R8-shrunk release APK tested on the phone.
- **Self-update** from GitHub releases (check, download, signature check, `PackageInstaller`); first GitHub release with the APK for friends; add friends as OAuth test users.
- Dry run with the owner's friends on a real trip; collect and fix issues.

**Done when:** the owner and friends complete a real trip end to end: create, join, log, settle, close, back up, restore, export PDF.

---

## Progress
Update this list as phases complete.

- [x] Phase 0 — Foundations (restarted for Kotlin, Dec 2026; **done Dec 2026**). Docs updated for the Kotlin stack; the earlier Expo shell (Oct 2026) removed; `.gitignore` and `.gitattributes` set for Android and Firebase; Kotlin scaffold (tasks 3–6): Gradle project with thenummus's versions, Hilt, `JsonFileStore` + `device.json` with tests, light/dark theme from `brand.md` (Plus Jakarta Sans and Inter bundled; light-only tokens approved and added to brand.md), shared composables, placeholder screens, bottom bar with the raised Add button, Settings → Appearance (System / Light / Dark, saved), placeholder app icon from the logo. Builds, unit tests and lint pass. Debug build installed on the owner's phone (Motorola Edge 70 Fusion, Android 17) over `adb`; light and dark, Settings → Appearance and the Add sheet checked. Owner's Firebase/Google Cloud dev setup done (see `firebase-and-costing.md`, "What exists"); Firebase CLI 15.39 installed; `firebase.json`/`.firebaserc` and locked rules committed; Auth, Firestore and Storage emulators start locally (Functions emulator joins in Phase 4 with the `functions/` code).
- [x] Phase 1 — Money engine (**done Dec 2026**). Pure Kotlin in `domain/money`: `EqualSplit` (FNV-1a rounding), `Balances` (paid, fair share, confirmed settlements, net; removal redistribution), `SettlementPlan` (greedy who-pays-whom, settle-outside lines, close check), `ExpenseValidation` (late joiners, removed members), `BudgetMath` (share, percentages, due alerts, reset to current spend), `MinorUnits` (parse/format, per-currency decimals). Shared JSON cases in `testdata/money/` (hash, splits, 14 trip scenarios, validation, settle-outside, budget and alerts) plus property tests over 500 random trips; 34 unit tests pass, lint clean, no Android imports. Removing the only person on an expense keeps the share on them (open item 30, decided).
- [x] Phase 2 — Auth, trips, members (**done Dec 2026**). Two-phone test passed: the owner's Motorola created "Shimla", a Realme (Android 14) on a second account joined with the code, and both showed the same two members live; dark and light checked. Sign-in with the Drive gate, trip list, create, join by code, members with the joining switch, Settings → Profile nickname. Callable functions brought forward from Phase 4 (owner decision) with read-only rules; 15 emulator tests and 7 function unit tests pass; deployed to dev. Checked on the owner's phone in light and dark.
- [x] Phase 3 — Expenses and live dashboard (**done Dec 2026**). Add/edit/soft-delete written by the phone (works offline) with rules and emulator tests; custom categories through `addCategory`; expense audit entries from the `onExpenseWritten` trigger; automatic location with the town name; dashboard (total, budget bar, latest, who paid, by-category ring) computed on the phone; Activity screen with filters. Two-phone test passed: identical live totals, edit and delete in Activity, light and dark checked. Receipts, offline banner and pending counts stay in their later phases.
- [x] Phase 4 — Security rules and Cloud Functions core (**done Dec 2026**). Full Firestore and Storage rules (own expenses only, active-only expense writes, late joiners via `joinSeq`, removed members locked out, settlement taps by role, closed trips read-only, server-only audit log, notes and summary). Money engine ported to TypeScript (`functions/src/money.ts`), passing every case in `testdata/money`. Functions: remove (three modes), re-approve (back as before), transfer admin, end, close (server close check, 7-day lock date), `settleLine` (force-settle or for a removed member), budget change/reset (re-arms alerts); triggers keep the audit log and `summary/current` with fired budget alerts. 43 emulator tests pass, including bypass attempts. The phone's display of refused entries is Phase 5; pushes for alerts come with notifications.
- [ ] Phase 5 — Offline and sync (**built Dec 2026; waiting for the airplane-mode test on the phones**). Offline banner and "N changes waiting" count, synced checks on rows; online-only actions refused at once offline; refused entries kept on the phone (`outbox/<tripId>.json`) and shown as banners until dismissed; End trip on the Members screen with the sync gate (each phone reports `sync` on its member document); receipt photo on new expenses, shrunk to ~300 KB and uploaded by WorkManager with retries and a "Receipt uploading" label. 51 emulator tests pass.
- [ ] Phase 6 — Settlements and budget
- [ ] Phase 7 — Map, receipts, notifications, widget
- [ ] Phase 8 — Drive backup, restore, PDF, lock and deletion
- [ ] Phase 9 — Hardening and release

Commits since last push: track informally; push after 10 to 15.
