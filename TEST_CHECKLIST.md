# Campus Find — Verification & Test Checklist

> **Honesty Note:** Items marked `[ ]` below require a connected Firebase project (`app/google-services.json`) and a physical Android device or emulator. Do not mark them passed until you actually run and verify them.

---

## A. 12 Mandatory Lab Requirements (Source Code Mapping)

| # | Requirement | Status in Code | Primary Java Class(es) | Primary XML Layout(s) |
|---|-------------|----------------|------------------------|-----------------------|
| 1 | At least 5 screens with navigation | Implemented | `SplashActivity`, `LoginActivity`, `RegisterActivity`, `MainActivity`, `AddReportActivity`, `EditReportActivity`, `ItemDetailsActivity`, `EditProfileActivity`, `SettingsActivity`, `AboutActivity` | `activity_splash.xml`, `activity_login.xml`, `activity_register.xml`, `activity_main.xml`, `activity_add_report.xml`, `activity_edit_report.xml`, `activity_item_details.xml`, `activity_edit_profile.xml`, `activity_settings.xml`, `activity_about.xml` |
| 2 | XML layouts and basic views | Implemented | All Activities & Fragments | `item_report_card.xml`, `fragment_home.xml`, `fragment_explore.xml`, `activity_report_form.xml`, etc. |
| 3 | User input validation | Implemented + Unit Tested | `ValidationUtils`, `LoginActivity`, `RegisterActivity`, `AddReportActivity`, `EditReportActivity`, `EditProfileActivity` | `TextInputLayout` / `TextInputEditText` in Auth & Form XMLs |
| 4 | Java model classes | Implemented | `UserModel`, `PublicUserModel`, `ReportModel` | N/A |
| 5 | RecyclerView + Adapter + ViewHolder | Implemented | `ReportAdapter`, `HomeFragment`, `ExploreFragment`, `MyReportsFragment` | `item_report_card.xml`, `fragment_home.xml`, `fragment_explore.xml`, `fragment_my_reports.xml` |
| 6 | CRUD with AlertDialog and FAB | Implemented | `MainActivity` (FAB), `AddReportActivity`, `ItemDetailsActivity`, `EditReportActivity`, `MyReportsFragment` | `activity_main.xml`, `activity_report_form.xml`, `activity_item_details.xml`, `fragment_my_reports.xml` |
| 7 | Firebase Authentication | Implemented (needs `google-services.json`) | `AuthRepository`, `SplashActivity`, `LoginActivity`, `RegisterActivity`, `SettingsActivity`, `ProfileFragment` | `activity_login.xml`, `activity_register.xml`, `dialog_forgot_password.xml` |
| 8 | Firebase Realtime Database live updates | Implemented (needs `google-services.json`) | `ReportRepository`, `UserRepository`, `HomeFragment`, `ExploreFragment`, `MyReportsFragment`, `ItemDetailsActivity`, `ProfileFragment` | Feed & Details layouts |
| 9 | SharedPreferences | Implemented | `PreferenceManager`, `CampusFindApp`, `LoginActivity`, `SettingsActivity`, `MainActivity` | `activity_settings.xml`, `activity_login.xml` |
| 10 | Camera / Gallery photo | Report photos use Realtime Database; profile avatars need Firebase Storage | `ImageUtils`, `AddReportActivity`, `EditReportActivity`, `EditProfileActivity` | `activity_report_form.xml`, `activity_edit_profile.xml`, `res/xml/file_paths.xml` |
| 11 | Accelerometer sensor | Implemented | `ShakeDetector`, `MainActivity`, `SettingsActivity` | `activity_settings.xml`, `fragment_home.xml`, `fragment_explore.xml` |
| 12 | Implicit Intents (`ACTION_DIAL`, `ACTION_SEND`, `ACTION_SENDTO`, `ACTION_VIEW`) | Implemented | `IntentUtils`, `ItemDetailsActivity`, `SettingsActivity`, `AboutActivity` | `activity_item_details.xml`, `activity_settings.xml`, `activity_about.xml` |

---

## B. Manual Device / Emulator Tests (Run After Adding `google-services.json`)

### Authentication
- [ ] Splash routes unauthenticated user to `LoginActivity`.
- [ ] Register validates empty/invalid fields without crashing.
- [ ] Register creates Auth account, `/users/{uid}`, and `/publicUsers/{uid}`.
- [ ] Login fails gracefully on wrong credentials and network off.
- [ ] Login remembers email when checkbox is enabled (password is NOT saved).
- [ ] Persistent session: force-close & reopen app routes directly to `MainActivity`.
- [ ] Forgot password dialog sends real reset email.
- [ ] Logout returns to `LoginActivity` and clears back stack.

### Report CRUD & Ownership
- [ ] Create Lost report without photo -> appears live on Home & Explore.
- [ ] Create Found report with Gallery photo -> saves Base64 JPEG data in Realtime Database and renders on second device.
- [ ] Create report with Camera photo -> handles permission prompt & cancellation cleanly.
- [ ] Repeated taps on Publish do NOT create duplicate reports.
- [ ] Edit own report -> updates title, description, category, location, date, photo, status.
- [ ] Mark report as Resolved / Reopen -> stats counters update live on Home & Profile.
- [ ] Delete own report -> confirmation `AlertDialog` appears and removes the report and its embedded photo data.
- [ ] Two-account test: Account B cannot see Edit/Delete/Resolve controls on Account A's report and Firebase rules reject forged writes.

### Search, Filters, Sensor & Preferences
- [ ] Search filters by title, description, category, and location.
- [ ] Type (Lost/Found/All), Status (Active/Resolved/All), and Category chips combine correctly.
- [ ] Shake phone on Home and Explore refreshes reports and shows `"Reports refreshed"` Snackbar.
- [ ] Turning off Shake-to-Refresh in Settings disables shake detection.
- [ ] Dark Mode toggle applies immediately and persists after restarting the app.
- [ ] Missing accelerometer device shows friendly message when enabling toggle.

### Privacy & Implicit Intents
- [ ] Report with contact preference `NONE` stores empty phone/email and shows no Call/Email buttons.
- [ ] Report with `PHONE` opens phone dialer (`ACTION_DIAL`) with pre-filled number.
- [ ] Report with `EMAIL` opens email app (`ACTION_SENDTO`).
- [ ] Share button opens Android share sheet (`ACTION_SEND`).
- [ ] Docs link in Settings/About opens browser (`ACTION_VIEW`).

### UI, Rotation & Edge Cases
- [ ] Rotate device on Home, Explore, Add Report, and Item Details without crash.
- [ ] Missing/deleted report ID shows friendly not-found view.
- [ ] Verify Light and Dark mode contrast across all 13 screens.
