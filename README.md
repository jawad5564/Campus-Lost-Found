# Campus Find

> **"Lost something? Let's find it together."**

A modern, secure, native Android **Lost & Found** application built for university students using **Java**, **XML layouts**, **Material Design 3**, and **Firebase**.

---

## Team Information (Update Before Submission)

| Name | Student ID | Contribution |
|------|------------|--------------|
| *Team Member 1* | *ID Here* | *e.g., Auth, Profile, Settings* |
| *Team Member 2* | *ID Here* | *e.g., Reports CRUD, Details, Search* |
| *Team Member 3* | *ID Here* | *e.g., UI/UX, Camera/Gallery, Sensor, Rules* |

Course: **Mobile Application Development Lab (0613-410)**

---

## Features

- **Authentication (FirebaseAuth)** — Register, Sign In, persistent session, Forgot Password reset email, Sign Out, Remember Email (`SharedPreferences`).
- **Home Dashboard** — Personalized greeting, quick search, live Lost / Found / Resolved statistics, category shortcuts, recent reports feed, pull-to-refresh.
- **Explore All Reports** — Real-time Firebase list sorted newest first with live search (title, description, category, location) and Type / Status / Category filter chips.
- **Complete Report CRUD** — Create (`AddReportActivity`), View (`ItemDetailsActivity`), Edit (`EditReportActivity`), Delete (with confirmation `AlertDialog`), Mark as Resolved / Reopen.
- **My Reports** — Personal dashboard showing only the current user's posts with quick View / Edit / Resolve / Delete popup menu.
- **Camera & Gallery Photos** — Capture photos via `FileProvider` + Android Photo Picker, compress JPEGs (`<= ~450 KB`), Base64-encode them, and store report photos in Realtime Database.
- **Shake to Refresh (Accelerometer)** — Uses `SensorManager` + `SensorEventListener` on Home and Explore with cooldown debounce and lifecycle registration.
- **Privacy by Design** — Splits private profiles (`/users/{uid}`) from public-safe info (`/publicUsers/{uid}`). Contact phone/email are only stored on a report when the poster explicitly opts in.
- **Implicit Intents** — `ACTION_DIAL` (call poster), `ACTION_SEND` (share report), `ACTION_SENDTO` (email poster), and `ACTION_VIEW` (external docs link), safely verified before launching.
- **Light & Dark Themes** — Material Design 3 palette with persisted Dark Mode toggle in `SharedPreferences`.
- **Settings & About** — Dark Mode, Shake-to-Refresh toggle, local notification preference, About screen with app version and privacy info.

---

## Screenshots

*Add screenshots of the running app on an Android emulator or physical device before final submission:*

| Splash | Login | Home | Explore |
|--------|-------|------|---------|
| *(add image)* | *(add image)* | *(add image)* | *(add image)* |

| Add Report | Item Details | My Reports | Profile & Settings |
|------------|--------------|------------|--------------------|
| *(add image)* | *(add image)* | *(add image)* | *(add image)* |

---

## Project Structure

