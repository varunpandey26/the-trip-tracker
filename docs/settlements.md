# Settlements

The app **only shows who owes whom and how much.** It does **not** track how people pay each other, partial payments, or payment methods. That happens outside the app.

## The "who pays whom" list
- Computed from net balances using the greedy fewest-payments method (see `money-math.md`).
- Each row is a **settlement line**: "B owes A ₹2,400". Visible to everyone in the trip.
- Lines recompute when expenses change.

## Confirmation flow
1. B (the debtor) pays A outside the app.
2. B taps **"I've paid"** on the line.
3. A receives a **push notification** to check.
4. A checks the money:
   - If received → A taps **"Received"** → the debt is **settled** and counts in balances.
   - If not received → A taps **"Not received"** → the claim is shown as **Rejected** with a **Retry** option for B.
5. Until A confirms, the debt stays open and **counts against closing** the trip.

Rules:
- Only the **person owed** confirms. A **pending** "I've paid" does **not** change balances; only confirmed settlements do.
- A rejected claim stays visible with a Rejected status and a Retry button. No notes or dispute messages.
- A pending request is visible to everyone in the trip.

## Lines owed to a removed member
- A removed member cannot open the trip, so they cannot confirm "Received" (decided Dec 2026).
- The **admin** confirms these lines instead. Each line that pays a removed member shows the admin a **Settle** option; the admin taps it once they know the money was paid, or leaves the line open.
- A line the admin settles counts as confirmed, is recorded as settled by the admin for the removed member, and appears in the activity log.
- An open line still blocks closing, like any other unconfirmed line.

## Force-settle
- If a person owed never confirms, the **admin (creator) can force-settle** that debt.
- Needs a connection and a confirmation prompt. **PROPOSED:** same pattern as admin transfer (OK button faded for 3 seconds).
- Force-settled debts are listed in a note in the **closed-trip section** of the dashboard, showing which debts the admin force-settled.
- Without force-settle, one inactive person could block the trip from closing forever.

## Closing check
The admin may close the trip (closing → closed) only when **all settlement lines are confirmed** and every net balance is zero. Closing is a **manual** admin action.

## Settlements and balances
- Net balance = Paid − Fair share + confirmed settlements sent − confirmed settlements received.
- Settlements are never rewritten. Edits/deletes of expenses after settlements just change the computed balances (see `money-math.md`).

## Offline
Settlement taps ("I've paid", "Received", "Not received") **queue offline** and sync later. Force-settle needs a connection.

## Notifications
- "I've paid" request → the receiver.
- Received / Not received result → the payer.
- Force-settle → the people involved.
(See `notifications.md`.)
