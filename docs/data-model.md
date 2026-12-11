# Data Model (PROPOSED)

> Everything here is **PROPOSED** by Claude to satisfy the decided rules. The decided rules live in the other docs; this file is the intended technical shape and may be refined when we start building. Security rules and Cloud Functions must be written to match the decided behaviour exactly.

## Why Firestore
Real-time listeners, built-in offline persistence with automatic queueing of offline writes, and rules expressive enough for "members write only their own data". Realtime Database was rejected because queries and rules fit worse.

## Owner's concept
"One JSON per trip with a separate node per member; members cannot add or remove anything from another member's node." In Firestore this maps to per-member ownership of expenses. The full trip JSON is assembled on the client for Drive backup/restore (see `drive-backup-and-restore.md`).

## Collections
```
users/{uid}                          profile, display name, nickname defaults, fcm tokens, device info
trips/{tripId}                       metadata (see below)
trips/{tripId}/members/{uid}         membership, role, joinedAt, removedAt, nickname, locationOff flag, backedUpAt
trips/{tripId}/expenses/{expenseId}  expense documents (owner = paidBy)
trips/{tripId}/settlements/{id}      "I've paid" claims and confirmations
trips/{tripId}/categories/{id}       custom categories (defaults are built into the app)
trips/{tripId}/auditLog/{id}         append-only log entries
trips/{tripId}/summary/current       server-maintained summary document
tripCodes/{code}                     lookup from code to tripId (for joining)
```

### trips/{tripId}
- name, currency (from creator's region), estimatedBudgetMinor (integer), state (`active` | `closing` | `closed`), adminUid, createdAt, endedAt, closedAt, lockEndsAt, code
- budget alert state (which thresholds already fired, per scope)

### expenses
- id, paidBy (uid, must equal the writer), amountMinor (integer), categoryId, note, receiptPath(s), participants (uids), perPersonSharesMinor (computed deterministically), createdAtDevice, createdAtServer, location {lat, lng, capturedAt} or `locationNote: "not captured"`, deleted (soft-delete flag), edit history references

### settlements
- fromUid (debtor), toUid (receiver), amountMinor, status (`claimed` | `confirmed` | `rejected` | `forceSettled`), timestamps, forceSettledBy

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
6-character alphanumeric, displayed as `xx-xx-xx`. Alphabet (avoid confusing O/0, I/1), collision handling, brute-force protection, and expiry/disable are **OPEN**.

## Local storage
Firestore's offline persistence (on by default in the Android SDK) is the local cache for **live** trips. Everything else on the phone is stored as **JSON files** with the `JsonFileStore` design (schema version, crash-safe writes; see `tech-stack.md`):
- `trips/<tripId>.json`: the on-device **snapshot of a trip** for removed members (as of removal), closed trips after the Firebase room is deleted, and read-only restored trips. Same format as Drive `trip.json`.
- `device.json`, `backup-state.json`, `widget.json`, `updates.json`: per-phone settings, Drive backup status, widget summary, update check. Never synced.

No Room/SQLite database is used.
