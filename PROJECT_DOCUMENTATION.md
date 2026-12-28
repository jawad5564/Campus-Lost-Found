# Campus Find — Project Documentation

> **Tagline:** *"Lost something? Let's find it together."*  
> **Application ID:** `com.campusfind.app`  
> **Course:** Mobile Application Development Lab (0613-410)  
> **Tech Stack:** Android Studio · Java 17 · XML Layouts · Material Design 3 · Firebase

---

## 1. Project Overview

**Campus Find** is a native Android Lost & Found application designed for university campuses. It enables students to register securely, report lost belongings or found items with photos and location metadata, search and filter live campus reports, share items across apps, and contact posters while respecting student privacy.

---

## 2. Problem Statement

On university campuses, misplaced items (ID cards, wallets, keys, books, bags, electronics) are commonly reported in scattered chat groups, notice boards, or word of mouth. Messages quickly get buried, outdated posts are rarely marked resolved, and students often expose their personal phone numbers publicly in group chats. Campus Find centralizes Lost & Found reporting into a structured, searchable, real-time mobile platform with owner-controlled resolution and opt-in contact sharing.

---

## 3. Objectives

1. Provide a single, structured campus platform to post and browse Lost & Found reports.
2. Synchronize reports in real time across devices using Firebase Realtime Database.
3. Enforce authentication and ownership checks both in the UI and via server-side Firebase security rules.
4. Protect student privacy by separating private profile data from public report metadata and making contact info opt-in.
5. Fulfill all 12 mandatory Mobile Application Development Lab requirements using clean, viva-friendly Java architecture.
6. Deliver a responsive, accessible Material Design 3 interface supporting both Light and Dark themes.

---

## 4. Implemented Features & Screen Map

| # | Screen | Java Class | XML Layout | Purpose |
|---|--------|------------|------------|---------|
| 1 | Splash | `SplashActivity.java` | `activity_splash.xml` | AndroidX SplashScreen + routes logged-in users to `MainActivity`, others to `LoginActivity` |
| 2 | Login | `LoginActivity.java` | `activity_login.xml` | Email/password login, validation, Remember Email (`SharedPreferences`), Forgot Password dialog |
| 3 | Register | `RegisterActivity.java` | `activity_register.xml` | Account creation + writes private & public profiles; honest disclaimer that university name is self-reported |
| 4 | Home Dashboard | `HomeFragment.java` | `fragment_home.xml` | Greeting, avatar, search bar, live Lost/Found/Resolved stats, categories, recent list, pull/shake refresh |
| 5 | Explore All | `ExploreFragment.java` | `fragment_explore.xml` | Live search + Type / Status / Category filter chips, sorted newest first |
| 6 | Add Report | `AddReportActivity.java` | `activity_add_report.xml` + `activity_report_form.xml` | Create Lost/Found report with camera/gallery photo, MaterialDatePicker, validation, duplicate-tap guard |
| 7 | Item Details | `ItemDetailsActivity.java` | `activity_item_details.xml` | Hero image, badges, details, opt-in contact (`ACTION_DIAL`, email), `ACTION_SEND` share, owner-only Resolve/Edit/Delete |
| 8 | Edit Report | `EditReportActivity.java` | `activity_edit_report.xml` + `activity_report_form.xml` | Owner-only editing of all fields, photo replacement/removal, status toggle (`ACTIVE`/`RESOLVED`) |
| 9 | My Reports | `MyReportsFragment.java` | `fragment_my_reports.xml` | Filterable list of current user's reports with PopupMenu (View, Edit, Mark Resolved, Delete) |
| 10 | Profile | `ProfileFragment.java` | `fragment_profile.xml` | User details, live total/resolved counters, avatar, Edit Profile / Settings / Logout actions |
| 11 | Edit Profile | `EditProfileActivity.java` | `activity_edit_profile.xml` | Update full name, university, phone, and profile photo via camera/gallery |
| 12 | Settings | `SettingsActivity.java` | `activity_settings.xml` | Dark mode, shake-to-refresh, local notification preference (`SharedPreferences`), About & Docs (`ACTION_VIEW`) |
| 13 | About | `AboutActivity.java` | `activity_about.xml` | App name, version, description, team placeholder, privacy summary, tech list, docs link |

---

## 5. Architecture

Campus Find uses a clean **Activity/Fragment + Repository** layered architecture:

```mermaid
flowchart TD
    UI["Activities & Fragments (XML + ViewBinding)"] --> Repo["Repositories (AuthRepository, UserRepository, ReportRepository)"]
    UI --> Utils["Utils (Validation, ImageUtils, ShakeDetector, PreferenceManager, IntentUtils)"]
    Repo --> Models["Java Models (UserModel, PublicUserModel, ReportModel)"]
    Repo --> Firebase["Firebase (Auth, Realtime Database, Storage)"]
```

