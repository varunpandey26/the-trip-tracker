# Data Model (PROPOSED)

> Everything here is **PROPOSED** by Claude to satisfy the decided rules. The decided rules live in the other docs; this file is the intended technical shape and may be refined when we start building. Security rules and Cloud Functions must be written to match the decided behaviour exactly.

## Why Firestore
Real-time listeners, built-in offline persistence with automatic queueing of offline writes, and rules expressive enough for "members write only their own data". Realtime Database was rejected because queries and rules fit worse.

## Owner's concept
"One JSON per trip with a separate node per member; members cannot add or remove anything from another member's node." In Firestore this maps to per-member ownership of expenses. The full trip JSON is assembled on the client for Drive backup/restore (see `drive-backup-and-restore.md`).

## Collections
```
users/{uid}                          profile, Google display name, nickname (one for all trips), fcm tokens, device info
trips/{tripId}                       metadata (see below)
trips/{tripId}/members/{uid}         membership, role, joinedAt, removedAt, nickname (copy of the profile nickname, updated when it changes, so trip screens need no extra reads), locationOff flag, backedUpAt
trips/{tripId}/expenses/{expenseId}  expense documents (owner = paidBy)
trips/{tripId}/settlements/{id}      "I've paid" claims and confirmations
trips/{tripId}/categories/{id}       custom categories (defaults are built into the app): name, colorKey, iconKey, createdBy, createdAt; written only by the addCategory function
trips/{tripId}/auditLog/{id}         append-only log entries
trips/{tripId}/summary/current       server-maintained summary document
tripCodes/{code}                     lookup from code to tripId (for joining)
```

