# Notifications

Push notifications use **Firebase Cloud Messaging (FCM)** via `firebase-messaging` (Android), displayed with `NotificationCompat` on notification channels. Android 13+ needs the notification permission. Notifications are sent by **Cloud Functions** reacting to trip data changes. Device tokens are stored per user.

## Events and recipients
| Event | Who receives a push |
|---|---|
| New expense | **Only the people included in the split**, showing their share (e.g., "Chirag added ₹3,200 for Fuel. Your share is ₹640."). Everyone else sees it in the in-app activity feed **without** a push. |
| Expense edited or deleted | Members affected by the change |
| "I've paid" request | The person owed (the receiver) |
| Received / Not received result | The payer |
| Force-settle | The people involved in that debt |
| Member joined | Trip members |
| Member removed | Trip members (and the removed member) |
| Admin transferred | Trip members |
| Trip ended (closing starts) | All members, with a prompt to **sync to Google Drive now** |
| Trip closed | All members, with a prompt to **sync to Google Drive now** |
| Backup reminders | Members who have **not** backed up: when closing starts, when closed, and again on **day 3** and **day 6** of the 7-day lock |
| Budget alerts | Group 80%/100% → everyone. Personal 80%/100% → only that person |

The owner confirmed **no other events** should be added.

## Budget alert behaviour
- Each threshold (80%, 100%) fires **once** per scope (group, or per person).
- If the admin edits or resets the budget, thresholds **re-arm**.
- De-duplicate server-side so retries never double-send.

## Backup reminder wording (guidance)
"Sync your trip to Google Drive now, or your trip data will be removed in N days." Backups include receipt photos.

## Copy style
Plain, friendly, no exclamation marks on system copy, sentence case (see `brand.md`).
