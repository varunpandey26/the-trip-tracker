# Expenses and Splits

## Adding an expense
The add-expense dialog contains:
1. **Amount** (in the trip currency; stored as integer minor units)
2. **Category** (default list plus custom, see below)
3. **Note** (free text)
4. **Receipt photo** (optional; see `offline-and-sync.md` for upload behaviour)
5. **Paid by** — **always the person logging it.** Nobody can log an expense on behalf of someone else. Each member only adds expenses they paid themselves.
6. **Split among** — all current members selected by default (equal split). The person can **untick** members. Example: B paid for an activity only B, C, D joined, so they untick A and E and the amount is split three ways and A and E owe nothing for it.
7. **Location** — captured automatically; the user has no control (no edit, no skip). See `location.md`.
8. **Timestamp** — captured automatically at entry; **no backdating**.

Splitting is **equal split among the selected people only**. **No custom amounts or percentages** (owner decided against them).

Only members who had already joined when the expense is created can be included; late joiners cannot be added to older expenses.

## Categories
- **Default categories:** Fuel, Food, Stay, Fun (recreational activities), Transport, Other. Each has a fixed colour and icon (see `brand.md`).
- **Custom categories:** any member can add one. It is sent automatically to all members of the trip. Colours and icons already used by another category are not offered as options when creating a custom category. Up to 6 per trip (one per custom colour in `brand.md`), names up to 20 characters and not repeating another category. A category cannot be renamed or deleted once added (expenses may use it). Adding one needs a connection (it goes through the server, which checks that the colour, icon and name are free); adding expenses still works offline.

## Editing and deleting
- A member can edit or delete **only their own** expenses (each member writes only their own node).
- **Delete is a soft delete:** the expense disappears from totals and balances but stays in the audit log, so history is always explainable.
- **Edits keep both the old and new values** in the audit log (who, when, what changed).
- If an edit changes the amount or split, the **affected members are notified** and their balances recompute.
- Edits and deletes are only possible while the trip is **active**. After the trip is ended (closing/closed) nothing about expenses can change.
- Edits/deletes after settlements: settlements remain as recorded payments; balances simply recompute, so someone may become owed or owing again (see `money-math.md`).

## Audit log
Every add, edit, delete, settlement action, join, removal, admin transfer, force-settle, and budget change is recorded with **who and when**. The log is readable by every trip member in the **Activity** screen. For expense edits it shows old and new values. Offline entries record both device time and server sync time.

## Display
- Each expense shows: category icon, note, who paid, amount, place, and how long ago.
- Per-person view: who paid what, for what, and where.
- Map pins use the category colour (see `brand.md`).
- If an expense has no location it is listed normally but has no map pin and carries a "location not captured" note.
