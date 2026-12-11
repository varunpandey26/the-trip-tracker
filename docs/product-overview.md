# Product Overview

## One-line pitch
**The Trip Tracker** — "Split the trip. Keep the friends." A mobile app for groups on a trip (for example five friends on a road trip) to log shared expenses in real time and always know who owes whom.

## Platform and audience
- **Android only**, native (Kotlin + Jetpack Compose). iOS is out of scope (decided Dec 2026; see `tech-stack.md`).
- Small and smooth: a native app of roughly 8 to 12 MB.
- **Personal / friends use**, not a public release at first. No Play Store: the APK is shared through GitHub releases and the app **updates itself** from them. Google OAuth can stay in Testing mode.
- **English only.** **Light and dark themes** are both required.
- Everything discussed ships together. There is **no "v1 vs later" split**: the first version includes all features described in these docs.

## Core flow (as the owner described it)
1. Five people open the app. They sign in with Google (mandatory, including Google Drive permission).
2. One person **creates a trip** (name + estimated budget). The app shows a **6-character alphanumeric code** (shown as `XXX-XXX`).
3. The other four open the app, tap **Join a trip**, and enter the code. They are now members. People can also join **mid-trip**.
4. Everyone sees the **same live active-trip dashboard**: total spent, what it was spent on (categories), who paid what, where, and live balances (who owes whom and how much). It updates for everyone in real time.
5. When person "C" pays for petrol, C opens the app and adds an expense: amount, category, note, optional receipt photo, who it is split among. The app records the **location** automatically. Everyone's dashboard updates instantly.
6. A **map** on the dashboard shows where each expense happened, who paid, and how much.
7. At the end, the admin ends the trip (**closing**), people settle debts, and the admin **closes** the trip. Members back up to their own Google Drive. The Firebase room is deleted after a 7-day lock. The trip lives on in each member's Drive and can be restored read-only.

## Feature list (everything in scope)
- Google sign-in (only login method), Drive access mandatory
- Create trip, join by code (also mid-trip), member list, roles
- Admin can remove members, transfer admin, end trip, close trip, edit budget, force-settle
- Expenses with amount, category (default + custom), note, receipt photo, paid-by (self only), split among selected members (equal split), automatic location
- Edit and delete own expenses (soft delete) with a full audit log of old/new values
- Live dashboard: total, by category, by person, balances, budget progress, pending settlements, map
- Who-pays-whom with fewest payments; "I've paid" → "Received" confirmation flow with rejection and retry; force-settle
- Estimated budget with per-person share, per-person percentage, group and personal alerts at 80% and 100%, budget edit and reset
- Offline support with a clear offline indicator and pending-sync status
- Push notifications
- Google Drive backup (continuous), restore, read-only restored trips
- Trip summary export as PDF
- Home-screen widget for the active trip
- Self-update from GitHub releases
- Light and dark themes

## Explicitly out of scope
- iOS
- App lock (PIN / fingerprint) and AI features such as receipt scanning
- Route tracking (only expense pins on a map)
- Custom split amounts or percentages (only equal split among selected people)
- Multiple currencies / live currency conversion (one trip currency)
- Any login method other than Google
- Languages other than English
- Reopening a closed trip
- Desktop / web

## Key principles
- **Everyone sees the same data** in real time. Each member writes only their own expenses.
- **The budget is only an estimate.** Overspending never blocks or filters anything; the meter just goes above 100%.
- **Live feel:** numbers update instantly on the device; no visible delay waiting for a server.
- **Firebase is temporary, Drive is permanent.** Firebase holds only live trips; each member's Google Drive holds the lasting record.
- **No arguments about history:** every add, edit, and delete is logged with who and when.
