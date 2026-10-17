# UI Screens

Mockups for six core screens were shown to and approved by the owner. The rest are agreed in behaviour but **not yet visually designed**. Both **light and dark themes** are required for all screens. Brand rules are in `brand.md`.

## Navigation
Bottom bar with five items: **Dashboard**, **Map**, **Add (raised orange circle, centre)**, **Balances**, **History/Activity**.

## Designed screens (mockups approved)

### 1. Start and join
- Logo + tagline at the top; Google sign-in status ("Signed in as <name>").
- **Join a trip** card with the 6-character code input and "Ask the trip creator for the 6-character code" hint, button "Join trip".
- **Create a new trip** button.
- Note: the mockup showed the code as `XXX-XXX`; the owner's format is `xx-xx-xx` (three pairs). Use the owner's format (see `open-items.md`).

### 2. Live dashboard (identical for every member)
- Header: trip name, "Active trip", the trip code.
- **Total spent** card (navy) with budget progress bar and "77% of ₹50,000 · 5 members".
- **Who paid (vs fair budget)**: each person with their percentage of budget share.
- **Latest** expenses: category icon, note, payer, amount, place and time.
- Bottom nav as above. Pending settlements, by-category breakdown and the map are part of the dashboard in the final design.

### 3. Add expense
- Amount (large), category chips, note, paid by (always the user), **Split among** chips (selected = teal, unselected = grey struck through) with "3 of 5 · ₹1,500 each", "Add receipt" button, "Auto location" indicator, "Save expense" button.

### 4. Balances
- Net balance card (green when owed, e.g., "+ ₹4,120 · You're owed").
- **Who pays whom** list.
- **Settlement requests**: an incoming "paid you" request with **Accept/Reject** (final labels: "Received" / "Not received"); rejected items shown with a **Rejected · Retry** pill.
- Bottom button "Mark a payment as settled" (the debtor's "I've paid" action).

### 5. Map
- Map with category-coloured pins; header "Trip map · 12 expenses"; bottom card for the selected pin (category, note, amount, payer, place, number sharing).

### 6. Offline, alerts, notifications
- Grey **offline bar** at the top.
- "2 pending" pill; **budget 80% card** (amber); entries with "Waiting to sync" (clock) vs "Synced" (check); sample push notification.

## Agreed but not yet designed
1. **Trip list (home):** after sign-in; sections **Active**, **Closing**, **Closed / restored**; Create and Join at the top. Removing a closed trip from the phone happens here.
2. **Create trip form:** trip name + estimated budget; currency shown from the creator's region (not editable); start date automatic. No end date, no photo.
3. **Members screen:** per member: join date, role (creator/admin), **location-off flag**, **backup status**. Admin can **remove**, **transfer admin** (3-second faded OK), **force-settle**, and re-approve removed members.
4. **Activity log:** one feed, readable by all, every add/edit/delete/settlement/join/removal/budget change with old and new values on edits.
5. **Closed-trip view:** same dashboard read-only plus notes section (removal adjustments, force-settled debts) and **Export PDF** button. Restored trips use this view.
6. **PDF export** (generated on device): trip name and dates, total spent vs budget, spending by category, per-person table (paid, fair share, net balance), final settlement list, closed-section notes, expense list with who paid. **No map image.**
7. **Settings:** Google account and Drive status, notification toggles, **Back up now**, sign-out.
8. **Dialogs:** removal prompt (who owes whom, two options), admin-transfer confirmation (3-second faded OK), force-settle confirmation, end-trip sync gate (list of unsynced members: wait / end anyway), budget edit and **reset meter to current spending**.
9. **Banners:** offline bar, **location-off banner** naming the member, Drive-access-required block screen, backup warning (>1 day), rejected-expense messages.
10. **Empty and error states:** friendly copy ("Start your first trip", "Couldn't reach the server. Your changes are saved and will sync.").
11. **Dark theme** variants of everything.

## Behaviour details worth keeping in mind
- The dashboard is **the same for all members** and updates live.
- Percentages above 100% are shown (red in the mockups; neutral alternative is OPEN).
- All numbers on screen come from on-device computation and update instantly, including offline.
