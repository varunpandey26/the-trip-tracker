# Google Drive Backup and Restore

## Principles
- **Google sign-in is the only login.** **Google Drive permission is mandatory**; without it the user cannot use the app.
- **Drive is a backup, never the live source.** Live data lives in Firebase while the trip is active. Drive is slow and unsuited to live multi-user sync.
- **Firebase is temporary; Drive is permanent.** After the 7-day lock the Firebase room is deleted. The trip survives in each member's Drive.
- **Each member has their own copy** in their own Drive. A removed member keeps their copy up to the moment of removal.
- Scope: **`drive.file`** (the app can only see files it created; non-sensitive). Backups are visible to the user in their Drive.
- If a user **revokes Drive access later**, the app blocks them on next open until access is granted again.

## Folder layout (each member's Drive)
```
The Trip Tracker/
  <trip name>/
    trip.json        one JSON file per trip, updated in place
    receipts/        receipt photos (copied from Firebase Storage)
```
Receipts must be copied into the Drive backup because Firebase Storage is deleted with the trip room; the JSON only references them by filename.

## When backups happen
- **Continuously** during the trip: shortly after changes (a few minutes after the last change, when online, debounced) and when the app goes to the background.
- On **trip end (closing)** and **trip close**, members get a push telling them to sync now (see `notifications.md`).
- **Status** is shown per trip: "Last backed up: 3 min ago", with a warning if more than a day.
- Each member's app records when its backup completes so the system can tell who has backed up (used for reminders).

## trip.json contents
The whole trip:
- trip metadata (name, currency, budget, state, dates, code)
- members and roles (including removed members and removal points)
- all expenses **including deleted ones**
- settlements (all states) and force-settle records
- the **full audit log**
- categories (default + custom)
- budget changes and alert state
- summary figures
- closed-trip notes (removal adjustments, force-settled debts)
- a **schema version number** so old backups always open

The same JSON drives the dashboard, so a restored trip shows the **same dashboard**.

## Restore
- Users can see **old trips** and open them in the **same dashboard, read-only**.
- If a member loses their phone **mid-trip** and the trip still exists live in Firebase, signing in with their Google account **reconnects them to the live trip** instead of opening a read-only copy.
- A removed member's snapshot (as of removal) is stored in the app on their phone indefinitely (lost on uninstall) and can be restored from their Drive if they backed it up.

## Retention
- After the trip is **closed**, a **7-day lock** starts. After 7 days the Firebase room is deleted whether or not everyone backed up.
- Reminders to back up: closing start, closed, day 3, day 6.

## Open points
See `open-items.md`: Drive storage quota problems, receipt size handling, and early deletion when everyone has already backed up.
