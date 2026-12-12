# Tech Stack

> Decided Dec 2026. Replaces the earlier React Native / Expo stack (see `decisions-log.md`, Phase 15).
> The approach follows the owner's working Kotlin app ("thenummus"), adapted for a **shared, live group app**.

## Decisions
- **Platform:** **Android only**, native. iOS is out of scope (it would need a rewrite, or Kotlin Multiplatform later).
- **Language and UI:** **Kotlin** + **Jetpack Compose** + **Material 3**.
- **SDK levels:** `minSdk 26` (Android 8.0), `compileSdk 36`, `targetSdk 36`, JVM target 17.
- **Build:** Gradle with Kotlin DSL and a version catalog (`gradle/libs.versions.toml`); one app module `:app`.
- **Package name:** `com.thetriptracker.app` (cannot change once released).
- **Backend:** **Firebase on the Blaze plan** with a budget alert. Needed because the trip is shared and live: Firestore syncs every phone instantly, works offline, and the server enforces the rules.
- **Data on the phone:** the Firestore offline cache for live trips, plus **JSON files** (the thenummus `JsonFileStore` design) for everything that is not live.
- **Permanent copy:** each member's **Google Drive**, scope `drive.file` (a visible folder per trip).
- **Cloud Functions:** **TypeScript** on Node (Cloud Functions has no Kotlin option).
- **Distribution:** signed release APK built with Gradle, published as a **GitHub release**; the app **updates itself** from those releases. No Play Store, no EAS.
- **Audience:** personal/friends. Google OAuth stays in **Testing** mode (up to 100 test users by email).

## Why native Kotlin
- Smoother, native performance; no JavaScript layer.
- Much smaller app. The owner's Kotlin app is about 4 MB. This app adds Firebase (Firestore is the largest part), Maps and Location, so **expect roughly 8 to 12 MB** after shrinking. A React Native build is usually 30 MB or more.
- Simple builds: `gradlew assembleRelease`, no cloud build service or development builds.

## How the data is split
| Data | Where it lives | Why |
|---|---|---|
| Live trips (active and closing) | **Firestore**, read through its offline cache | Live updates on every phone, offline queueing, server-enforced rules |
| Receipt photos of live trips | **Firebase Storage** | Shared with the group; deleted with the trip room |
| Closed and restored trips, removed-member snapshots | **JSON files** on the phone | Firebase room is deleted after the 7-day lock; the phone keeps a read-only copy |
| Per-phone settings, backup status, widget data, update check | **JSON files** on the phone (never synced) | Simple, crash-safe, no database library |
| Permanent record | **Google Drive** (`trip.json` + `receipts/` per trip) | Survives Firebase deletion; restorable |

The trip JSON on the phone uses the **same format** as `trip.json` in Drive, so one reader serves both restored and locally kept trips.

## Libraries
Start from the thenummus version catalog (newer stable versions are fine; keep them matched) and add Firebase, Maps and Location.

