# The Trip Tracker — Documentation Index

This folder is the complete specification of **The Trip Tracker**, captured from a detailed discussion between the owner and Claude (Oct 2026). If the original chat is lost, everything needed to continue is here.

**Status:** specification complete; open items remain (see `open-items.md`). In Dec 2026 the stack changed to **native Android (Kotlin + Jetpack Compose)** with Firebase; Phase 0 (Foundations) restarts on that stack. The old Expo shell is still in the repo until its removal is confirmed. See `tech-stack.md` and `development-plan.md`.

## How to read these docs

- Statements written as rules ("must", "is", "never") are **decided** by the owner.
- Anything marked **PROPOSED** was suggested by Claude and not explicitly confirmed. Treat it as a default, not a decision.
- Anything marked **OPEN** is undecided and listed in `open-items.md`. Ask the owner; do not guess.
- `decisions-log.md` records the history of decisions, including ideas that were **superseded**. When two docs seem to conflict, the decisions log shows which one is newer.

## Files

| File | What it covers |
|---|---|
| `product-overview.md` | What the app is, who it is for, scope, platforms, core flow |
| `trip-lifecycle.md` | Trip states (active / closing / closed), creating, joining, members, roles, removal, admin transfer, closing, Firebase deletion |
| `expenses-and-splits.md` | Adding expenses, categories, split rules, editing, deleting, audit log |
| `money-math.md` | Integer money, rounding, fair share, net balance, who-pays-whom algorithm, removal redistribution, formulas |
| `settlements.md` | The "I've paid" / "Received" flow, rejection and retry, force-settle, closing check |
| `budget-and-alerts.md` | Estimated budget, per-person share, percentages, 80%/100% alerts, budget editing and reset |
| `offline-and-sync.md` | What works offline, queueing, sync indicator, closing sync gate, receipts, timestamps |
| `location.md` | Automatic location capture, missing GPS, permission denied, the location-off banner, map view |
| `notifications.md` | Every push notification, who gets it, alert de-duplication, backup reminders |
| `drive-backup-and-restore.md` | Google Drive backup, folder layout, JSON contents, restore, mandatory Drive access |
| `data-model.md` | PROPOSED Firestore structure, security rules intent, Cloud Functions, summary documents |
| `tech-stack.md` | Frameworks, libraries, distribution, why each was chosen |
| `firebase-and-costing.md` | Firebase services used, free quotas, usage estimates, when billing starts |
| `brand.md` | Name, logo, colours, typography, voice, category colours, shape language |
| `ui-screens.md` | Every screen, designed and not yet designed, with behaviour |
| `development-plan.md` | End-to-end build plan: Phases 0–9, git workflow, definition of done, open items per phase, progress checklist |
| `decisions-log.md` | Chronological record of decisions and superseded ideas |
| `open-items.md` | Everything still undecided, with recommendations |

## Glossary

- **Trip / trip room:** one shared trip, live in Firebase while active.
- **Creator:** the person who created the trip. Initially the only **admin**.
- **Admin:** holds all creator rights (remove members, end/close trip, edit budget, transfer admin, force-settle). Exactly one admin at a time; transferring admin removes the previous admin's extra rights.
- **Member:** anyone currently in the trip, including the admin.
- **Removed member:** someone the admin removed. Keeps a snapshot copy up to the moment of removal.
- **Trip code:** 6-character alphanumeric join code, displayed as three pairs (`xx-xx-xx`, owner's format).
- **Fair share:** the sum of a person's portion of every expense they were included in.
- **Paid:** the sum of expenses that person paid.
- **Net balance:** Paid − Fair share + confirmed settlements sent − confirmed settlements received. Positive = owed money, negative = owes money.
- **Budget share:** estimated budget ÷ current member count.
- **Settlement line:** one "B owes A ₹X" row from the who-pays-whom list.
- **Active / Closing / Closed:** the three trip states (see `trip-lifecycle.md`).
- **7-day lock:** the period after a trip is closed during which members must back up before the Firebase room is deleted.
- **Minor units:** the smallest currency unit (paise, cents). All money is integers in minor units.
