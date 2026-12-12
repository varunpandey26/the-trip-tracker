# Trip Lifecycle, Members, and Roles

## Trip states
| State | Meaning | What is allowed |
|---|---|---|
| **Active** | Trip is live | Add/edit/delete own expenses, settlements, joins, admin actions |
| **Closing** | Trip has ended but someone still owes or a settlement is pending | **Only settlements** (the "I've paid" / "Received" flow, force-settle). No expense add/edit/delete. No member removals. |
| **Closed** | Fully settled, closed for everyone | **Nothing can change.** Read-only dashboard stats, PDF export, notes. |

Transitions:
- **Active → Closing:** only the admin (creator) can end the trip. See "Ending a trip" for the sync gate.
- **Closing → Closed:** the admin closes it **explicitly and manually**, only once all settlements are done (every net balance is zero, see `settlements.md`). It never closes automatically.
- There is **no reopening** (the Firebase room is deleted after the lock, so reopening is impossible by design).
- There is no "paused" state.

> Interpretation note: the owner said "no additions or removals are allowed" in the closing state. This is documented as: no expense additions/edits/deletions and no member removals.

**Nobody can join a closing or closed trip** (decided Dec 2026). The code works only while the trip is active; the server rejects a join once the admin has ended the trip.

## Creating a trip
- Fields: **trip name** and **estimated budget** only. No end date, no photo.
- **Currency** comes from the **creator's region** and cannot be edited. All members use that one currency; there is no conversion.
- **Start date** is set automatically.
- The app generates the **6-character alphanumeric trip code** shown as **`XXX-XXX`**. Alphabet, collisions, guessing limits and expiry: see `data-model.md`, "Trip code".
- The creator becomes the **admin**.

## Joining
- Anyone with the code can join **at any time, including mid-trip**.
- Member display name = **Google name** (from the account at sign-in; not editable in the app), with an **optional nickname**. The nickname is **one per person for all trips**, set and changed any time in **Settings → Profile**; each change is logged in the trips the person is in.
- A **late joiner** is **not charged** for expenses logged before they joined and **cannot be added** to those older expenses. Only expenses created after joining can include them. Their budget share counts from when they join (budget share recalculates live, see `budget-and-alerts.md`).
- A **removed member who tries to rejoin with the code is blocked** until the admin re-approves them. After re-approval they join with the code (while the trip is active and joining is on) and come back **as before**: same join date, their expenses and shares count again, and lines settled when they were removed stay settled (decided Dec 2026).
- **Members cannot leave on their own.** Only the admin can remove a member.

## Roles
- **Admin** = the creator initially. Exactly one admin at a time. Admin can:
  - remove members
  - end the trip (active → closing) and close it (closing → closed)
  - edit the estimated budget (logged) and reset the budget meter
  - transfer admin
  - **force-settle** a debt (see `settlements.md`)
  - re-approve a previously removed member
  - turn **joining on/off** for the trip code (logged)
- **Member:** adds/edits/deletes **only their own** expenses, uses settlement buttons, reads everything.

### Admin transfer
- The admin can transfer admin rights to any member. The new admin does **not** have to accept.
- A confirmation pop-up asks the admin to confirm they are transferring admin to that person. The **OK button is faded out for 3 seconds**; after the timer ends, tapping OK completes the transfer.
- The previous admin becomes a normal member with **all creator/admin rights removed**.
- Transfer needs a connection.

## Removing a member (admin only, active state only)
When the admin removes someone, if that person has a non-zero balance the admin sees a prompt showing who owes whom and how much, with **two options**:

1. **"Split between other members"** — the removed person's share is redistributed (rule below).
2. **"Already settled, remove!"** — the admin confirms it was settled outside the app.

Redistribution rule ("split between others"):
- For every expense the removed person shared, their share is re-split **only among the remaining participants of that expense**.
- If an expense was shared by everyone (the default), the removed person's share goes to **all remaining members**.
- If an expense was shared among 3 people (including the removed person), it goes to the other 2.
- If the removed member is **owed** money (positive balance), the same two options appear: "others pay them back through settlements" or "already settled, remove".
- A removed member has **no access** to the trip afterwards, so they cannot tap "Received". The **admin** handles every line that pays a removed member: for each one the admin chooses **Settle** (confirms it on their behalf) or leaves it open (see `settlements.md`).
- Anything left over for settlement after removal is recorded as a **note in the closed-trip section** of the dashboard ("Rohan was removed. ₹1,200 of his share was split between Varun and Anika").

What stays after removal:
- Their **expenses stay** in the trip, totals, and audit log forever.
- They keep a **snapshot copy of the trip as of the moment of removal**. It is stored in the app on their phone indefinitely (lost if the app is uninstalled) and can be restored if they backed it up to their own Drive.
- The Firebase room **does not wait for removed members** to back up.
- Removal needs a connection.

## Ending a trip (active → closing): the sync gate
When the admin ends the trip, the app gives every member a last chance to sync queued (offline) entries. If any member's data has not synced, the admin is prompted with **who** has not synced and chooses **manually**:
- **Wait** until that person syncs, or
- **End anyway.** Entries from unsynced members that arrive after the trip has ended are **rejected** (the server decides), and the person is told why ("Couldn't add. The trip has ended") and the entry stays visible to them marked rejected.

After the trip is in closing, no further expense changes occur.

## Closing a trip (closing → closed)
- Admin only, manual, only when all settlement lines are confirmed.
- On closing, every member receives a push notification to **sync with Google Drive right now**.
- A **7-day lock** starts when the trip becomes **closed**.

## Firebase retention and deletion
- **Firebase only keeps the trip while it is live.** The permanent record is each member's Google Drive JSON backup.
- After the **7-day lock** (counted from **closed**, not from closing), the Firebase room for the trip is **deleted**, whether or not every member has backed up.
- Members who have not backed up get reminders on closing start, on closed, and on day 3 and day 6 of the lock (see `notifications.md`).
- Receipt photos must also be copied into the Drive backup before the room is deleted (see `drive-backup-and-restore.md`).
- Whether the room may be deleted *earlier* when everyone has already backed up is **OPEN** (assumed acceptable).
- Members can remove a closed trip from their own phone's trip list.

## Google Drive access is mandatory
- Drive permission is required to use the app at all. If a user denies it they cannot sign in or join.
- If someone **revokes Drive access later**, the app blocks them on next open until they grant it again. Their data stays safe on Firebase meanwhile.
