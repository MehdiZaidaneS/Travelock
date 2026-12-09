# Travelock

**Travelock** is an Android location-based travel exploration and social app built with **Kotlin**, **Jetpack Compose**, **Material Design 3**, and **Supabase**. Users explore destinations across Finland, plan routes on an interactive map, verify real-world visits using **QR code scanning, live camera capture, and 50 m GPS proximity checks**, earn location badges, and share verified travel moments with friends.

> **Team — Group 5 (Metropolia UAS):** Osama Aamer · Mehdi Zaidane · Amir Noori · Jesper Holmström

---

## Table of Contents

1. [Core Features](#core-features)
2. [Screenshots](#screenshots)
3. [Architecture & Tech Stack](#architecture--tech-stack)
4. [Project Structure](#project-structure)
5. [Backend, Database & Security (Supabase)](#backend-database--security-supabase)
6. [Generating API Keys & Configuration](#generating-api-keys--configuration)
7. [Building & Running from Source](#building--running-from-source)
8. [Device Sensors & Hardware Integration](#device-sensors--hardware-integration)
9. [Running Tests](#running-tests)
10. [Additional Documentation & Credits](#additional-documentation--credits)

---

## Core Features

- **Authentication & Onboarding:** Email/password registration with email confirmation, password recovery via email OTP code, **Google Sign-In** (Android Credential Manager with cryptographic nonce exchange), and profile setup with bundled preset avatars (`preset:moods_01`–`preset:moods_12`) or custom uploaded photos.
- **Explore & Enrolment:** Browse locations and destinations, search by name, view nearby places using device GPS, and enroll/unenroll in destinations to track planned and completed visits.
- **Verified Visit Flow (QR + Camera + GPS):** Enrol in a destination, scan its QR code via Google Play Services ML Kit Code Scanner, capture a live photo via the system camera, and verify proximity within **50 metres** server-side to unlock the destination and earn location achievements.
- **Interactive Map & Route Planner:** Displays locked and unlocked destinations across Finland in an interactive WebView map, tracks live device location, connects selected destinations into a route, and previews straight-line leg/total distances.
- **Social Feed:** Switch between **Friends & you** (strictly accepted friends and own posts) and **Public Explore**, share photo-backed visits as posts, like and comment on posts, and edit or delete your own posts.
- **Friends & Traveler Discovery:** Dedicated **Friends** view (accessible from the top Profile stat tile) with traveler search, **Suggested travelers** (on both Feed and Friends), incoming/outgoing friend requests, Accept/Decline actions, and guarded friend removal with confirmation.
- **Notifications Inbox:** Server-triggered notifications for post likes, comments (with comment preview), and friend requests, with unread badge synchronization, single/mark-all-as-read persistence, and direct Accept/Decline actions.
- **Profile & Friend Profiles:** View personal stats, unlocked destinations, earned location badges, edit profile details, and inspect accepted friends' real achievements and unlocked destinations (with strict RLS denial for non-friends).
- **Theme Support:** Persistent **System Default**, **Light**, and **Dark** theme modes stored locally via Jetpack DataStore.

### App Navigation Overview

![Where everything lives in the app](docs/diagrams/travelock-app-navigation.jpg)

---

## Screenshots

> Drop app screenshots into `docs/screenshots/` and update the image paths below before final submission.

| Explore & Visits | Map & Route Planner | Feed & Suggestions | Friends & Profile |
| :---: | :---: | :---: | :---: |
| *Add `docs/screenshots/explore.png`* | *Add `docs/screenshots/map.png`* | *Add `docs/screenshots/feed.png`* | *Add `docs/screenshots/friends.png`* |

---

## Architecture & Tech Stack

Travelock follows **MVVM (Model-View-ViewModel)** with **Unidirectional Data Flow (UDF)** in Jetpack Compose. UI screens observe immutable `StateFlow` UI state objects exposed by ViewModels, while repository classes encapsulate all Supabase Postgrest, Auth, and Storage calls.

![Travelock Architecture](docs/diagrams/travelock-architecture.svg)

| Layer / Area | Technology |
| :--- | :--- |
| Language | Kotlin (`2.2.21`) |
| UI Framework | Jetpack Compose (Compose BOM `2026.02.01`), Material Design 3 |
| Architecture | MVVM + `StateFlow` / UDF, Navigation via `TravelockNavGraph` |
| Backend & Database | Supabase (`supabase-kt 3.2.6`: Postgrest, Auth, Storage) + Ktor Android client |
| Image Loading | Coil (`io.coil-kt:coil-compose:2.7.0`) |
| Local Persistence | Jetpack DataStore Preferences (`ThemeMode`, visit checkpoints) |
| Sensors & Hardware | Android `LocationManager` (GPS), System Camera + `FileProvider`, Google ML Kit Code Scanner (`play-services-code-scanner`) |
| Authentication | Supabase Auth + Android Credential Manager (`androidx.credentials`, Google Identity) |
| Android SDK | `minSdk 24` · `compileSdk 37` · `targetSdk 37` · Java 11 (with core library desugaring) |

---

## Project Structure

```text
Travelock/
├── app/src/main/java/com/example/travelock/
│   ├── MainActivity.kt                  # Entry point, Edge-to-Edge, Theme & Location setup
│   ├── TravelockApplication.kt          # Application class (DataStore initialization)
│   ├── navigation/
│   │   └── TravelockNavGraph.kt         # Root authenticated/unauthenticated routing & Scaffold
│   ├── data/
│   │   ├── SupabaseProvider.kt          # Lazy SupabaseClient (Postgrest, Auth, Storage)
│   │   ├── auth/                        # Nonce, password policy, recovery links, session refresh
│   │   ├── camera/                      # VisitPhotoFileProvider & temporary JPEG handling
│   │   ├── location/                    # DeviceLocationProvider & NearbyDestinationsCoordinator
│   │   ├── qr/                          # GoogleQrCodeScanner (ML Kit + Play Services module install)
│   │   ├── route/                       # RoutePlanner (stop ordering & straight-line distances)
│   │   ├── visit/                       # VisitCompletionCoordinator (upload + 50 m verify)
│   │   ├── model/                       # @Serializable domain models matching Supabase schema
│   │   └── repository/                  # Live Supabase repositories & details-composition repos
│   ├── ui/
│   │   ├── auth/                        # Landing, Login, Register, Recovery, Profile Setup
│   │   ├── components/                  # Reusable cards, TopAppBar, BottomNavBar, SearchBar, Avatars
│   │   ├── screens/                     # main (Explore), map, feed, friends, notifications, profile
│   │   ├── share/                       # Visit-to-post photo sharing flow
│   │   ├── visit/                       # VisitFlowHost, VisitFlowController, QR/Camera/GPS UI
│   │   ├── theme/                       # Material 3 Light/Dark color schemes, typography, shapes
│   │   └── viewmodel/                   # Auth, Feed, Friends, FriendProfile, Location, Notification, Profile, Theme
│   └── util/                            # DataStoreManager, DistanceCalculator
├── supabase/
│   ├── migrations/                      # 24 ordered SQL migrations (tables, RPCs, triggers, RLS)
│   └── README.md                        # Supabase starter notes
└── docs/
    ├── diagrams/                        # Architecture, DB schema, and visit-flow diagrams
    ├── backend-frontend-guide.md        # Detailed repository & API reference
    ├── visit-flow.md                    # End-to-end visit verification & sharing specification
    └── avatar-credits.md                # Bundled avatar artwork licensing
```

---

## Backend, Database & Security (Supabase)

All application data lives in **Supabase PostgreSQL** with **Row-Level Security (RLS)** enabled across every user table and private **Supabase Storage** buckets (`profile-photos`, `visit-photos`, `post-photos`).

![Database Schema](docs/diagrams/travelock-database-schema.png)

### Key Database Components (`supabase/migrations/`)

- **Catalogue:** `locations`, `destinations` (publicly readable; client writes blocked).
- **Profiles & Discovery:** `profiles`, plus `security definer` RPCs `search_profiles`, `get_profile_summary`, `get_suggested_profiles`, and `set_my_profile_photo`.
- **Enrolments, Visits & Unlocks:** `user_enrolments`, `visit_attempts`, `user_unlocks`, `user_achievements`, enforced via server RPCs (`start_visit`, `complete_visit`, `cancel_visit`, `refresh_my_achievements`, `get_my_location_progress`).
- **Social & Friendships:** `friendships`, `posts`, `post_likes`, `comments`, with RPCs `send_friend_request`, `respond_to_friend_request`, `get_my_friends`, `remove_friend`, and `get_friend_travel_profile` (returns `42501` for non-friends).
- **Notifications:** `notifications` table populated and cleaned up automatically by database triggers on `post_likes`, `comments`, and `friendships`, plus `get_unread_notification_count()`.

---

## Generating API Keys & Configuration

Travelock reads its runtime configuration from the git-ignored **`local.properties`** file in the project root, injected into `BuildConfig` by [`app/build.gradle.kts`](app/build.gradle.kts).

> **Important:** Never commit `local.properties` or any Supabase `service_role` / secret keys to Git. Only use the **publishable (anon) key** — database security is enforced via Supabase RLS.

### 1. Generate Supabase Keys
1. Open [Supabase Dashboard](https://supabase.com/dashboard) and create (or open) your Travelock project.
2. Go to **Project Settings → API** (or **Data API / API Keys**).
3. Copy:
   - **Project URL** → `SUPABASE_URL`
   - **Publishable / `anon` public key** → `SUPABASE_PUBLISHABLE_KEY`
4. *(If setting up a fresh Supabase project)*:
   - Run all SQL files in `supabase/migrations/` in chronological filename order (`20261105000000_...` through `20261209000000_suggested_profiles.sql`) in **SQL Editor**.
   - Under **Authentication → Providers**, enable **Email** (with *Confirm email* enabled) and **Google** (with nonce checks enabled).
   - Under **Authentication → Email Templates → Reset Password**, include `{{ .Token }}` so users receive the 6-digit recovery code used by the in-app reset screen.

### 2. Generate Google OAuth Web Client ID (for Google Sign-In)
1. Open [Google Cloud Console](https://console.cloud.google.com/) → **APIs & Services → Credentials**.
2. Create an **OAuth 2.0 Client ID** of type **Web application** (also add an Android OAuth client for your debug/release SHA-1 fingerprint if needed for Credential Manager).
3. Copy the **Web Client ID** (ends in `.apps.googleusercontent.com`) → `GOOGLE_WEB_CLIENT_ID`.
4. Add this same Web Client ID to **Supabase Dashboard → Authentication → Providers → Google**.

### 3. Add Keys to `local.properties`
Open (or create) `local.properties` in the **root directory** of the repository, keeping Android Studio's `sdk.dir` line:

```properties
sdk.dir=C\:\\Users\\<your-user>\\AppData\\Local\\Android\\Sdk
SUPABASE_URL=https://<your-project-ref>.supabase.co
SUPABASE_PUBLISHABLE_KEY=<your-supabase-publishable-key>
GOOGLE_WEB_CLIENT_ID=<your-google-web-client-id>.apps.googleusercontent.com
```

If `SUPABASE_URL` or `SUPABASE_PUBLISHABLE_KEY` is missing, the app will fail fast on startup with a reminder to populate `local.properties` and rebuild.

---

## Building & Running from Source

### Prerequisites
- **Android Studio** (Meerkat / Narwhal or newer with Android Gradle Plugin `9.4.1` support)
- **JDK 11** or newer
- **Android SDK 37** (minimum device/emulator API level: **24 / Android 7.0**)
- **Google Play Services** on the test device or emulator (required for Google Sign-In and ML Kit QR Code Scanner)

### Option A — Android Studio
1. Clone the repository:
   ```bash
   git clone https://github.com/MehdiZaidaneS/Travelock.git
   cd Travelock
   ```
2. Add the required keys to `local.properties` (see [Generating API Keys & Configuration](#generating-api-keys--configuration)).
3. Open the folder in Android Studio and wait for **Gradle Sync** to finish.
4. Select a physical Android device (USB debugging enabled) or an emulator with Google Play Services and click **Run (`app`)**.

### Option B — Command Line (Gradle)
On Windows (PowerShell / CMD):
```powershell
.\gradlew.bat :app:assembleDebug
```
On macOS / Linux:
```bash
./gradlew :app:assembleDebug
```
The debug APK is generated at `app/build/outputs/apk/debug/app-debug.apk`.

---

## Device Sensors & Hardware Integration

![Visit Verification Flow](docs/diagrams/travelock-visit-flow.svg)

Travelock uses three on-device hardware/sensor capabilities (no external Bluetooth hardware is required):

1. **GPS / Location Services (`DeviceLocationProvider.kt`)**
   - **Permissions:** `ACCESS_FINE_LOCATION` and `ACCESS_COARSE_LOCATION` (declared in [`AndroidManifest.xml`](app/src/main/AndroidManifest.xml) and requested at runtime).
   - **Usage:** Approximate or fine location powers nearby destination sorting and live user position on the Map; **precise location** is required during visit verification, where Supabase's `complete_visit` RPC verifies the user is within **50 metres** of the destination coordinates.
   - **Testing on an Emulator:** Open Emulator **Extended Controls (`...`) → Location**, set coordinates matching a destination in the `destinations` table, and click **Set Location**.
2. **Device Camera (`VisitPhotoFileProvider`, `VisitCameraButton.kt`)**
   - **Usage:** Captures a fresh live JPEG photo (max 10 MiB, no gallery selection) during visit verification and uploads it to the private `visit-photos` Storage bucket. Temporary capture files are exposed securely via `FileProvider` (`${applicationId}.visitphotos`).
   - **Testing on an Emulator:** Ensure the AVD's **Back Camera** is set to *VirtualScene* or *Emulated* in Android Studio Device Manager.
3. **QR Code Scanner (`GoogleQrCodeScanner` / `QrCodeScanner.kt`)**
   - **Usage:** Uses Google Play Services **ML Kit Code Scanner** (`GmsBarcodeScanning`) with auto-zoom enabled and `FORMAT_QR_CODE`. On sideloaded builds where the scanner module isn't preloaded, `GoogleQrCodeScanner` automatically requests installation via Google Play Services `ModuleInstall` before the first scan.
   - **Testing:** Generate a QR code containing the exact `qr_code` string of a row in `public.destinations` and scan it from the app's **Verify visit** sheet.

---

## Running Tests

- **Local Unit Tests** (runs on JVM without a device):
  ```powershell
  .\gradlew.bat :app:testDebugUnitTest
  ```
- **Compile Check:**
  ```powershell
  .\gradlew.bat :app:compileDebugKotlin
  ```
- **Instrumented & Supabase Integration Tests** (requires a connected device/emulator and test account arguments configured in Gradle):
  ```powershell
  .\gradlew.bat :app:connectedDebugAndroidTest
  ```

---

## Additional Documentation & Credits

- **[Backend-to-Frontend Guide](docs/backend-frontend-guide.md):** Detailed documentation of repositories, auth policies, profile photos, routes, and social APIs.
- **[Visit Flow Specification](docs/visit-flow.md):** Step-by-step visit verification, checkpoint persistence, cancellation cleanup, and post sharing behavior.
- **[Avatar Artwork Credits](docs/avatar-credits.md):** Bundled preset avatars (`avatar_moods_01.png`–`avatar_moods_12.png`) are from **Moods by DiceBear**, dedicated to the public domain under **CC0 1.0**.
