# Decisions Log

Chronological record of what was decided, in the order the discussion happened. **Superseded** items are kept so you can see why current rules look the way they do. The latest entry on a topic wins.

## Phase 1 — Idea
1. Mobile-only app (not desktop) for groups on a trip (e.g., 5 people by car).
2. Creator creates a trip and gets a 6-character alphanumeric code (`xx-xx-xx`); others join with it.
3. Same live dashboard for everyone: total spent, what it was spent on, who spent what on which thing and where, who owes whom; real-time updates.
4. Expenses: amount, category (hotel, fuel, food, recreation, etc.), automatic location; map view of who spent what and where.

## Phase 2 — Splits, accounts, lifecycle
5. Equal split by default; add-expense dialog lets you pick who shares it (e.g., only B, C, D), so A and E owe nothing for it.
6. A **"mark as settled"** button exists (later replaced by the I've-paid/Received flow, see 64–66).
7. Default login is **Google**; each trip is backed up to Drive as one JSON file updated in place.
8. People can **join mid-trip**; expenses are calculated accordingly.
9. Creator can **close the trip and remove members**.
10. Members can edit/delete their own entries; **logs are maintained for every add/delete/edit**.
11. When the trip ends, nobody can add/remove entries, and everyone must have settled.
12. Currency: originally "the person's Google account currency with real-time conversion" → **superseded by 18** (single trip currency).
13. **Offline support** with a visible offline mode UI and update on reconnect.
14. Location: automatic, **user has no control** (no change, no skip). Later softened, see 70.
15. Extras all **in**: receipt option in expense dialog; PDF export of trip summary; push notifications; budget limit alerts with a creator-set estimated budget; **no route tracking** (map pins only).
16. Platforms: **iOS and Android**.

## Phase 3 — Currency, Drive, removal
17. Firebase to be discussed later in tech; Drive is a **backup center**; the app operates on JSON files; JSON backed up to **each user's Drive**; **restorable**; old trips viewable in the same dashboard **read-only**.
18. **Currency = region of the trip creator; all members share it.** (Supersedes 12.)
19. **Removal prompt:** shows who owes whom; options **"Split between other members"** and **"Already settled, remove!"**.
20. Conflicts are essentially avoided: each member has their own node and cannot touch another's.
21. Location permission: requiring it was agreed (later superseded by 70).

## Phase 4 — Settlement and budget semantics
22. Settlement originally: A says paid ₹500 to B; B can accept or reject; accepted = settled. (Evolved in 64–66.)
23. Redistribution on removal follows each expense's original split group (3-person expense → those 3; shared-by-all → all remaining).
24. Removed members' expenses stay in history and log.
25. Budget alerts at 80% and 100% kept.
26. **Per-person budget = total ÷ members**; dashboard shows each person's paid vs share as a percentage (e.g., 200%, 200%, 100%, 0%, 0%).
27. Each member has their own Drive copy; a removed member keeps data up to removal.
28. Budget share recalculates live on member count changes.
29. Per-person alerts enabled.
30. **Budget is just an estimate**; it never limits, stops, or filters; amounts keep increasing.
31. Rejected settlement shows a Rejected status with Retry.
32. **Net balance** (Paid − Fair share, with fair share the sum of included portions) drives who owes whom; the budget percentage is a separate indicator.

## Phase 5 — Tech and costing
33. **React Native (Expo)**, TypeScript, **Firebase** (Auth, Firestore, Storage, Functions, FCM).
34. Audience: **personal/friends**; only an Android device for testing.
35. Costing reviewed; **Blaze plan chosen**.
36. Setup (Firebase/Google Cloud etc.) is deferred ("we will set up everything later").

## Phase 6 — Brand
37. App name **The Trip Tracker**. Brand identity (teal/navy/orange/sand, pin logo with split circle) and six core screens approved ("everything is fine for now").

## Phase 7 — Data model and lifecycle details
38. Display name = Google name with optional per-trip nickname. → **superseded by 127** (one nickname for all trips).
39. Removed member who tries to rejoin is **blocked until re-approved**.
40. **Members cannot leave on their own.**
41. **Admin transfer** allowed; no acceptance needed; confirmation pop-up with OK faded for **3 seconds**; previous admin loses creator/admin rights.
42. **Custom categories** allowed by any member; synced to all; used colours/icons not offered.
43. Members can only log expenses **they paid themselves**.
44. **Soft delete** with log retention; edits keep old and new values.
45. Trip states **active / closing / closed** defined (see `trip-lifecycle.md`).
46. **Firebase is temporary**: it only holds the live trip; after closed and a **7-day lock** the room is deleted; Drive holds the permanent record. Receipt photos must be copied to Drive.
47. Live totals computed **on-device** (instant); server summary only for loading/alerts.
48. **Closing:** admin ends trip (active → closing), no expense adds/edits/deletes and no removals; only settlements. Admin explicitly closes after all settled. Never automatic.
49. On closing/closed, every member is notified to sync Drive now; **7-day lock starts at closed** (not at closing).
50. **Drive access is mandatory**; denying it blocks the app. Revoking later blocks until re-granted.
51. A removed member's snapshot is stored in the app locally (until uninstall) and restorable if backed up to Drive; it contains **data up to removal only**.

## Phase 8 — Money math
52. Money stored as **integer minor units**.
53. Uneven-split remainder given by a **deterministic rule from the expense ID**.
54. Timestamps at entry, **no backdating**.
55. Late joiners aren't charged for earlier expenses; budget share counts from joining.
56. Removal when removed person is owed: same two options; their expenses stay; leftovers noted in the closed section.
57. **Pending settlements do not count in balances.**
58. Net = Paid − Fair share + settlements sent − settlements received.
59. **Greedy fewest-payments** algorithm.
60. Close requires every net balance exactly zero.
61. Budget percentage = paid ÷ (budget ÷ current members); settlements don't affect it.
62. Edits after settlements: settlements stay as records; balances recompute.
63. **No custom split amounts/percentages**; no "version 1 vs later" split: everything discussed ships in the first version.

## Phase 9 — Settlement flow (final)
64. Partial payments / amounts are **not tracked**. The app just shows "B owes A ₹X".
65. B pays outside the app, taps **"I've paid"** → A is notified → A taps **Received** (settled) or **Not received** (Rejected + Retry). (Supersedes any partial-payment or free-amount ideas.)
66. **Force-settle** by admin allowed; noted in the closed section.

## Phase 10 — Offline, notifications, Drive
67. Offline-capable actions: own expense add/edit/delete and settlement taps. Online-only: create/join trip, remove member, end/close trip, admin transfer, force-settle, budget admin actions.
68. Closing gate is **manual**: the admin sees who hasn't synced and chooses wait or end anyway; late syncs after the end are rejected by the server.
69. Receipt photos upload in the background with retries.
70. **Location never blocks an expense.** No fix → last known location if < 2 minutes old; otherwise save without GPS and a note "location not captured". Same if permission is denied (**supersedes 14 and 21**'s blocking). No waiting/holding.
71. **Location-off banner** visible to all members naming who has it off; that person gets a reminder.
72. Timestamps: device time and server time; server time decides order.
73. Notifications: new expense → only people in the split; others see it in the feed. Other events as listed in `notifications.md`; **no additional events**.
74. Budget alerts once per threshold, re-arm on edit; group to all, personal to that person.
75. **Budget editable by the creator/admin for the whole trip**; **"reset meter" = set budget equal to current total spent** (meter shows 100% then).
76. Backup reminders when closing starts, when closed, day 3, day 6.
77. Drive: folder per trip with `trip.json` and `receipts/`; backups continuous; JSON includes everything incl. deleted expenses and full audit log with a schema version; restore read-only or reconnect to the live trip; "last backed up" status.

## Phase 11 — Screens and finishing details
78. Trip list with Active / Closing / Closed-restored groups.
79. Create trip form: name and budget only (no end date or photo).
80. Members screen, Activity log, Closed-trip view, PDF, Settings as listed in `ui-screens.md`.
81. **Both light and dark themes** required. **English only.** Friendly empty/error copy.
82. PDF contents agreed; **no map image** assumed.
83. Documentation structure agreed: `CLAUDE.md` + `docs/` folder with categorised markdown files (this folder).

## Phase 12 — Dark palette
84. **Dark palette approved** (navy-based surfaces, sand text, Lagoon teal `#2BC3AF`, brightened money colours, dark-tint category chips). Saved in `brand.md`.
85. **Text/icons on orange CTAs are navy `#12263A` in both themes** (white failed contrast). Supersedes the white label in the first light mockups.
86. **Percentages above 100% use a neutral colour, not red**; red is only for "you owe". Supersedes the red percentages in the first dashboard mockup (resolves open item 7).
87. Missing screens are designed in light and dark side by side, in this order: (1) trip list + create trip, (2) members + removal/admin-transfer dialogs, (3) activity log + end-trip sync gate, (4) closed-trip view + PDF layout, (5) settings + banners + empty states.

88. Round-2 screens designed in light and dark (trip list, create trip, members, removal prompt, admin transfer, activity log, end-trip sync gate, budget edit/reset, closed-trip view, PDF page 1, settings, banners, empty/error states). Documented in `ui-screens.md`. Design choices made by Claude, pending owner review: **"Wait" is the orange primary on the sync gate and "End anyway" is a red outline**; the removal prompt label drops the "!"; theme setting is System / Light / Dark; the PDF is always light.

## Phase 13 — Development plan
89. **Phases 0–9 approved** in the proposed order (foundations, money engine, auth/trips/members, expenses and live dashboard, rules and Functions core, offline and sync, settlements and budget, map/receipts/notifications, Drive backup/restore/PDF/lock, hardening and release). Money engine and security rules are built and tested **before** the screens that depend on them. See `development-plan.md`.
90. **Setup:** Claude guides the owner **step by step** through Firebase and Google Cloud setup; the owner performs it.
91. **Git:** only `main`; **push to GitHub after every 10 to 15 commits** ("mega push"), not after every commit.
92. **No time estimates.**

## Phase 14 — Phase 0 implementation choices (Oct 2026)
93. Development started. Repo layout: root **npm workspaces** (`app`, `shared/*`). `functions/` and `firebase/` are added when Phase 4 needs them.
94. **Expo SDK 58** (React Native 0.88, React 19.3, TypeScript 6) from the default template, stripped to a themed shell. `app/AGENTS.md` (from the template) says Expo APIs changed and to read the versioned Expo docs before using them; follow it.
95. **Test runner:** Vitest for `shared/*` pure TypeScript packages (supersedes the Jest mention in the plan for the money engine). App tests will use `jest-expo` when app tests begin.
96. **Icons:** `@tabler/icons-react-native` (matches the mockups). Resolves open item 18.
97. **Android package / iOS bundle ID:** `com.thetriptracker.app`. URL scheme `thetriptracker`.
98. **Custom bottom bar** built with `expo-router/ui` (`Tabs`, `TabList`, `TabTrigger`) with the raised orange Add button; routes `/`, `/map`, `/add`, `/balances`, `/activity` are placeholders until their phases.
99. Theme tokens live in `app/src/theme/tokens.ts` (mirror of `brand.md`); theme preference is System / Light / Dark (not persisted yet).

## Phase 15 — Switch to native Kotlin (Dec 2026)
The owner built another app ("thenummus") in native Kotlin, found it smooth and about 4 MB, and asked to move this app to the same approach. iOS is no longer a constraint.

100. **Android only, native Kotlin + Jetpack Compose + Material 3** (`minSdk 26`, Hilt, Coroutines/Flow, WorkManager, kotlinx.serialization), following the thenummus blueprint. **Supersedes 16** (iOS and Android), **33** (React Native / Expo / TypeScript for the app), **94** (Expo SDK 58) and the iOS plans in `product-overview.md`. iOS would need a rewrite and is out of scope.
101. **Hybrid data:** Firestore (with its offline cache) for live trips; the thenummus **JSON-file store** for closed/restored trips, removed-member snapshots and per-phone data; **Google Drive** as the permanent copy. Firebase stays (the blueprint's "no Firebase" rule does not apply: live group sync and server-enforced rules need it).
102. **Drive scope stays `drive.file`** (visible folder per trip), not the blueprint's hidden `drive.appdata`.
103. **Cloud Functions stay in TypeScript.** The money math exists in Kotlin (app) and TypeScript (server checks); both must pass the **same shared test cases** in `testdata/money/`. **Supersedes 93's** shared TypeScript `shared/money` package and **95** (Vitest); app tests use JUnit 4.
104. **Extras:** home-screen **widget** (Jetpack Glance) **in**; **self-update from GitHub releases** **in**; **app lock out**; **Gemini receipt scanning out**.
105. **Same repo.** The Expo `app/`, `shared/money` and npm workspaces are replaced by the Kotlin project (removal is its own step, done when the owner confirms). Phase 0 restarts as a Kotlin scaffold; Phases 1–9 keep their order.
106. **Package name stays `com.thetriptracker.app`** (from 97; the iOS bundle ID and Expo URL scheme no longer apply).
107. **Distribution:** signed release APK built with Gradle and published as a GitHub release; no EAS. Supersedes the EAS Build plan.
108. **Library choices:** Credential Manager → Firebase Auth for sign-in; Google authorization API for Drive; Maps Compose; Fused Location Provider; system photo picker + `Bitmap` compression for receipts; `PdfDocument` for the PDF; Compose `Canvas` for charts; Tabler icons as Android vector drawables (**supersedes 96**); fonts bundled in `res/font`. Custom bottom bar in Compose (**supersedes 98**); theme tokens move to Kotlin `Color.kt` (**supersedes 99**'s file location).
109. Expected app size about **8 to 12 MB** (Firebase, Maps and Location add to the 4 MB baseline).

## Phase 16 — Kotlin scaffold choices (Dec 2026)
110. Library versions copied from thenummus (AGP 8.13, Kotlin 2.2.20, Compose BOM 2025.10, Hilt 2.57.2, Gradle 8.14.3) so both apps build with the same toolchain. `hiltViewModel` comes from `hilt-lifecycle-viewmodel-compose` (its new home).
111. **Icons are Tabler-style Compose `ImageVector`s** in `TripIcons.kt` (the thenummus approach, no icon files or library). Supersedes the "vector drawables" wording in 108.
112. Window theme uses the platform `Theme.Material` (no AppCompat dependency); Android 12+ launch screen shows the pin on teal.
113. Placeholder app icon drawn from the brand logo (sand pin, teal circle, orange half, navy dot) with a monochrome version for themed icons. Final artwork is still open item 19.
114. Theme choice (System / Light / Dark) is saved per phone in `device.json` and also applied to the system night mode on Android 12+, so the launch screen matches.

## Phase 17 — Firebase dev setup (Dec 2026)
115. Dev project **`the-trip-tracker-dev`**, Google Analytics **off**, **Blaze** with a **$5 budget alert**.
116. **Firestore in `asia-south1` (Mumbai)** for faster live updates in India (permanent). **Storage in `us-central1`** for the free 5 GB. Both start locked (deny all).
117. OAuth consent screen **External, Testing**, scope **`drive.file`** only; Drive API and Maps SDK for Android enabled; Maps key restricted to `com.thetriptracker.app` + debug SHA-1 and to the Maps SDK only.
118. Firebase CLI config (`.firebaserc`, `firebase.json`, `firebase/` rules and indexes) is committed; `google-services.json` and `local.properties` are not.

## Phase 18 — Before the money engine (Dec 2026)
119. **Rounding (open item 11):** participants in join order (then account ID); FNV-1a 32-bit hash of the expense ID, mod the participant count, picks where the extra units start; they go to consecutive participants, wrapping. See `money-math.md` §2.
120. **Tie-break (open item 12):** join order, then account ID, for both people who owe and people who are owed.
121. **Light-only tokens (open item 28)** approved: hairline `#E4DDCF`, card border `#EDE7DA`, muted `#7A8896`, track navy at 14%, text on teal `#06222A` in both themes. Added to `brand.md`.
122. **Inter (open item 29):** the official Inter v4.1 variable font (`rsms/inter`, OFL) is bundled; body text no longer falls back to the phone's font.
123. **Money engine details** (Phase 1, following the docs): removal "split between others" re-splits the whole expense among its remaining participants; "already settled" is recorded as force-settled settlement lines; a waiting "I've paid" claim blocks closing even at zero balances; the budget group percentage counts removed members' payments, the share and personal percentages count current members only; all percentages round down; due alerts list every reached threshold not yet fired.
124. **Removing the only person on an expense (open item 30):** the share stays on the removed member (it is not spread over the whole trip) and appears in who-pays-whom.
125. **Trip code shown as `XXX-XXX`** (open item 9). Supersedes the earlier `xx-xx-xx` format.
126. **Trip code design** (open item 10): alphabet `ABCDEFGHJKMNPQRSTUVWXYZ23456789`, case-insensitive; server picks a unique random code; at most 10 failed join attempts per hour per account; the code works while the trip is active; the admin can turn joining on/off (logged).
127. **Nickname** (open item 6): the main name is always the Google account name from sign-in. Each person has **one optional nickname for all trips**, edited any time in Settings → Profile; changes are logged in their trips. (Supersedes the per-trip nickname in 38.)

## Phase 19 — Phase 2 build (Dec 2026)
128. **Create, join, nickname and joining on/off run as callable Cloud Functions from Phase 2** (owner decision), brought forward from Phase 4. Region `asia-south1`. Phones only read Firestore; every write goes through Functions.
129. Emulator tests run against a `demo-` project (`firebase/tests`), so they never touch the real dev project.
130. Firebase BoM stays on 34.x while the project is on Kotlin 2.2 (BoM 35 libraries need Kotlin 2.4).
131. The two-phone test uses a **second phone** with a second Google account added as an OAuth test user.

## Phase 20 — Phase 3 build (Dec 2026)
132. **Custom categories** (owner agreed): 6 extra colours and 10 icons (`brand.md`), so at most 6 custom categories per trip. Any member adds one; no rename or delete. Added through a Cloud Function (needs a connection).
133. Phones write expenses straight to Firestore so adding, editing and deleting work offline; the security rules check the writer, the trip state and the fields (Phase 4 tightens them).
134. Expense audit entries come from a **server trigger** on the expense document (old and new values), not from the phone.
135. Location: the fix is taken when the add-expense sheet opens (last known if under 2 minutes, plus a fresh fix if it arrives in time). Saving never waits for it. The town name is looked up while the sheet is open and saved only if it is ready.
136. Receipts stay out of Phase 3 (they come with Phase 6/7 as planned).

## Phase 21 — Before Phase 4 (Dec 2026)
137. **No joining while closing** (open item 1): the trip code works only while the trip is active. Once the admin ends the trip, the server rejects joins.
138. **Removed member who is owed money** (open item 2): the removed member gets no access. The admin handles each line that pays them and chooses to **Settle** it on their behalf or leave it open; an open line still blocks closing. (Supersedes the recommendation of limited access for removed members.)
139. **Rejoining after re-approval** (owner decision): the member comes back **as before**. Same join date and place in the join order; their expenses and shares count again; lines settled when they were removed stay settled.

## Phase 22 — Phase 4 build (Dec 2026)
140. The trip document keeps `memberUids` (current members) and `joinOrder` (everyone who ever joined, in order), written only by functions, so the security rules can check membership without extra reads.
141. Every new expense stores `joinSeq` (how many people had joined when it was made). The rules allow only people within that count as participants, so a late joiner can never be added to an older expense, also on edit. Removed members may stay on old expenses but cannot be added.
142. Settlement taps ("I've paid", "Received", "Not received", "Retry") are written by the phone so they queue offline; the rules allow only the debtor to claim and only the person owed to decide, while the trip is active or closing. A rejected claim is retried on the same line.
143. Force-settle and settling a line for a removed member are one admin function (`settleLine`). It settles exactly the current who-pays-whom line and reuses a waiting claim for it if there is one.
144. Removing a member who is square needs no choice; their shares stay. "Split between others" is offered only to people who owe, "pay back through settlements" only to people who are owed, "settled outside" to both.
145. `summary/current` (total, paid per person, per category, count) is updated by the expense trigger from the difference each write makes, with a marker per event so a retry never counts twice. Budget alerts that become due are marked fired there; sending them as push notifications comes with the notifications phase.
146. Notes for the closed-trip section (removals, force-settled lines, lines settled for a removed member) are stored in `trips/{id}/notes`.
147. Receipt photos: `trips/{tripId}/receipts/{expenseId}/{file}`, readable by members, uploaded only by the payer while active, images only, at most 1 MB.

## Phase 23 — Phase 5 build (Dec 2026)
148. **Offline banner and counts:** a grey strip at the top of an open trip says "You're offline. Changes sync when you're back." and, when any of my changes are waiting, "N changes waiting to sync". Rows show "Waiting to sync" (clock) or a check with the time once synced.
149. **Online-only actions** (create, join, joining switch, nickname, new category, end trip and the other admin actions) are refused at once with "You're offline. This needs a connection…" instead of waiting for a timeout.
150. **Refused entries:** Firestore drops a refused write from the phone, so each phone keeps its own waiting changes in `outbox/<tripId>.json`. A change the server refused stays as an amber banner ("Couldn't add Lunch (₹500). The trip has already ended.") until the person taps Dismiss. A refused entry never counts in totals.
151. **Sync gate data:** each phone reports `sync {pending, at}` on its own member document when it is online (rules allow only that field, only for yourself, while active or closing). The gate lists every member with "Synced · 5 min ago", "2 entries waiting · 1 h ago" or "Hasn't reported yet". The server cannot see entries on a phone that is offline right now, so the time of the last report is shown for the admin to judge. "Wait for X" appears when someone reported waiting entries, with "End anyway" beside it.
152. **End trip** is a red-outline button at the bottom of the Members screen (admin, active trip only); it opens the sync gate sheet.
153. **Receipts (Phase 5 part):** "Take photo" / "Choose photo" when adding an expense (system photo picker, no storage permission). The photo is shrunk to about 300 KB (long edge 1600 → 1200 → 900 px, JPEG quality 85 → 45) and the expense records `receipt: "receipt.jpg"`. A WorkManager job uploads it when there is a connection, retrying with back-off up to 15 times; the payer sees "Receipt uploading" until it is done. Adding a receipt on edit and viewing receipts come in Phase 7.
154. **Receipt uploads after ending** (supersedes the "while active" part of 147): Storage accepts only the file the expense names, from the payer, while the trip is **active or closing**, so a photo still uploads after the admin ends the trip as long as its expense got in while active.

## Process rule from the owner
**Do not implement or create application code until the owner specifically asks.** Discussion and understanding come first. (The owner asked development to start in Oct 2026. Large steps, such as removing the Expo code, still wait for an explicit yes.)