| Need | Choice |
|---|---|
| UI | Jetpack Compose (BOM) + Material 3 |
| Navigation | Navigation Compose; custom bottom bar with the raised orange Add button |
| State per screen | Lifecycle ViewModel + `collectAsStateWithLifecycle` |
| Dependency injection | Hilt (with KSP) |
| Async | Kotlin Coroutines + Flow (`kotlinx-coroutines-play-services` to await Firebase tasks) |
| Firebase | Firebase Android BoM **34.x** (BoM 35 needs Kotlin 2.4; move up with Kotlin): `firebase-auth`, `firebase-firestore`, `firebase-storage`, `firebase-messaging`, `firebase-functions` (callable admin actions) |
| Google sign-in | **Credential Manager** (`androidx.credentials` + `googleid`) → Google ID token → Firebase Auth |
| Drive access | Google **authorization API** (`play-services-auth`), scope `drive.file`; Drive REST API v3 with plain HTTP |
| JSON | kotlinx.serialization (local files, Drive backup, HTTP) |
| HTTP | Plain `HttpURLConnection` (Drive, GitHub releases); no Retrofit/OkHttp |
| Background work | WorkManager + `hilt-work` (Drive backups, retries, reminders) |
| Maps | **Maps Compose** (`maps-compose`, Google Maps SDK for Android) |
| Location | Fused Location Provider (`play-services-location`) |
| Receipts | System photo picker and camera via Activity Result APIs; downscale and JPEG-compress to ~300 KB with Android's `Bitmap` tools. No image library, no storage permission |
| Connectivity | `ConnectivityManager` network callback + Firestore pending-write metadata |
| Notifications | FCM (`firebase-messaging`), shown with `NotificationCompat` and notification channels |
| PDF export | Android's built-in `PdfDocument`; shared with the system share sheet |
| Charts | Drawn with Compose `Canvas`; no chart library |
| Home-screen widget | Jetpack **Glance** (`glance-appwidget`) |
| Self-update | GitHub releases API + `PackageInstaller` session |
| Icons | **Tabler-style** icons (24px grid, 2px round stroke, as in the mockups) built as Compose `ImageVector`s in `ui/theme/TripIcons.kt`, only the ones used (the thenummus approach) |
| Fonts | Plus Jakarta Sans and Inter bundled in `res/font` (OFL; licences kept in `docs/licenses/`); tabular figures via the `tnum` font feature. Plus Jakarta Sans copied from thenummus; Inter v4.1 `InterVariable.ttf` from the official `rsms/inter` repo (about 860 KB) |
| Money | Pure Kotlin module in `domain/money`, `Long` minor units, no floats. See `money-math.md` |
| App tests | JUnit 4 + `kotlinx-coroutines-test` |
| Rules and Functions tests | Firebase emulator suite with `@firebase/rules-unit-testing` (TypeScript) |

**Not used:** Room/SQLite, chart libraries, image-loading libraries, analytics or tracking SDKs, app lock, AI features.

## App structure
```
app/src/main/java/com/thetriptracker/app/
  MainActivity.kt            single activity, hosts Compose
  TripTrackerApplication.kt  @HiltAndroidApp; WorkManager config
  domain/                    plain Kotlin, NO Android imports
    money/                   the money engine (splits, balances, who-pays-whom, budget)
    model/                   domain models
  data/
    DataModule.kt            Hilt singletons
    firestore/               live trip repository (listeners, writes, callable functions)
    json/                    JsonFileStore, FileFormats.kt, Mappers.kt
    drive/                   Drive API, backup and restore
    location/  receipts/  update/
  ui/
    theme/                   Color.kt, Type.kt, Theme.kt (from brand.md)
    components/              shared composables
    <feature>/               <Feature>Screen.kt, <Feature>ViewModel.kt, <Feature>Ui.kt
  work/                      WorkManager workers
  widget/                    Glance widget
app/src/test/java/...        unit tests
```
- `domain` has **no Android code**, so every rule is tested on the JVM.
- The UI never touches Firestore or files directly; it goes through repositories.
- A `java.time.Clock` and an ID generator are injected wherever time or new IDs matter, so tests are fixed.

## Local JSON files (PROPOSED)
All follow the thenummus rules: one JSON object per file, `schemaVersion` (newer versions refused, unknown fields ignored, new fields added with defaults), crash-safe write (temp file, fsync, atomic rename), money as `Long` minor units, timestamps as epoch millis, IDs as strings.

| File | Contents | Synced |
|---|---|---|
| `device.json` | Theme (System / Light / Dark), notification toggles, other per-phone settings | Never |
| `backup-state.json` | Per trip: last Drive backup time, pending receipt uploads, Drive folder IDs | Never |
| `trips/<tripId>.json` | Closed, restored, or removed-member trip; same format as Drive `trip.json` | Copied to/from Drive |
| `widget.json` | Small summary of the active trip for the widget | Never |
| `outbox/<tripId>.json` | My expense changes not yet confirmed, and refused ones until dismissed | Never |
| `updates.json` | Last update check and the latest release found | Never |

