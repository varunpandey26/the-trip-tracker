# Budget and Alerts

## The budget is an estimate
- The creator sets an **estimated budget** when creating the trip.
- It is **only an estimate**. It never blocks, limits, stops, or filters anything. If people spend more, totals keep increasing and the dashboard just shows over 100% ("out of budget"). It is never enforced.

## Per-person budget share
- **Budget share = estimated budget ÷ current number of members.** It **recalculates live** whenever someone joins or is removed (e.g., ₹25,000 with 5 members = ₹5,000 each; a 6th joins → ≈ ₹4,167 each).
- Removed members are not counted in the member count.

## Per-person percentage (paid vs share)
- **Percentage = what the person paid ÷ their budget share.** Settlements do not affect it.
- The dashboard shows each person's percentage and who has paid.
- Example: budget ₹25,000, 5 members (₹5,000 share each). Two people paid ₹10,000 each → **200%** each; one paid ₹5,000 → **100%**; two paid nothing → **0%**.
- This is **separate** from owed amounts. Who owes whom is driven by **net balance** (see `money-math.md`).
- UI note: in the mockups people above 100% are shown in red. Whether paying more than your share should rather use a neutral/positive colour is **OPEN** (`open-items.md`).

## Alerts
- **Group alerts** at **80%** and **100%** of the total budget, sent to **everyone**.
- **Per-person alerts** at **80%** and **100%** of that person's budget share (based on what they paid), sent **only to that person**.
- Each alert fires **once per threshold**. If the admin raises/changes the budget, the thresholds **re-arm**.
- Alerts are push notifications (see `notifications.md`) plus an in-app card (e.g., "Budget 80% reached. ₹40,200 of ₹50,000 spent. Keep going, it's only an estimate.").

## Editing the budget
- Only the **creator/admin** can change the estimated budget for the whole trip. The change is logged in the audit log.
- **Reset the budget meter:** the admin can reset the budget to the **current total spent**, so the meter shows 100% at that moment (owner chose this meaning, "option A"). Later spending pushes it above 100% again. It applies to the whole trip. It is logged and re-arms alerts.
