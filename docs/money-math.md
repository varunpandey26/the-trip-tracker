# Money Math

All of this must live in **one pure, dependency-free module with unit tests written first**. Every phone must compute identical results from the same data.

## 1. Representation
- Money is stored as **integers in minor units** (paise/cents). Never floats.
- The trip has **one currency**, taken from the creator's region. No conversion. Currencies with zero minor digits are handled via a per-currency decimals value.

## 2. Equal split with deterministic rounding
- For an expense of `amount` split among `n` selected participants: `base = floor(amount / n)`, `remainder = amount mod n`.
- The `remainder` extra minor units are given **one each to `remainder` participants chosen by a fixed deterministic rule derived from the expense ID**, so the extra unit rotates fairly across expenses and every device agrees.
- Example: ₹100.00 (10000 paise) among 3 → 3334 + 3333 + 3333 paise.
- **Exact algorithm (decided Dec 2026, open item 11):**
  1. **Join order:** sort the participants by `joinedAt` (earliest first); equal times are ordered by account ID (`uid`, plain string comparison).
  2. **Hash:** `h` = **FNV-1a 32-bit** of the expense ID's UTF-8 bytes: start with `2166136261`; for each byte, `h = (h XOR byte) × 16777619`, kept to 32 bits (unsigned).
  3. **Start:** `start = h mod n` (with `h` unsigned).
  4. The participants at positions `start, start+1, …` (wrapping round to 0) get one extra unit each, for `remainder` participants.
  - The same steps run in Kotlin (app) and TypeScript (server); both must pass the shared cases in `testdata/money/`.
- Shares always sum exactly to the amount. An amount of zero or less, no participants, or the same participant twice is rejected.

## 3. Definitions (per member, over non-deleted expenses)
- **Paid** = sum of amounts of expenses that member paid.
- **Fair share** = sum of that member's portion of every expense they were included in. (Not total ÷ headcount: selective splits make this differ.)
- **Settlements sent / received** = confirmed settlement amounts only (see `settlements.md`). Pending ones do not count.
- **Net balance** = Paid − Fair share + settlements sent − settlements received.
  - Positive → the member is owed money. Negative → the member owes money.
- The sum of all net balances is always zero.

> The owner confirmed: **net balance drives all owed amounts.** The budget percentage (below) is a separate progress indicator.

## 4. Who pays whom (fewest payments)
- Greedy matching: repeatedly match the member who owes the most with the member who is owed the most, creating a payment for the smaller of the two amounts; repeat until all balances are zero.
- Produces at most **(members − 1)** payments. Not guaranteed to be the absolute minimum, but near-minimal and easy to explain. Owner agreed.
- **Ties (decided Dec 2026, open item 12):** when two people owe the same amount, or are owed the same amount, the one who joined first goes first; equal join times are ordered by account ID. So every phone shows the same list in the same order.
- Each resulting row is a **settlement line**: "B owes A ₹X".

## 5. Settlements and the closing check
- A settlement line is settled only when the person owed confirms **Received** (see `settlements.md`).
- The trip can be closed only when **every net balance is exactly zero** (no rounding tolerance, thanks to integer minor units).

## 6. Edits and deletes after settlements
- Settlements are recorded payments and are never rewritten.
- If an expense is edited or deleted after settlements, balances recompute from the data and the who-pays-whom list changes; someone may become owed or owing again.

## 7. Late joiners
- Not charged for expenses created before they joined; cannot be included in them.
- Their budget share starts counting from when they join (see `budget-and-alerts.md`).

## 8. Removal redistribution
- Choose **"Split between other members"**: for each expense the removed member shared, re-split their portion among the **remaining participants of that same expense** (everyone, if the expense was shared by all).
- Recompute shares with the same deterministic rounding rule among the remaining participants: the **whole expense** is re-split among them (same expense ID, so the same start index), rather than splitting only the removed person's portion.
- If the removed member was the **only** participant of an expense, nobody is left to take it, so that share **stays on them** and shows in who-pays-whom (decided Dec 2026, open item 30).
- Choose **"Already settled, remove!"**: no redistribution; the admin asserts the balance was settled outside the app. The app records the removed member's lines from who-pays-whom as force-settled settlements, so balances still add up to zero.
- If the removed member is **owed** money, the admin picks between "others pay them back through settlements" and "already settled, remove".
- The removed member's own expenses stay in totals and the log.
- Anything left to settle after removal is noted in the closed-trip section.
- **OPEN:** how a removed member who is still owed money confirms "Received" (see `open-items.md`).

## 9. Budget math
See `budget-and-alerts.md`:
- Budget share = estimated budget ÷ current member count (recomputed live on join/removal).
- Person's percentage = **Paid ÷ budget share** (settlements don't affect it).
- Example: budget ₹25,000, 5 members → ₹5,000 share each. If two people paid ₹10,000 each, one paid ₹5,000, and two paid ₹0 → 200%, 200%, 100%, 0%, 0%.

## 10. Required unit tests (write first)
- Even and uneven splits (e.g., 100 among 3, 1 among 3, 0 amounts rejected)
- Selective splits and fair share vs total ÷ headcount
- Late joiner exclusion
- Removal redistribution (3-person expense, all-members expense)
- Net balances sum to zero
- Greedy settlement produces ≤ n−1 lines and zeroes all balances
- Edit/delete after settlement recomputation
- Deterministic results independent of device (same inputs → same output)