```text
app/src/main/java/com/campusfind/app/
├── CampusFindApp.java              # Applies theme & Firebase disk persistence
├── activities/
│   ├── SplashActivity.java         # AndroidX SplashScreen + auth routing
│   ├── LoginActivity.java          # Login, validation, forgot password dialog
│   ├── RegisterActivity.java       # Registration + dual profile creation
│   ├── MainActivity.java           # BottomNav host, FAB, ShakeDetector
│   ├── AddReportActivity.java      # Create report + Camera/Gallery + DatePicker
│   ├── EditReportActivity.java     # Owner-only edit + status + photo replace
│   ├── ItemDetailsActivity.java    # Details, contact intents, share, delete dialog
│   ├── EditProfileActivity.java    # Edit profile & avatar upload
│   ├── SettingsActivity.java       # SharedPreferences toggles & logout
│   └── AboutActivity.java          # Version, team, privacy, ACTION_VIEW link
├── fragments/
│   ├── HomeFragment.java           # Dashboard, stats, categories, recent list
│   ├── ExploreFragment.java        # Search + Lost/Found/Status/Category filters
│   ├── MyReportsFragment.java      # Current user's reports + popup menu CRUD
│   └── ProfileFragment.java        # User info, live report counts, shortcuts
├── adapters/
│   └── ReportAdapter.java          # RecyclerView + ViewHolder + DiffUtil + Glide
├── models/
│   ├── UserModel.java              # Private profile (/users/{uid})
│   ├── PublicUserModel.java        # Public profile (/publicUsers/{uid})
│   └── ReportModel.java            # Report record (/reports/{reportId})
├── repositories/
│   ├── AuthRepository.java         # FirebaseAuth wrapper & error mapping
│   ├── UserRepository.java         # User DB reads/writes + avatar upload
│   └── ReportRepository.java       # Report CRUD, live queries, Base64 photo encoding
└── utils/
    ├── Constants.java              # Nodes, enums, categories, Intent extras
    ├── DateUtils.java              # Date & relative timestamp formatting
    ├── FirebaseUtils.java          # Config check & NetworkCapabilities check
    ├── ImageUtils.java             # FileProvider URI + EXIF + JPEG compression
    ├── IntentUtils.java            # Safe ACTION_DIAL / SEND / SENDTO / VIEW
    ├── PreferenceManager.java      # SharedPreferences wrapper (no secrets)
    ├── ShakeDetector.java          # Accelerometer listener with cooldown
    └── ValidationUtils.java        # Form validation helpers
```

---

## Firebase Setup (Required for Live Backend)

> **Important:** This repository does **not** include a fabricated `google-services.json`. Connect your own Firebase project to enable authentication and database sync. Report photos are stored in Realtime Database; Firebase Storage is still used for profile avatars.

1. Open the [Firebase Console](https://console.firebase.google.com/) and create a new project (e.g., `Campus Find`).
2. Register an Android app with package name **`com.campusfind.app`**.
3. Download **`google-services.json`** and place it inside **`app/google-services.json`**.
   - `app/build.gradle` automatically applies the `com.google.gms.google-services` plugin once `app/google-services.json` exists.
4. In Firebase Console, enable:
   - **Authentication** → Sign-in method → **Email/Password**.
   - **Realtime Database** → Create database → Copy and publish rules from **`database.rules.json`**. The `imageData` rule must allow up to 700,000 characters for Base64 JPEG data.
   - **Storage** → Get Started → Copy and publish rules from **`storage.rules`** (used for profile avatars).
5. Rebuild the project in Android Studio (`Build → Rebuild Project`) or via Gradle.

---

## Build Instructions

### Using Android Studio
1. Open the project folder in Android Studio.
2. Wait for Gradle Sync to finish (uses Gradle 8.13, AGP 8.13.2, `compileSdk 35`, Java 17).
3. Run on an emulator or physical Android device (Android 7.0 / API 24+).

### Using Command Line
```bash
# Run unit tests
./gradlew testDebugUnitTest

# Build debug APK
./gradlew assembleDebug
```
Generated APK path:
```text
app/build/outputs/apk/debug/app-debug.apk
```

---

## Publishing Release `v1.0` on GitHub

1. Initialize Git (if not already done) and push to your public GitHub repository:
   ```bash
   git init
   git add .
   git commit -m "Initial Campus Find Android project"
   git branch -M main
   git remote add origin <YOUR_GITHUB_REPO_URL>
   git push -u origin main
   ```
2. Update the repository URL in your lab report and team table above.
3. On GitHub, go to **Releases → Draft a new release**.
4. Create tag **`v1.0`**, title **Campus Find v1.0**, attach `app/build/outputs/apk/debug/app-debug.apk`, and click **Publish release**.

---

## Security & Privacy Notes

- Passwords and auth tokens are **never** stored in `SharedPreferences` or committed to Git.
- Never commit `.jks` keystores or Firebase Admin SDK service-account JSON files.
- `database.rules.json` enforces ownership, immutable `userId`/`createdAt`, category/status allowlists, and prevents private contact fields from being written unless explicitly permitted.
- Report JPEGs are Base64-encoded into Realtime Database records (up to about 600 KB per image). Profile avatars still use Firebase Storage, whose rules limit uploads to authenticated owners, `image/*` content types, and `< 5 MB`.
