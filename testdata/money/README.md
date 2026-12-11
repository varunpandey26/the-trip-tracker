# Shared money test cases

Language-neutral cases for the money rules in `docs/money-math.md` and `docs/budget-and-alerts.md`.
**Both** the Kotlin money engine (`app/.../domain/money`, Phase 1) and the TypeScript copy in
`functions/` (Phase 4) must pass every case here, so the phones and the server always agree.

Amounts are integers in minor units (paise). Times are plain numbers (epoch millis in the app).
Member, expense and settlement IDs are strings.

| File | What it checks |
|---|---|
| `hash.json` | FNV-1a 32-bit of a string's UTF-8 bytes (published reference values plus our IDs) |
| `splits.json` | Equal split with the deterministic remainder rule, plus inputs that must be rejected |
| `scenarios.json` | Whole trips: paid, fair share, settlements sent/received, net balance, who pays whom, and whether the trip can close |
| `settle-outside.json` | The lines that close one member's balance ("Already settled, remove") |
| `budget.json` | Budget share, percentages and which 80% / 100% alerts are due |

Rules the cases pin down that the docs leave implicit:
- **Removal, split between others:** the whole expense is re-split among its remaining
  participants with the same rounding rule (not just the removed person's portion).
  PROPOSED, needs the owner's OK: if the removed person was the *only* participant, nobody is
  left to take it, so it stays on them.
- **Settled outside the app:** the app records the removed person's lines from the
  who-pays-whom list as `force_settled` settlements; `settle-outside.json` gives those lines.
- **Closing** needs every net balance at zero **and** no `claimed` settlement still waiting.
- **Budget:** the group percentage uses everything paid, removed members included (their expenses
  stay in totals); the share and personal percentages use current members only. Percentages
  round down; the share shown rounds down, but personal percentages are worked out exactly
  (`paid × 100 × members ÷ budget`). A budget of 0 gives no percentages and no alerts.
- **Alerts** list every threshold reached and not yet fired, in this order: group 80, group 100,
  then each member in join order, 80 before 100. Showing only the highest one is up to the UI.

Enum values are lower snake case: removal modes `split_between_others`,
`pay_back_through_settlements`, `settled_outside`; settlement statuses `claimed`, `confirmed`,
`rejected`, `force_settled`.

The hash-dependent expected values in `splits.json` were computed with a separate JavaScript
implementation of the rule, not with the Kotlin code under test. To add a case, work the expected
values out by hand (or with an independent implementation), never by copying the engine's output.