- **UI Layer** handles rendering, user input, dialogs, Snackbars/Toasts, and lifecycle-aware listener registration.
- **Repository Layer** isolates Firebase SDK calls, maps errors to friendly messages, and compresses/Base64-encodes report images on a background thread (`ExecutorService`).
- **Model Layer** contains POJOs with required empty constructors and getters/setters for Firebase serialization.
- **Utility Layer** provides reusable helpers for validation, dates, preferences, accelerometer detection, safe implicit Intents, and image processing.

---

## 6. Firebase Database & Storage Structure

### Realtime Database (`database.rules.json`)

```json
{
  "users": {
    "{uid}": {
      "userId": "string (== uid)",
      "fullName": "string (2..100)",
      "university": "string (2..120)",
      "email": "string (<=150)",
      "phone": "string (<=25)",
      "profileImageUrl": "string (<=1000)",
      "createdAt": "number (immutable)"
    }
  },
  "publicUsers": {
    "{uid}": {
      "userId": "string (== uid)",
      "fullName": "string (2..100)",
      "university": "string (2..120)",
      "profileImageUrl": "string (<=1000)"
    }
  },
  "reports": {
    "{reportId}": {
      "reportId": "string (== key)",
      "userId": "string (== auth.uid, immutable)",
      "posterName": "string",
      "title": "string (3..100)",
      "description": "string (10..1500)",
      "category": "Electronics | ID Cards | Bags | Books | Keys | Wallets | Clothing | Others",
      "reportType": "LOST | FOUND",
      "location": "string (2..150)",
      "eventDate": "number (> 0)",
      "imageData": "Base64 JPEG data URI (<=700000 characters)",
      "imageUrl": "legacy Firebase Storage URL (<=1000)",
      "status": "ACTIVE | RESOLVED",
      "contactPreference": "NONE | PHONE | EMAIL | BOTH",
      "contactPhone": "string (empty unless PHONE/BOTH)",
      "contactEmail": "string (empty unless EMAIL/BOTH)",
      "createdAt": "number (immutable)",
      "updatedAt": "number (>= createdAt)"
    }
  }
}
```

Indexes configured on `/reports`: `userId`, `createdAt`, `category`, `reportType`, `status`.

### Firebase Storage (`storage.rules`)

- `profile_images/{userId}/avatar.jpg` — Authenticated read; owner-only write; `< 5 MB`; `image/*`.
- Older reports may still reference images stored under `report_images/`; newly created report photos are stored in Realtime Database.

---

## 7. Components Used, Alternatives, and Justifications

| Component Used | Role in Campus Find | Alternatives Considered | Why Chosen |
|----------------|---------------------|-------------------------|------------|
| **Java 17 + XML Layouts** | Core language and declarative UI layouts | Kotlin + Jetpack Compose | Matches course lab requirement; widely understood for viva explanations with clear separation of layout XML and Java logic. |
| **Material Design 3 + ViewBinding** | Cards, chips, TextInputLayouts, switches, buttons, dark/light themes, type-safe view access | Classic AppCompat widgets + `findViewById` | Gives a polished modern consumer look and eliminates `NullPointerException` / wrong-cast bugs from manual `findViewById`. |
| **Activities + Fragments + BottomNavigationView** | Multi-screen navigation with 4 tabbed destinations + focused modal activities | Single-Activity Jetpack Navigation Component | Keeps Intent extra passing explicit (`putExtra`), avoids duplicate back-stack tabs, and stays easy to explain in a viva. |
| **ConstraintLayout / LinearLayout / CoordinatorLayout** | Responsive cards, forms, FAB anchoring | RelativeLayout, TableLayout | `ConstraintLayout` keeps card hierarchies flat and responsive across screen sizes; `LinearLayout` keeps vertical forms simple and readable. |
| **RecyclerView + DiffUtil + ViewHolder** | Scrolling lists on Home, Explore, My Reports | ListView + ArrayAdapter, ScrollView | Recycles off-screen rows for smooth performance and `DiffUtil` animates real-time Firebase updates cleanly without full reloads. |
| **Firebase Authentication** | Email/password signup, login, persistent session, forgot password | Custom REST backend, SQLite local login, Phone OTP | Managed, secure, requires zero custom server maintenance, integrates directly with Realtime Database and Storage security rules. |
| **Firebase Realtime Database** | Live synced JSON data for users and reports with offline persistence | Cloud Firestore, SQLite, Room | Simple tree structure with `.indexOn` queries, low-latency real-time `ValueEventListener`, and built-in offline cache. |
| **Firebase Storage** | Cross-device hosting for profile avatars and legacy report photos | Base64 in RTDB, local file paths, Imgur API | Keeps profile images outside the JSON tree; new report photos use Base64 in Realtime Database to avoid report-photo Storage uploads. |
| **ActivityResultContracts (PickVisualMedia + TakePicture) + FileProvider** | Gallery picking and camera photo capture | Legacy `startActivityForResult`, CameraX | Modern non-deprecated Android API; Photo Picker avoids broad storage permissions and `FileProvider` securely shares camera URIs. |
| **Glide** | Async remote image loading and caching in lists/details | Picasso, Coil, manual HttpURLConnection | Handles disk/memory caching, placeholders, error fallbacks, and Activity/Fragment lifecycle cancellation automatically. |
| **ExifInterface + Bitmap Compression** | Fix camera photo rotation and shrink images before Base64 encoding | Uploading raw photos | Prevents sideways photos and caps JPEG bytes at about 450 KB before Base64 expansion (roughly 600 KB in Realtime Database). |
| **SharedPreferences (`PreferenceManager`)** | Dark mode, shake-to-refresh, local notification toggle, remember email | DataStore, Room, SQLite | Ideal lightweight key-value API for simple boolean/string settings without database overhead. |
| **SensorManager + SensorEventListener (Accelerometer)** | Shake-to-refresh on Home and Explore | Manual pull-to-refresh only | Delivers the required hardware sensor feature practically with g-force threshold, 1.8 s cooldown, and graceful missing-sensor handling. |
| **MaterialAlertDialogBuilder & PopupMenu** | Delete confirmation, logout confirmation, forgot password, My Reports actions | Separate confirmation Activities | Keeps users in context and prevents accidental destructive actions with minimal navigation overhead. |
| **Implicit Intents (`ACTION_DIAL`, `ACTION_SEND`, `ACTION_SENDTO`, `ACTION_VIEW`)** | Call poster, share report, email poster, open docs link | `ACTION_CALL` (requires runtime call permission) | `ACTION_DIAL` lets users review the number before calling and needs no dangerous permission; `resolveActivity` guards against missing apps. |
| **SwipeRefreshLayout** | Pull-to-refresh gesture on feeds | Reload button only | Standard mobile UX pattern complementing real-time Firebase listeners and shake-to-refresh. |
| **Git + GitHub** | Version control and v1.0 APK release distribution | GitLab, Bitbucket, ZIP files | Required for submission, easy commit tracking, public README presentation, and release asset hosting. |

