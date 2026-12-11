# Open Items

Things **not yet decided**. Do not invent answers; ask the owner. A recommendation is given for each.

## Product / rules
1. **Joining during the closing state.** Owner said no additions or removals in closing. Can new people still *join* a trip that is closing? *Recommendation:* no; joining only while active.
2. **Removed member who is owed money.** They are no longer in the live trip, so how do they confirm "Received"? *Recommendation:* removed members who are owed money can still confirm receipt for their pending lines (limited access), or the admin can force-settle.
3. **Early deletion.** If every member has already backed up, may the Firebase room be deleted before the 7 days end? *Recommendation:* yes, once all active members confirm backup, but still keep the room at least a short grace period; otherwise wait the full 7 days.
4. **Force-settle confirmation prompt.** Proposed to reuse the 3-second faded OK pattern. Confirm.
5. **Edit/delete after a settlement line was already confirmed.** Behaviour is defined (recompute), but check whether the UI should warn the editor and notify the affected people. *Recommendation:* warn and notify.
6. **Nickname editing.** Can a member change their nickname mid-trip? *Recommendation:* yes, shown in the log.
7. ~~Budget percentage colour above 100%~~ — **RESOLVED:** neutral colour; red only for "you owe" (see `brand.md`).
8. **Is a map image wanted in the PDF?** Assumed **no**.

## Trip code
9. **Display format.** Owner wrote `xx-xx-xx` (three pairs); mockups used `XXX-XXX`. Final format to confirm.
10. **Code design.** Alphabet (avoid O/0, I/1), collision handling, brute-force protection (rate limiting), and whether the code expires or can be turned off by the admin after everyone joins.

## Money math
11. **Exact rounding algorithm** (proposed: sort participants by join order, hash expense ID to a start index, give the remainder units to consecutive participants). Finalise and test when implementing.
12. **Tie-breaking** in the who-pays-whom algorithm (proposed: join order).

## Drive and storage
13. **Drive storage quota.** What if a member's Drive is full? *Recommendation:* show a clear warning and keep retrying; do not block trip use.
14. **Receipt photos in Drive.** Folder size and failure handling during backup. *Recommendation:* back up receipts as separate files, retry failures, show per-trip backup status including "receipts pending".
15. **OAuth Testing-mode behaviour.** Verify token/refresh behaviour with the Drive scope for background backups before relying on it.

## Design
16. ~~Dark theme palette~~ — **RESOLVED** (see `brand.md`). Dark versions of the missing screens are being designed together with their light versions.
17. ~~Undesigned screens~~ — **DESIGNED** in light and dark (see `ui-screens.md`, "Designed in round 2"). **Pending owner review/approval.** Not yet designed: the force-settle confirmation dialog, PDF page 2 (expense list), the per-trip pending-settlements card on the dashboard, and the by-category breakdown on the live dashboard.
18. ~~Production icon set~~ — **RESOLVED:** Tabler-style icons (as in the mockups), built as Compose `ImageVector`s in `TripIcons.kt`.
19. **Final app icon** artwork and adaptive-icon variants for Android.

## Technical / setup (deferred by the owner)
20. ~~Dev Firebase / Google Cloud setup~~ — **DONE** Dec 2026 (see `firebase-and-costing.md`, "What exists"). Still to do later: the **production** project (before Phase 9), friends as OAuth test users, and the release signing key.
21. Exact **security rules** and **Cloud Functions** (list in `data-model.md`), with emulator tests.
22. ~~Final navigation structure and folder layout~~ — **RESOLVED:** see `tech-stack.md` (app structure and repo layout).
23. **Privacy policy** covering location, Drive access, and receipts (needed even for friends use if distributing widely).
24. ~~iOS verification~~ — **DROPPED:** the app is Android only (decisions-log 100).
25. ~~Build plan and order~~ — **RESOLVED:** Phases 0–9 approved (see `development-plan.md`).
26. **Public repo for release APKs.** Self-update reads GitHub releases without a token, so the APKs must be in a public repo. *Recommendation:* a separate public repo that holds only releases (APK + notes), so this source repo can stay private. Alternative: make this repo public (no secrets are committed).
27. **Widget contents.** *Proposed:* active trip name, total spent with the budget bar, your balance ("You're owed ₹X" / "You owe ₹X"), and an **Add expense** button; "No active trip" with an Open button otherwise; with several active trips, the one opened last. Confirm or change.
28. **Light-theme tokens missing from `brand.md`.** The Kotlin theme needed a few light values brand.md does not give; they are marked PROPOSED in `ui/theme/Color.kt`: hairline `#E4DDCF`, card border `#EDE7DA`, muted text `#7A8896`, progress track navy at 14%, and **text on teal `#06222A`** (white on teal `#0E9F8E` is only about 3.3:1, failing contrast, so the dark-theme rule is reused). *Recommendation:* accept and copy into brand.md.
29. **Inter font file.** Plus Jakarta Sans is bundled (copied from thenummus). Inter is not on this machine, so body text uses the phone's sans-serif for now. *Recommendation:* download the Inter variable font (OFL) from the official Inter / Google Fonts source into `res/font/inter.ttf` with its licence in `docs/licenses/`; needs the owner's OK to download.

## Process
- Development has started (Phase 0, restarted for the Kotlin stack in Dec 2026). Follow `development-plan.md`.
