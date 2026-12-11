# UI Screens

Mockups for six core screens were shown to and approved by the owner. The rest are agreed in behaviour but **not yet visually designed**. Both **light and dark themes** are required for all screens. Brand rules are in `brand.md`.

## Navigation
Bottom bar with five items: **Dashboard**, **Map**, **Add (raised orange circle, centre)**, **Balances**, **History/Activity**.

## Designed screens (mockups approved)

### 1. Start and join
- Logo + tagline at the top; Google sign-in status ("Signed in as <name>").
- **Join a trip** card with the 6-character code input and "Ask the trip creator for the 6-character code" hint, button "Join trip".
- **Create a new trip** button.
- The code is shown as `XXX-XXX` (decided, open item 9); typing is case-insensitive and the dash is optional. Too many wrong codes: "Too many tries. Try again in a while."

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

## Designed in round 2 (light and dark mockups shown; owner review pending)
All shown side by side in light and dark using the palettes in `brand.md`. Orange CTA labels are navy.

- **Trip list:** "Your trips" header with avatar; **Create trip** (orange) and **Join trip** (teal outline) at the top; sections **Active**, **Closing**, **Closed**. Trip cards show name, status pill (Active teal, Closing amber, Closed grey, Restored grey), member count, start date, total vs budget with a progress bar (active), "N payments still open" (closing), total and "backed up" (closed), "Read-only from Drive" (restored). Active card has a teal left accent.
- **Create trip:** fields **Trip name** and **Estimated budget** only; hint "Only an estimate. Spending is never blocked."; **Currency** row is read-only with a lock ("from your region"); dashed note "You will get a 6-character code to share. You'll be the admin."; orange **Create trip** button.
- **Members:** header "Members · 5" with the trip code; location-off warning banner naming the member; list rows with avatar, Google name (optional nickname in quotes), **Admin** pill, join date, **backup status** ("backed up 3 min ago", amber when stale e.g. "backup 2 days ago"), location-off icon, and a three-dot menu on other members (admin only: remove, make admin); a **Removed** section with **Re-approve**; for the admin, a **Joining on/off** switch next to the trip code.
- **Removal prompt (bottom sheet):** "Remove Rohan?", states what he owes and to whom with the line item, orange **Split between other members**, outline **Already settled, remove**, text **Cancel**. (The "!" in the owner's wording is dropped to match the copy rules.)
- **Admin transfer dialog:** "Make Anika the admin?", explains you lose admin rights (removing members, ending the trip, editing the budget, force-settling) and the change takes effect right away; **Cancel** and an **OK button that is faded and reads "OK in 3" for 3 seconds**, then becomes active "OK".
- **Activity log:** filter chips All / Expenses / Settlements / Members; feed rows with icon, actor, action, amount, time. Edits show old amount struck through then new; deletes show the soft-deleted entry; offline entries show "Entered … · synced …"; settlement claims and confirmations; budget changes with old and new; joins.
- **End-trip sync gate (bottom sheet over the dashboard):** "End the trip?", explains no expense changes after this but settling still works; per-member status list (Synced / "N entries waiting" with an offline icon); warning that waiting entries are rejected if ended now; orange **Wait for Rohan**, red-outline **End anyway**, text **Cancel**.
- **Budget edit and reset (bottom sheet):** "Trip budget", amount field, "N members · ₹X each", outline **Reset to current spending (₹38,450)** with note that alerts start again, orange **Save budget**, **Cancel**. Admin only.
- **Closed-trip view:** "Closed · read-only" with lock icon, status pill, total vs estimate (e.g., 105%) and dates, by-category bars, per-person paid/share list, **Notes** card (removal adjustments, force-settled debts), Drive status ("Backed up to your Drive. Cloud copy is removed in 6 days."), orange **Export PDF**. Restored trips use the same layout.
- **PDF page 1 (always light, print-friendly):** logo + trip name, dates, member count, currency; Total and Budget tiles; spending by category; per-person table (paid, share, net); final settlements with status (received / forced); notes; page 2+ lists every expense in time order (date, note, category, paid by, amount). No map image.
- **Settings:** **Profile** card (Google name and email, read-only; **Nickname**, editable, one for all trips), **Google Drive** card (access status, last backup time, **Back up now**), **Notifications** toggles (new expenses, settlement requests, budget alerts, members and trip updates), **Appearance → Theme** (System / Light / Dark), **App version** with **Check for updates**, **Sign out** in red.
- **Banners:** offline (grey), "N entries waiting to sync" (neutral), rejected entry ("Couldn't add Fuel. The trip has already ended."), location-off (amber), stale backup (amber), backup-lock countdown (amber), budget 80% (amber). Full-screen **Drive access needed** block with **Allow access**.
- **Update available** (added Dec 2026, not yet designed): a neutral banner on the trip list, "A new version is ready — Install". Tapping it downloads the APK and Android shows its own install confirmation.
- **Home-screen widget** (added Dec 2026, not yet designed; contents PROPOSED, see `open-items.md` item 27): active trip name, total spent with the budget bar, your balance (green "You're owed ₹X" / red "You owe ₹X"), and an orange **Add expense** button that opens the add-expense dialog. With no active trip: "No active trip" and **Open**. Follows the phone's light/dark theme.
- **Empty and error states:** "Start your first trip" (Create trip / Join trip); "No expenses yet — Tap the plus to add the first one."; "You're all square — Nobody owes anybody."; "Couldn't reach the server — Your changes are saved and will sync." with Retry; "That code doesn't match a trip — Check it with the trip admin."

## Previously "agreed but not yet designed" (now covered above, kept for the behaviour spec)
1. **Trip list (home):** after sign-in; sections **Active**, **Closing**, **Closed / restored**; Create and Join at the top. Removing a closed trip from the phone happens here.
2. **Create trip form:** trip name + estimated budget; currency shown from the creator's region (not editable); start date automatic. No end date, no photo.
3. **Members screen:** per member: join date, role (creator/admin), **location-off flag**, **backup status**. Admin can **remove**, **transfer admin** (3-second faded OK), **force-settle**, and re-approve removed members.
4. **Activity log:** one feed, readable by all, every add/edit/delete/settlement/join/removal/budget change with old and new values on edits.
5. **Closed-trip view:** same dashboard read-only plus notes section (removal adjustments, force-settled debts) and **Export PDF** button. Restored trips use this view.
6. **PDF export** (generated on device): trip name and dates, total spent vs budget, spending by category, per-person table (paid, fair share, net balance), final settlement list, closed-section notes, expense list with who paid. **No map image.**
7. **Settings:** profile (Google name read-only, editable nickname), Google account and Drive status, notification toggles, **Back up now**, sign-out.
8. **Dialogs:** removal prompt (who owes whom, two options), admin-transfer confirmation (3-second faded OK), force-settle confirmation, end-trip sync gate (list of unsynced members: wait / end anyway), budget edit and **reset meter to current spending**.
9. **Banners:** offline bar, **location-off banner** naming the member, Drive-access-required block screen, backup warning (>1 day), rejected-expense messages.
10. **Empty and error states:** friendly copy ("Start your first trip", "Couldn't reach the server. Your changes are saved and will sync.").
11. **Dark theme** variants of everything.

## Behaviour details worth keeping in mind
- The dashboard is **the same for all members** and updates live.
- Percentages above 100% are shown in a **neutral colour** (not red; red is only for "you owe"). The first light mockup showed them red; that is superseded.
- Orange CTAs use a **navy label** in both themes.
- All numbers on screen come from on-device computation and update instantly, including offline.
