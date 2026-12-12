# Offline and Sync

Road trips have bad signal, so offline support is a core requirement.

## UI requirements
- When the device is offline the app shows a clear **offline banner** (grey, e.g., "You're offline. Changes sync when you're back.").
- Entries that haven't reached the server show **"Waiting to sync"** with a clock icon and a pending count (e.g., "2 pending"). Synced entries show a check.
- When the connection returns, queued data syncs automatically.

## What works offline (queued, synced later)
- Adding, editing, and deleting **your own** expenses
- Settlement taps: "I've paid", "Received", "Not received"
- Location capture (GPS works offline)

## What needs a connection
- Creating a trip, joining a trip
- Removing a member
- Ending the trip (active → closing) and closing it
- Admin transfer
- Force-settle
- Editing/resetting the budget (admin actions)

## Live totals
- **Balances and totals are computed on the device** from the synced data, so numbers update **instantly** on the device, including offline.
- Server-side summary documents exist only to make initial loading cheap and to drive alerts. A Cloud Function delay must never delay what the user sees. The owner explicitly does not want visible lag (no "updated after 5 minutes").

## Timestamps
- Each expense stores the **device time** and the **server sync time**. The audit log shows both.
- The **server time decides ordering**.

## Receipt photos
- The expense saves immediately. The photo **uploads in the background** with automatic retries and shows a "receipt uploading" label until done.
- An upload still goes through after the trip has ended (closing) if its expense got in while the trip was active.
- Photos are compressed (~300 KB) before upload.

## Closing and the sync gate
- When the admin ends the trip, each member's app gets a last chance to flush queued entries. If someone has not synced, the admin sees who and chooses manually: **wait**, or **end anyway**.
- How the gate knows: each phone reports its waiting count and the time on its own member document whenever it is online. A phone that is offline right now cannot report, so the gate shows when each phone last reported ("Synced · 3 h ago") and the admin judges.
- If entries from an unsynced member arrive after the trip has ended (or after that member was removed), the **server rejects them**. The person sees a message ("Couldn't add. The trip has ended") and the entry stays visible to them marked as rejected.
- The server decides; device clocks are not trusted.

## Conflicts
- Each member writes only their own node/expenses, so cross-member write conflicts essentially cannot occur.
- Two devices of the same person editing the same expense: last write wins (minor edge case); both writes are logged.

## Drive backup status
Each trip shows "Last backed up: 3 min ago", with a warning if it has been more than a day (see `drive-backup-and-restore.md`).
