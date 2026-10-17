# Tech Stack

## Decisions
- **Framework:** React Native with **Expo** (managed workflow using **development builds**, not Expo Go, because native Firebase, push, and Google Sign-In are required). Owner chose React Native over Flutter (familiar with JavaScript).
- **Language:** TypeScript (strict).
- **Backend:** **Firebase on the Blaze plan** (owner confirmed Blaze, with a budget alert).
- **Distribution:** Android first (APK / internal testing via EAS Build). iOS later.
- **Testing device:** Android only. iOS unverified until an iPhone is available.
- **Audience:** personal/friends. Google OAuth stays in **Testing** mode (up to 100 test users by email), so no OAuth verification or Play review is needed.

## Libraries
| Need | Choice |
|---|---|
| Firebase | `@react-native-firebase` (auth, firestore, storage, messaging, optionally functions). Native offline persistence; more reliable on mobile than the JS SDK |
| Google Sign-In | `@react-native-google-signin/google-signin` (request Drive `drive.file` scope) |
| Navigation | Expo Router (or React Navigation) |
| State | Zustand and/or React Query, kept light because Firestore listeners already provide live data |
| Maps | `react-native-maps` (Google Maps on Android) |
| Location | `expo-location` |
| Receipts | `expo-image-picker` + `expo-image-manipulator` (compress to ~300 KB) |
| PDF export | `expo-print` (HTML → PDF) + `expo-sharing` |
| Connectivity | `@react-native-community/netinfo` plus Firestore pending-write metadata |
| Drive backup | Google Drive REST API called directly with the Google Sign-In access token (`drive.file` scope) |
| Notifications | FCM via `@react-native-firebase/messaging`; `expo-notifications` for display |
| Money | A custom pure integer-minor-unit module (no floats). See `money-math.md` |
| Icons | `@tabler/icons-react-native` (+ `react-native-svg`), matching the mockups |
| Fonts | `@expo-google-fonts/plus-jakarta-sans` and `@expo-google-fonts/inter` via `expo-font` |
| Unit tests | Vitest for `shared/*` packages; `jest-expo` for the app when app tests begin |
| Monorepo | npm workspaces: `app`, `shared/*` (later `functions`) |
| SDK versions in use | Expo SDK 58, React Native 0.88, React 19.3, TypeScript 6 (as generated Oct 2026) |

## Firebase services
- **Auth:** Google sign-in
- **Firestore:** trips, members, expenses, settlements, categories, audit log, summary
- **Storage:** receipt photos
- **Cloud Functions:** admin actions, summary maintenance, notifications, closing/lock enforcement, room deletion
- **FCM:** push delivery

See `data-model.md` for structure and `firebase-and-costing.md` for quotas and costs.

## Why these choices
- Firestore gives real-time listeners, offline persistence, and offline write queueing out of the box, matching the offline and live-dashboard requirements.
- `@react-native-firebase` has native persistence and is more reliable for push and offline than the web SDK.
- Calling the Drive REST API directly with the sign-in token avoids heavy extra SDKs and keeps the scope to `drive.file`.
- Expo development builds + EAS give cloud builds without needing local native toolchains.

## Environment and setup (deferred)
The owner said "we will set up everything later." Not yet created: Firebase project(s), Google Cloud project, OAuth consent screen, Google Maps API key, EAS project. Plan for **separate dev and production Firebase projects** and a **billing budget alert of $1–$5**.

## Risks to remember
- Closing/closed/removed-member rules must be enforced in **security rules and Cloud Functions**, not only in the UI.
- Offline timestamps: keep both device and server times (see `offline-and-sync.md`).
- Cloud Functions need Blaze; Storage appears to require Blaze as well now (verify in console).
- iOS needs an Apple Developer account ($99/year) and an iPhone to verify.
- Verify OAuth Testing-mode behaviour (token lifetime with the Drive scope) before relying on long-lived background backups.
