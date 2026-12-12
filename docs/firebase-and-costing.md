# Firebase Usage and Costing

> Figures come from the Firebase pricing page and the owner's session in **Oct 2026**, plus Claude's usage estimates. **Re-verify in the Firebase console and the pricing page before relying on them.** The interactive Blaze calculator was not operated; numbers are from the published quota tables.

## Decision
Use the **Blaze (pay-as-you-go) plan**. It requires a billing card but keeps the same free quotas as Spark; you only pay above them. **Set a budget alert of $1–$5.**

- **Cloud Functions** are not available on the free Spark plan.
- **Cloud Storage** also appears to be Blaze-only now (the pricing table marks it not applicable on Spark; a third-party guide says this changed on 3 Feb 2026). Confirm in the console.
- Functions deployments use Artifact Registry and Cloud Build, which may bill a few cents per month if free allowances are passed.

## What exists (dev project, set up Dec 2026)
| Item | Value |
|---|---|
| Project | `the-trip-tracker-dev` (Google Analytics off) |
| Plan | Blaze, **$5 budget** with 50/90/100% email alerts (alerts only email; they do not stop spending) |
| Firestore | `(default)` database, Standard edition, **`asia-south1` (Mumbai)**, chosen for faster live updates in India; location cannot change |
| Storage | Bucket `the-trip-tracker-dev.firebasestorage.app` in **`us-central1`** (needed for the free 5 GB) |
| Rules | Phase 4 rules: members read their trip; phones write only their own expenses and settlement taps; everything else through Functions. Storage: receipt photos for members, uploads by the payer only |
| Cloud Functions | `createTrip`, `joinTrip`, `setNickname`, `setJoining`, `addCategory`, `removeMember`, `reapproveMember`, `transferAdmin`, `endTrip`, `closeTrip`, `settleLine`, `setBudget`, `resetBudget`; triggers `onExpenseWritten`, `onSettlementWritten` (Node 22, 2nd gen, **`asia-south1`** next to Firestore, max 10 instances); container images kept 1 day |
| Indexes | Collection-group index on `members.uid` (the trip list) |
| Auth | Google sign-in only |
| Android app | `com.thetriptracker.app` with the debug key's SHA-1 and SHA-256 |
| Google Cloud | Drive API on; OAuth consent screen External, **Testing**, owner added as test user, scope `drive.file` (non-sensitive); Maps SDK for Android on with a key restricted to the app and to Maps; the extra unrestricted Maps key Google made was deleted |

The **production** project is created before Phase 9 the same way.

## Services used and free quotas
| Service | Used for | Free quota |
|---|---|---|
| Firestore | Trips, members, expenses, settlements, audit log | 1 GiB stored, 50K reads/day, 20K writes/day, 20K deletes/day, 10 GiB egress/month |
| Cloud Storage | Receipt photos | 5 GB stored and 100 GB downloads/month (for `us-central1`, `us-west1`, `us-east1` buckets) |
| Cloud Functions | Notifications, admin actions, summaries, closing/lock | 2M invocations/month, 400K GB-seconds/month |
| Authentication | Google sign-in | 50K monthly active users |
| Cloud Messaging | Push | Free |

Builds cost nothing: the APK is built locally with Gradle and published as a GitHub release (no EAS or other cloud build service).

Google Drive API (backup) is free at this scale. Google Maps native mobile historically has no charge; re-verify.

## Usage estimate per trip
Assumptions: 5 members, 7-day trip, ~10 expenses/day, half with receipts, audit log loaded only on demand, each person's app loading the trip ~8 times per day.

| Item | Per trip |
|---|---|
| Writes | ~200 total (~30/day), counting each expense plus log entry, settlements, member changes |
| Reads | ~4,000–5,000 per active day (mostly each phone loading ~100 documents when opened) |
| Firestore storage | ~0.2 MB |
| Receipt storage | ~10 MB (~300 KB per compressed photo) |
| Function calls | ~100–200 |

## When billing would start
| Limit | Trips it supports | Bottleneck? |
|---|---|---|
| Firestore reads, 50K/day | ~10 trips active on the same day (20+ with caching tweaks) | **Yes, first limit** |
| Firestore writes, 20K/day | ~600 trips active the same day | No |
| Function calls, 2M/month | Thousands of trips | No |
| Receipt storage, 5 GB | ~500 trips' worth of photos | Eventually, but see below |
| Firestore storage, 1 GiB | ~5,000 trips | No |
| Auth, 50K MAU | 50K users | No |

Daily limits reset each day. For friends-and-personal use the expected bill is **$0**. Overage reads cost very little (about $0.03 per 100K on Google's standard rate, to be re-verified).

**Because Firebase is temporary** (the room is deleted 7 days after close and the permanent copy lives in Drive), storage never accumulates: only live trips occupy Firestore and Storage.

## How to keep reads low
- Don't listen to the audit log or old settlements unless that screen is open.
- Store running totals in a per-trip summary document for cheap loading.
- Use the Firestore offline cache so reopening within ~30 minutes reads only changed documents.
- Compress receipts to ~300 KB before upload.
- Compute totals on the device from already-loaded data.