---

## 8. Problems Encountered & How They Were Solved

1. **Missing Local Android SDK & Gradle** — The workspace initially had only OpenJDK 21. Installed official Android command-line tools (`platform-tools`, `platforms;android-35`, `build-tools;35.0.0`) under `~/Android/Sdk` and Gradle 8.13 to compile and test locally.
2. **Building Cleanly Without Hardcoded Firebase Credentials** — Because `google-services.json` belongs to the student's Firebase project, hardcoding fake credentials is unsafe. Configured `app/build.gradle` to apply `com.google.gms.google-services` only when `app/google-services.json` exists, and added `FirebaseUtils.isFirebaseConfigured()` so the app never crashes when inspected before Firebase setup.
3. **Protecting User Contact Privacy** — Storing emails and phone numbers directly under readable `/users/{uid}` would expose all students' personal data. Split profiles into private `/users/{uid}` and public `/publicUsers/{uid}`, and enforced opt-in contact fields in both `ReportRepository` and `database.rules.json`.
4. **Preventing RecyclerView Image ScaleType Artifacts** — Recycled ViewHolders displaying a placeholder (`CENTER_INSIDE`) kept that scale type when bound to a real photo. Explicitly reset `CENTER_CROP` before Glide loads.
5. **Android 11+ Package Visibility for Implicit Intents** — Added `<queries>` entries in `AndroidManifest.xml` for `DIAL`, `SEND`, `SENDTO`, `VIEW`, and `IMAGE_CAPTURE` so `resolveActivity()` works accurately on modern Android versions.
6. **Camera Rotation & Large Photo Sizes** — Added `ImageUtils` using `ExifInterface` rotation correction, `inSampleSize` downsampling, max-1080px scaling, and adaptive JPEG compression (`<= ~450 KB`) executed on a background thread.

---

## 9. Testing Summary

- **Automated Unit Tests:** See `app/src/test/java/com/campusfind/app/ValidationUtilsTest.java` (run via `./gradlew testDebugUnitTest`).
- **Build Verification:** Debug APK built via `./gradlew assembleDebug` (results reported in final summary).
- **Runtime / Emulator / Two-Account Firebase Tests:** **NOT executed in this environment** (no Android emulator/device or live `google-services.json` available). Complete the manual checklist in `TEST_CHECKLIST.md` after connecting Firebase.

---

## 10. Limitations

1. Live Firebase backend verification requires adding your own `app/google-services.json` and publishing `database.rules.json` and `storage.rules`.
2. Push notifications (FCM) are not implemented; the notification switch in Settings stores a local preference only.
3. University affiliation is self-reported during registration (no institutional email/SSO verification).
4. Runtime UI, camera, accelerometer, and two-account sync tests require an emulator or physical Android device.

---

## 11. Future Improvements

- Campus SSO / verified `.edu` domain email verification.
- Firebase Cloud Messaging (FCM) push alerts when matching items are posted.
- Interactive Google Maps campus pin selector for exact lost/found coordinates.
- In-app direct messaging thread between finder and owner without sharing phone/email.
- Image-based item similarity matching or QR-tag labeling for student belongings.