## Server side
- **Firestore and Storage security rules** enforce ownership, trip state, roles and late-joiner rules (see `data-model.md`).
- **Cloud Functions (TypeScript)**: join validation, admin actions, summary document, notifications, budget alerts, closing checks, 7-day lock and room deletion, backup reminders.
- **The money math exists twice:** Kotlin in the app and TypeScript in Functions (the server needs it for the "all balances zero" close check and budget alerts). Both must pass the **same shared test cases**: JSON files in `testdata/money/` listing inputs and expected outputs, read by the Kotlin tests and the TypeScript tests. A change to the money rules is not done until both pass.

## Repo layout
```
CLAUDE.md
docs/
settings.gradle.kts  build.gradle.kts  gradle/  gradlew   Android project root
app/                 the Android app module (Kotlin)
functions/           Cloud Functions (TypeScript, its own package.json)
firebase/            firestore.rules, storage.rules, indexes, emulator tests
testdata/money/      shared money test cases (Kotlin and TypeScript)
```

## Build, signing and release
- `local.properties` (never committed) holds `google.webClientId` (the **Web** OAuth client ID Credential Manager needs; it is also in `google-services.json` as the `client_type: 3` client), `maps.apiKey`, and the release signing details.
- `google-services.json` is never committed; each developer machine downloads it from **Firebase → Project settings → Your apps** (download it again after adding fingerprints, so it contains the OAuth clients) into `app/`.
- Firebase CLI config is committed: `.firebaserc` (project alias `dev` = `the-trip-tracker-dev`) and `firebase.json` (rules paths and emulator ports: Auth 9099, Firestore 8080, Storage 9199, Functions 5001, UI 4000). Start the emulators with `firebase emulators:start --only auth,firestore,storage` (Functions joins once `functions/` exists in Phase 4). On Windows PowerShell, call `npm.cmd` / `firebase.cmd` if script running is blocked.
- The **release key** lives outside the repo and is **backed up**: without it no update can install over existing installs.
- Release builds use R8 (`isMinifyEnabled`, `isShrinkResources`); always test the release APK on the phone.
- Releasing: raise `versionCode` and `versionName`, run tests, `gradlew assembleRelease`, publish a GitHub release tagged `vX.Y.Z` with short notes and the APK attached.
- **Self-update:** the app checks the latest GitHub release at most about every 20 hours, downloads the APK (GitHub URLs only), checks it is the same package signed with the same certificate, and installs through `PackageInstaller` (Android shows its own confirmation). The releases must be readable without a token, so the APKs must be in a **public** repo (see `open-items.md`).

## Environment and setup
The dev project and its Google Cloud setup exist (see `firebase-and-costing.md`, "What exists"). Not yet created: the production project and the release signing key. Claude guides the owner **step by step**; the owner performs each step. Tools on the Windows machine: Android Studio (includes the JDK, emulator and `adb`), Git, Node LTS (for the Firebase CLI and Functions), Firebase CLI.

## Limitations and risks
- **Android only.** iOS would need a rewrite.
- **Money math in two languages**; kept in step by the shared test cases.
- **App size grows** past the owner's 4 MB app because of Firebase, Maps and Location.
- Closing/closed/removed-member rules must be enforced in **security rules and Cloud Functions**, not only in the UI.
- Offline timestamps: keep both device and server times (see `offline-and-sync.md`).
- Cloud Functions and Storage need Blaze (verify Storage in the console).
- Verify OAuth Testing-mode behaviour (token lifetime with the Drive scope) before relying on background backups.
- Friends must allow "install unknown apps" once to install the APK and its updates.
- The Firebase CLI warns it will need **Java 25+** from firebase-tools 16 (this PC has Java 21). Install a newer JDK before upgrading the CLI to version 16.