### trips/{tripId}
- name, currency (from creator's region), estimatedBudgetMinor (integer), state (`active` | `closing` | `closed`), adminUid, createdAt, endedAt, closedAt, lockEndsAt, code, joiningOpen, memberCount
- `memberUids` (current members) and `joinOrder` (everyone who ever joined, in join order), kept by functions for the security rules
- budget alert state lives in `summary/current` (`alertsFired`, `alertsFiredAt`)

### expenses
- id, paidBy (uid, must equal the writer), amountMinor (integer), categoryId, note, receipt (`"receipt.jpg"` or absent; the photo is at `trips/{tripId}/receipts/{expenseId}/receipt.jpg` in Storage), participants (uids), perPersonSharesMinor (computed deterministically), createdAtDevice, createdAtServer, location {lat, lng, capturedAt} or `locationNote: "not captured"`, deleted (soft-delete flag), edit history references

Phase 3 shape (plus `joinSeq` from Phase 4: how many people had joined when it was made): `paidBy, amountMinor, categoryId, note, participants, sharesMinor {uid: amount}, createdAt` (server time, decides ordering), `createdAtDevice, updatedAtDevice` (epoch ms), `location {lat, lng, accuracyM, capturedAt}` or null, `locationNote` (`"not captured"` or null), `place` (town name or null), `deleted`. Phones write expenses directly (so it works offline); the rules check the writer, the trip state and the fields. Location and creation time cannot change on edit. Audit entries for expenses are written by a server trigger (`onExpenseWritten`) with the old and new values, so they are trusted and appear once the expense reaches the server.

### settlements
- fromUid (debtor), toUid (receiver), amountMinor, status (`claimed` | `confirmed` | `rejected` | `force_settled`), createdAt (server), createdAtDevice, decidedAt, decidedBy, onBehalfOf (the removed member the admin confirmed for, else null); `reason: settled_outside` on lines written at removal
- Phones write claims and decisions; `settleLine` (admin) writes force-settled lines and lines confirmed for a removed member

### members
- uid, displayName, photoUrl, nickname, role, joinedAt, removedAt, removalMode (`split_between_others` | `pay_back_through_settlements` | `settled_outside`), rejoinApproved
- `sync {pending, at}`: written by the member's own phone when online, for the end-trip sync gate (the only field a phone may write here)

### notes
- Closed-trip section notes: `member_removed` (mode, net, how much of their share was split and among whom, lines settled outside), `force_settled`, `settled_for_removed`

### auditLog entries
- actor uid, action type, target id, timestamp (device and server), old value / new value for edits

## Security rules intent
- A member may **create/update/delete only expenses where `paidBy == auth.uid`**.
- Expense writes are **rejected unless `trip.state == active`** and the writer is a current (non-removed) member. This enforces the closing/closed lock and rejects late offline syncs.
- Late joiners cannot appear in the `participants` of expenses created before their `joinedAt`.
- Settlement transitions: debtor may create a claim; **only the receiver** may confirm/reject; force-settle only by the admin.
- Removal, ending/closing the trip, admin transfer, budget edit/reset, force-settle: **admin only**, preferably via Cloud Functions.
- Removed members lose access to live data (they keep their local snapshot).
- Closed trips are read-only for everyone.
- Audit log is append-only and written by trusted paths.
- Write **emulator tests** for every rule.

## Cloud Functions (needed; requires Blaze)
- Validate trip code / join (including blocking removed members until re-approved)
- Admin actions: remove member (with redistribution recording), end trip, close trip, transfer admin, force-settle, budget edit/reset
- Maintain `summary/current` (totals, per-category, per-person, counts) for cheap loading
- Built in Phase 4: `removeMember`, `reapproveMember`, `transferAdmin`, `endTrip`, `closeTrip`, `settleLine`, `setBudget`, `resetBudget`, triggers `onExpenseWritten` (audit + summary) and `onSettlementWritten` (audit)
- Send push notifications (see `notifications.md`) and de-duplicated budget alerts
- Schedule/enforce the **7-day lock** and **delete the trip room** (Firestore documents and Storage receipts) after it
- Backup reminders on closing, closed, day 3, day 6

## Live totals and the summary document
- The device computes totals and balances **instantly** from the synced expenses/settlements.
- `summary/current` (server-written) is for cheap initial loads and alert triggers only. No visible number waits for it.

## Read-cost rules
- Do not listen to `auditLog` or old `settlements` unless that screen is open.
- Rely on the offline cache so reopening the app within ~30 minutes reads only changed documents.
- Keep per-trip running totals in the summary document.

## Trip code
6 characters, displayed as **`XXX-XXX`** (decided Dec 2026, open items 9 and 10).
- **Characters:** capital letters and digits without look-alikes (no O, 0, I, 1, L): `ABCDEFGHJKMNPQRSTUVWXYZ23456789` (31 characters, about 887 million codes). Typing is case-insensitive and the dash is optional.
- **Collisions:** the server picks a random code when the trip is created and checks `tripCodes/{code}` in a transaction; if taken, it picks another.
- **Guessing:** joining goes through the server, which allows at most **10 failed code attempts per hour per account**.
- **Expiry:** the code works while the trip is **active**. The admin has a **Joining on/off** switch to stop new joins (and turn them back on); the change is logged. Nobody can join a closing or closed trip (open item 1, decided).

## Local storage
Firestore's offline persistence (on by default in the Android SDK) is the local cache for **live** trips. Everything else on the phone is stored as **JSON files** with the `JsonFileStore` design (schema version, crash-safe writes; see `tech-stack.md`):
- `trips/<tripId>.json`: the on-device **snapshot of a trip** for removed members (as of removal), closed trips after the Firebase room is deleted, and read-only restored trips. Same format as Drive `trip.json`.
- `device.json`, `backup-state.json`, `widget.json`, `updates.json`: per-phone settings, Drive backup status, widget summary, update check. Never synced.
- `outbox/<tripId>.json`: my expense changes the server hasn't confirmed, and refused ones until dismissed. Never synced.
- Receipt photos waiting to upload: `receipt-uploads/<tripId>_<expenseId>.jpg` (deleted once uploaded).

No Room/SQLite database is used.
